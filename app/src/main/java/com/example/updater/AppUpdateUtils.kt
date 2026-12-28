package com.example.updater

import android.os.Build
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object AppUpdateUtils {
  const val GITHUB_OWNER = "nanowrg"
  const val GITHUB_REPO = "Fast-trade-"
  const val LATEST_RELEASE_API_URL =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
  const val RELEASES_PAGE_URL =
    "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
  const val UPDATES_SUBDIR = "updates"
  const val AUTO_CHECK_COOLDOWN_MS = 30L * 60L * 1000L // ~30 minutes
  const val MAX_REDIRECTS = 5
  const val MAX_APK_BYTES = 250L * 1024L * 1024L // 250 MB safety cap

  val ALLOWED_GITHUB_HOSTS: Set<String> =
    setOf(
      "github.com",
      "api.github.com",
      "objects.githubusercontent.com",
      "release-assets.githubusercontent.com",
      "github-releases.githubusercontent.com",
    )

  private val VERSION_PATTERN = Regex("^v?(\\d+(?:\\.\\d+)*)$", RegexOption.IGNORE_CASE)
  private val SAFE_FILENAME_CHARS = Regex("[^A-Za-z0-9._-]")
  private val REPEATED_DOTS = Regex("\\.{2,}")
  private const val MAX_FILENAME_LENGTH = 80

  private val moshi: Moshi by lazy {
    Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  }

  private val releaseAdapter by lazy { moshi.adapter(GitHubReleaseDto::class.java) }

  /**
   * Parses a numeric version string like `v1.2.3`, `1.2`, or `V2.0.10`.
   * Rejects prerelease suffixes (e.g. `1.2.3-beta.1`) and non-numeric tags.
   */
  fun parseVersionSegments(raw: String): List<Int>? {
    val trimmed = raw.trim()
    val match = VERSION_PATTERN.matchEntire(trimmed) ?: return null
    val numericPart = match.groupValues[1]
    val segments = numericPart.split('.').map { it.toIntOrNull() ?: return null }
    return segments.ifEmpty { null }
  }

  /**
   * Compares two versions numerically segment by segment (padding missing segments with 0).
   * Returns positive if [candidate] > [current], 0 if equal, negative if older,
   * or null if either string cannot be parsed.
   */
  fun compareVersions(candidate: String, current: String): Int? {
    val candSegs = parseVersionSegments(candidate) ?: return null
    val currSegs = parseVersionSegments(current) ?: return null
    val maxLen = maxOf(candSegs.size, currSegs.size)
    for (i in 0 until maxLen) {
      val a = candSegs.getOrElse(i) { 0 }
      val b = currSegs.getOrElse(i) { 0 }
      if (a != b) return a.compareTo(b)
    }
    return 0
  }

  fun isNewerVersion(candidate: String, current: String): Boolean =
    (compareVersions(candidate, current) ?: -1) > 0

  /**
   * Strictly validates that [url] uses HTTPS on port 443, has no embedded credentials,
   * and targets one of the exact allowlisted official GitHub hosts.
   */
  fun isAllowedGitHubUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return false
    val parsed = trimmed.toHttpUrlOrNull() ?: return false
    if (!parsed.scheme.equals("https", ignoreCase = true)) return false
    if (parsed.port != 443) return false
    if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
    val host = parsed.host.lowercase(Locale.ROOT)
    return host in ALLOWED_GITHUB_HOSTS
  }

  /**
   * Sanitizes a remote APK filename to prevent directory traversal, special-char exploits,
   * or missing `.apk` extension.
   */
  fun sanitizeApkFileName(rawName: String, fallbackVersion: String = "update"): String {
    val cleanedFallback =
      fallbackVersion
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .replace(SAFE_FILENAME_CHARS, "-")
        .trim('-', '.')
        .ifEmpty { "update" }
    val defaultName = "QuickTrade-$cleanedFallback.apk"

    // Strip any path segments (Unix or Windows separators) and null bytes
    val baseOnly =
      rawName
        .replace('\u0000', '_')
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .trim()

    if (baseOnly.isEmpty() || baseOnly == "." || baseOnly == "..") {
      return defaultName
    }

    var safe =
      baseOnly
        .replace("..", ".")
        .replace(SAFE_FILENAME_CHARS, "_")
        .replace(REPEATED_DOTS, ".")
        .trim('.', '_', '-')

    if (safe.isEmpty()) return defaultName

    val withExt =
      if (safe.lowercase(Locale.ROOT).endsWith(".apk")) {
        safe
      } else {
        "$safe.apk"
      }

    val nameWithoutExt = withExt.dropLast(4).trim('.', '_', '-')
    if (nameWithoutExt.isEmpty()) return defaultName

    val maxStemLen = (MAX_FILENAME_LENGTH - 4).coerceAtLeast(1)
    val finalStem =
      if (nameWithoutExt.length > maxStemLen) nameWithoutExt.take(maxStemLen).trimEnd('.', '_', '-')
      else nameWithoutExt
    return "${finalStem.ifEmpty { "QuickTrade-$cleanedFallback" }}.apk"
  }

  /**
   * Resolves a sanitized APK path strictly inside [updatesDir], verifying canonical confinement.
   */
  fun resolveSafeUpdateFile(
    updatesDir: File,
    rawName: String,
    fallbackVersion: String = "update",
  ): File? {
    val safeName = sanitizeApkFileName(rawName, fallbackVersion)
    val baseCanonical = runCatching { updatesDir.canonicalPath }.getOrNull() ?: return null
    val target = File(updatesDir, safeName)
    val targetCanonical = runCatching { target.canonicalPath }.getOrNull() ?: return null
    val prefix = if (baseCanonical.endsWith(File.separator)) baseCanonical else baseCanonical + File.separator
    return if (targetCanonical.startsWith(prefix)) target else null
  }

  /**
   * Parses GitHub's `/releases/latest` JSON payload using Moshi (pure JVM compatible).
   * Returns null if payload is malformed, is a draft/prerelease, or lacks a valid HTTPS GitHub APK asset.
   */
  fun parseLatestReleaseJson(jsonBody: String): GitHubReleaseInfo? {
    if (jsonBody.isBlank()) return null
    val dto = runCatching { releaseAdapter.fromJson(jsonBody) }.getOrNull() ?: return null
    if (dto.draft == true || dto.prerelease == true) return null

    val tagName = dto.tagName?.trim().orEmpty()
    if (parseVersionSegments(tagName) == null) return null
    val cleanVersion = tagName.removePrefix("v").removePrefix("V")

    val validApkAssets =
      dto.assets
        .orEmpty()
        .filter { asset ->
          val assetName = asset.name?.trim().orEmpty()
          val url = asset.browserDownloadUrl?.trim().orEmpty()
          assetName.lowercase(Locale.ROOT).endsWith(".apk") &&
            assetName.isNotEmpty() &&
            isAllowedGitHubUrl(url)
        }
        .map { asset ->
          ReleaseAssetInfo(
            name = sanitizeApkFileName(asset.name.orEmpty(), cleanVersion),
            downloadUrl = asset.browserDownloadUrl!!.trim(),
            sizeBytes = (asset.size ?: 0L).coerceAtLeast(0L),
          )
        }

    val chosenAsset = validApkAssets.firstOrNull() ?: return null

    val rawHtmlUrl = dto.htmlUrl?.trim().orEmpty()
    val safeHtmlUrl = if (isAllowedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else RELEASES_PAGE_URL

    val displayName = dto.name?.trim().takeUnless { it.isNullOrEmpty() } ?: "QuickTrade v$cleanVersion"
    val notes = dto.body?.trim().orEmpty()

    return GitHubReleaseInfo(
      tagName = tagName,
      versionName = cleanVersion,
      releaseName = displayName,
      notes = notes,
      htmlUrl = safeHtmlUrl,
      isDraft = false,
      isPrerelease = false,
      apkAsset = chosenAsset,
    )
  }

  fun formatMegabytes(bytes: Long): String {
    if (bytes <= 0L) return "Tamaño desconocido"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
  }

  fun isRobolectricRuntime(): Boolean =
    Build.FINGERPRINT?.equals("robolectric", ignoreCase = true) == true
}

@JsonClass(generateAdapter = true)
internal data class GitHubReleaseDto(
  @param:Json(name = "tag_name") val tagName: String? = null,
  @param:Json(name = "name") val name: String? = null,
  @param:Json(name = "body") val body: String? = null,
  @param:Json(name = "html_url") val htmlUrl: String? = null,
  @param:Json(name = "draft") val draft: Boolean? = null,
  @param:Json(name = "prerelease") val prerelease: Boolean? = null,
  @param:Json(name = "assets") val assets: List<GitHubAssetDto>? = null,
)

@JsonClass(generateAdapter = true)
internal data class GitHubAssetDto(
  @param:Json(name = "name") val name: String? = null,
  @param:Json(name = "browser_download_url") val browserDownloadUrl: String? = null,
  @param:Json(name = "size") val size: Long? = null,
)
