package com.example.updater

import com.example.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class AppUpdateClient(
  private val httpClient: OkHttpClient = defaultHttpClient(),
) {

  suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo?> =
    withContext(Dispatchers.IO) {
      try {
        val response =
          executeWithVerifiedRedirects(
            initialUrl = AppUpdateUtils.LATEST_RELEASE_API_URL,
            acceptHeader = "application/vnd.github+json",
          )
        response.use { res ->
          when (res.code) {
            404 -> return@withContext Result.success(null)
            403 -> return@withContext Result.failure(
              IOException("Límite de consultas de GitHub alcanzado. Intenta más tarde.")
            )
            in 200..299 -> {
              val body = res.body?.string().orEmpty()
              Result.success(AppUpdateUtils.parseLatestReleaseJson(body))
            }
            else -> Result.failure(IOException("GitHub respondió con HTTP ${res.code}."))
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (t: Throwable) {
        Result.failure(t)
      }
    }

  suspend fun downloadApk(
    release: GitHubReleaseInfo,
    updatesDir: File,
    onProgress: (fraction: Float?, downloadedBytes: Long, totalBytes: Long) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      var tempFile: File? = null
      try {
        val downloadUrl = release.apkAsset.downloadUrl
        if (!AppUpdateUtils.isAllowedGitHubUrl(downloadUrl)) {
          return@withContext Result.failure(
            SecurityException("URL de descarga no autorizada.")
          )
        }

        if (!updatesDir.exists() && !updatesDir.mkdirs()) {
          return@withContext Result.failure(
            IOException("No se pudo preparar la carpeta de descargas.")
          )
        }

        // Remove stale APKs and interrupted .part files before downloading
        cleanOldUpdates(updatesDir)

        val finalFile =
          AppUpdateUtils.resolveSafeUpdateFile(
            updatesDir = updatesDir,
            rawName = release.apkAsset.name,
            fallbackVersion = release.versionName,
          )
            ?: return@withContext Result.failure(
              SecurityException("Nombre de archivo APK inválido.")
            )

        val partFile = File(updatesDir, "${finalFile.name}.part")
        val baseCanonical = updatesDir.canonicalPath + File.separator
        if (!partFile.canonicalPath.startsWith(baseCanonical)) {
          return@withContext Result.failure(
            SecurityException("Ruta temporal fuera del directorio permitido.")
          )
        }
        tempFile = partFile

        val response =
          executeWithVerifiedRedirects(
            initialUrl = downloadUrl,
            acceptHeader = "application/octet-stream",
          )

        response.use { res ->
          if (!res.isSuccessful) {
            return@withContext Result.failure(
              IOException("Error al descargar APK (HTTP ${res.code}).")
            )
          }

          val body =
            res.body
              ?: return@withContext Result.failure(
                IOException("La respuesta de descarga está vacía.")
              )
          val contentLength = body.contentLength()
          val totalBytes =
            when {
              contentLength > 0L -> contentLength
              release.apkAsset.sizeBytes > 0L -> release.apkAsset.sizeBytes
              else -> -1L
            }

          if (totalBytes > AppUpdateUtils.MAX_APK_BYTES) {
            return@withContext Result.failure(
              IOException("El archivo APK supera el límite de seguridad permitido.")
            )
          }

          var downloaded = 0L
          var lastEmitMs = 0L
          val buffer = ByteArray(16 * 1024)
          val firstTwoBytes = ByteArray(2)
          var headerBytesRead = 0

          body.byteStream().use { input ->
            FileOutputStream(partFile).use { output ->
              while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read == -1) break

                if (headerBytesRead < 2) {
                  val toCopy = minOf(2 - headerBytesRead, read)
                  System.arraycopy(buffer, 0, firstTwoBytes, headerBytesRead, toCopy)
                  headerBytesRead += toCopy
                }

                output.write(buffer, 0, read)
                downloaded += read

                if (downloaded > AppUpdateUtils.MAX_APK_BYTES) {
                  throw IOException("Descarga cancelada: tamaño superior al máximo permitido.")
                }

                val now = System.currentTimeMillis()
                if (now - lastEmitMs >= 80L || (totalBytes > 0L && downloaded >= totalBytes)) {
                  lastEmitMs = now
                  val frac =
                    if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    else null
                  onProgress(frac, downloaded, totalBytes)
                }
              }
              output.flush()
            }
          }

          if (downloaded <= 0L) {
            throw IOException("El archivo descargado está vacío.")
          }
          // Every Android APK is a ZIP archive starting with 'P' 'K' (0x50, 0x4B)
          if (headerBytesRead < 2 || firstTwoBytes[0] != 0x50.toByte() || firstTwoBytes[1] != 0x4B.toByte()) {
            throw IOException("El archivo descargado no es un APK válido.")
          }

          if (finalFile.exists()) {
            finalFile.delete()
          }
          if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
          }
          tempFile = null
          onProgress(1f, downloaded, downloaded)
          Result.success(finalFile)
        }
      } catch (ce: CancellationException) {
        tempFile?.delete()
        throw ce
      } catch (t: Throwable) {
        tempFile?.delete()
        Result.failure(t)
      }
    }

  fun cleanOldUpdates(updatesDir: File) {
    if (!updatesDir.exists() || !updatesDir.isDirectory) return
    val baseCanonical = runCatching { updatesDir.canonicalPath + File.separator }.getOrNull() ?: return
    updatesDir.listFiles()?.forEach { child ->
      val childCanonical = runCatching { child.canonicalPath }.getOrNull()
      if (childCanonical != null && childCanonical.startsWith(baseCanonical) && child.isFile) {
        child.delete()
      }
    }
  }

  /**
   * Executes an HTTP GET while manually verifying every redirect hop stays HTTPS
   * on an official allowlisted GitHub domain.
   */
  private fun executeWithVerifiedRedirects(
    initialUrl: String,
    acceptHeader: String,
  ): Response {
    var currentUrl = initialUrl
    var hops = 0

    while (true) {
      if (!AppUpdateUtils.isAllowedGitHubUrl(currentUrl)) {
        throw SecurityException("URL o redirección bloqueada fuera de dominios oficiales de GitHub.")
      }

      val request =
        Request.Builder()
          .url(currentUrl)
          .header("Accept", acceptHeader)
          .header("User-Agent", "QuickTrade-Android/${BuildConfig.VERSION_NAME}")
          .apply {
            if (currentUrl.toHttpUrlOrNull()?.host.equals("api.github.com", ignoreCase = true)) {
              header("X-GitHub-Api-Version", "2022-11-28")
            }
          }
          .get()
          .build()

      val response = httpClient.newCall(request).execute()
      val isRedirect = response.code in setOf(301, 302, 303, 307, 308)
      if (!isRedirect) {
        return response
      }

      val location = response.header("Location")
      val baseUrl = response.request.url
      response.close()

      if (location.isNullOrBlank()) {
        throw IOException("Redirección sin destino válido.")
      }
      if (hops >= AppUpdateUtils.MAX_REDIRECTS) {
        throw IOException("Demasiadas redirecciones al conectar con GitHub.")
      }

      val nextHttpUrl =
        baseUrl.resolve(location)
          ?: throw SecurityException("URL de redirección inválida.")
      val nextUrl = nextHttpUrl.toString()
      if (!AppUpdateUtils.isAllowedGitHubUrl(nextUrl)) {
        throw SecurityException("Redirección bloqueada hacia dominio no autorizado.")
      }

      currentUrl = nextUrl
      hops++
    }
  }

  companion object {
    fun defaultHttpClient(): OkHttpClient =
      OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
  }
}
