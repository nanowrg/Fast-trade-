package com.example.updater

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateUtilsTest {

  @Test
  fun `compareVersions handles numeric semver and 2-part tags accurately`() {
    assertEquals(1, AppUpdateUtils.compareVersions("v1.0.1", "1.0"))
    assertEquals(0, AppUpdateUtils.compareVersions("v1.0.0", "1.0"))
    assertEquals(0, AppUpdateUtils.compareVersions("V1.2.3", "1.2.3"))
    assertEquals(-1, AppUpdateUtils.compareVersions("v1.0.0", "1.0.1"))
    assertEquals(1, AppUpdateUtils.compareVersions("v1.10.0", "v1.9.9"))
    assertEquals(1, AppUpdateUtils.compareVersions("v2.0.0", "1.99.99"))
    assertTrue(AppUpdateUtils.isNewerVersion("v1.0.2", "1.0.1"))
    assertFalse(AppUpdateUtils.isNewerVersion("v1.0.1", "1.0.1"))
    assertFalse(AppUpdateUtils.isNewerVersion("v0.9.9", "1.0"))

    // Reject prerelease suffixes and non-numeric tags
    assertNull(AppUpdateUtils.compareVersions("v1.2.3-beta.1", "1.0.0"))
    assertNull(AppUpdateUtils.compareVersions("nightly", "1.0.0"))
    assertFalse(AppUpdateUtils.isNewerVersion("v9.9.9-rc.1", "1.0.0"))
  }

  @Test
  fun `isAllowedGitHubUrl enforces HTTPS and exact official GitHub host allowlist`() {
    assertTrue(AppUpdateUtils.isAllowedGitHubUrl("https://github.com/nanowrg/Fast-trade-/releases/tag/v1.0.1"))
    assertTrue(AppUpdateUtils.isAllowedGitHubUrl("https://api.github.com/repos/nanowrg/Fast-trade-/releases/latest"))
    assertTrue(AppUpdateUtils.isAllowedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset-123/app.apk"))
    assertTrue(AppUpdateUtils.isAllowedGitHubUrl("https://release-assets.githubusercontent.com/app.apk"))
    assertTrue(AppUpdateUtils.isAllowedGitHubUrl("https://github-releases.githubusercontent.com/app.apk"))

    // Reject insecure HTTP
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("http://github.com/nanowrg/Fast-trade-/releases/latest"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("http://objects.githubusercontent.com/app.apk"))

    // Reject unauthorized domains & spoofing attempts
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("https://evil.com/app.apk"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("https://github.com.evil.com/app.apk"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("https://notgithub.com/app.apk"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("https://sub.github.com/app.apk"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("https://github.com@evil.com/app.apk"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("https://github.com:8443/nanowrg/Fast-trade-"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl("file:///data/local/tmp/app.apk"))
    assertFalse(AppUpdateUtils.isAllowedGitHubUrl(""))
  }

  @Test
  fun `parseLatestReleaseJson parses valid release and ignores draft and prerelease`() {
    val validJson =
      """
      {
        "tag_name": "v1.2.0",
        "name": "QuickTrade 1.2.0",
        "body": "- Mejoras de rendimiento\n- Nuevo actualizador",
        "html_url": "https://github.com/nanowrg/Fast-trade-/releases/tag/v1.2.0",
        "draft": false,
        "prerelease": false,
        "assets": [
          {
            "name": "checksums.txt",
            "browser_download_url": "https://github.com/nanowrg/Fast-trade-/releases/download/v1.2.0/checksums.txt",
            "size": 128
          },
          {
            "name": "QuickTrade-v1.2.0.apk",
            "browser_download_url": "https://github.com/nanowrg/Fast-trade-/releases/download/v1.2.0/QuickTrade-v1.2.0.apk",
            "size": 12582912
          }
        ]
      }
      """.trimIndent()

    val parsed = AppUpdateUtils.parseLatestReleaseJson(validJson)
    assertNotNull(parsed)
    assertEquals("v1.2.0", parsed!!.tagName)
    assertEquals("1.2.0", parsed.versionName)
    assertEquals("QuickTrade 1.2.0", parsed.releaseName)
    assertEquals("QuickTrade-v1.2.0.apk", parsed.apkAsset.name)
    assertEquals(12582912L, parsed.apkAsset.sizeBytes)
    assertEquals("12.0 MB", AppUpdateUtils.formatMegabytes(parsed.apkAsset.sizeBytes))

    // Draft ignored
    val draftJson = validJson.replace("\"draft\": false", "\"draft\": true")
    assertNull(AppUpdateUtils.parseLatestReleaseJson(draftJson))

    // Prerelease ignored
    val preJson = validJson.replace("\"prerelease\": false", "\"prerelease\": true")
    assertNull(AppUpdateUtils.parseLatestReleaseJson(preJson))

    // Untrusted asset URL ignored (no valid APK left -> null)
    val badAssetJson =
      validJson.replace(
        "https://github.com/nanowrg/Fast-trade-/releases/download/v1.2.0/QuickTrade-v1.2.0.apk",
        "https://evil.example/malware.apk",
      )
    assertNull(AppUpdateUtils.parseLatestReleaseJson(badAssetJson))

    // Untrusted html_url falls back safely to official releases page
    val badHtmlJson =
      validJson.replace(
        "https://github.com/nanowrg/Fast-trade-/releases/tag/v1.2.0",
        "https://phishing.example/login",
      )
    val safeFallback = AppUpdateUtils.parseLatestReleaseJson(badHtmlJson)
    assertNotNull(safeFallback)
    assertEquals(AppUpdateUtils.RELEASES_PAGE_URL, safeFallback!!.htmlUrl)

    // Invalid JSON returns null safely
    assertNull(AppUpdateUtils.parseLatestReleaseJson("{broken json"))
    assertNull(AppUpdateUtils.parseLatestReleaseJson(""))
  }

  @Test
  fun `sanitizeApkFileName removes traversal and confines file inside updates directory`() {
    assertEquals("app.apk", AppUpdateUtils.sanitizeApkFileName("../../etc/app.apk", "1.0.2"))
    assertEquals("evil.apk", AppUpdateUtils.sanitizeApkFileName("..\\..\\evil.apk", "1.0.2"))
    assertEquals("my_release_v2.apk", AppUpdateUtils.sanitizeApkFileName("my release v2", "2.0.0"))
    assertEquals("QuickTrade-1.2.3.apk", AppUpdateUtils.sanitizeApkFileName("..", "1.2.3"))
    assertEquals("QuickTrade-1.2.3.apk", AppUpdateUtils.sanitizeApkFileName("   ", "1.2.3"))
    assertEquals("app_test.apk", AppUpdateUtils.sanitizeApkFileName("app\u0000test.apk", "1.0.0"))

    val longName = "A".repeat(120) + ".apk"
    val truncated = AppUpdateUtils.sanitizeApkFileName(longName, "1.0.0")
    assertTrue(truncated.endsWith(".apk"))
    assertTrue(truncated.length <= 80)

    val tempDir = Files.createTempDirectory("quicktrade_updates_test").toFile()
    try {
      val resolved = AppUpdateUtils.resolveSafeUpdateFile(tempDir, "../../outside.apk", "1.0.5")
      assertNotNull(resolved)
      assertTrue(
        resolved!!.canonicalPath.startsWith(tempDir.canonicalPath + File.separator)
      )
      assertEquals("outside.apk", resolved.name)
    } finally {
      tempDir.deleteRecursively()
    }
  }
}
