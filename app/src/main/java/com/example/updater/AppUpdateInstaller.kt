package com.example.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

object AppUpdateInstaller {
  private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

  fun canRequestPackageInstalls(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }

  fun openUnknownAppSourcesSettings(context: Context): Result<Unit> =
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val intent =
          Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
          ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
      }
    }

  fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> =
    runCatching {
      val updatesDir = File(context.cacheDir, AppUpdateUtils.UPDATES_SUBDIR)
      val baseCanonical = updatesDir.canonicalPath + File.separator
      if (!apkFile.exists() || !apkFile.isFile) {
        error("El archivo APK ya no está disponible.")
      }
      if (!apkFile.canonicalPath.startsWith(baseCanonical)) {
        throw SecurityException("Ruta del APK fuera del directorio autorizado.")
      }

      val authority = "${context.packageName}.fileprovider"
      val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
      val intent =
        Intent(Intent.ACTION_VIEW)
          .setDataAndType(contentUri, APK_MIME_TYPE)
          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }

  fun openReleaseInBrowser(context: Context, url: String): Result<Unit> =
    runCatching {
      if (!AppUpdateUtils.isAllowedGitHubUrl(url)) {
        throw SecurityException("Enlace bloqueado: no pertenece a GitHub.")
      }
      val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }
}
