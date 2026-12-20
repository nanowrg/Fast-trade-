package com.example.data.network

import android.util.Base64
import com.example.BuildConfig
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object BitgetSigner {

  private const val PLACEHOLDER_KEY = "YOUR_BITGET_API_KEY"
  private const val PLACEHOLDER_SECRET = "YOUR_BITGET_SECRET_KEY"
  private const val PLACEHOLDER_PASSPHRASE = "YOUR_BITGET_PASSPHRASE"

  @Volatile private var manualApiKey: String = ""
  @Volatile private var manualSecretKey: String = ""
  @Volatile private var manualPassphrase: String = ""

  fun updateManualCredentials(apiKey: String, secretKey: String, passphrase: String) {
    manualApiKey = cleanToken(apiKey)
    manualSecretKey = cleanToken(secretKey)
    manualPassphrase = cleanPassphrase(passphrase)
  }

  private fun cleanToken(raw: String): String =
    raw.filterNot { it.isWhitespace() || it == '\u200B' || it == '\u200C' || it == '\u200D' || it == '\uFEFF' || it.code < 0x20 || it.code == 0x7F }

  private fun cleanPassphrase(raw: String): String =
    raw
      .filterNot { it == '\r' || it == '\n' || it == '\t' || it == '\u200B' || it == '\u200C' || it == '\u200D' || it == '\uFEFF' || it.code < 0x20 || it.code == 0x7F }
      .trim()

  val apiKey: String
    get() = manualApiKey.ifBlank { BuildConfig.BITGET_API_KEY.trim() }

  val secretKey: String
    get() = manualSecretKey.ifBlank { BuildConfig.BITGET_SECRET_KEY.trim() }

  val passphrase: String
    get() = manualPassphrase.ifBlank { BuildConfig.BITGET_PASSPHRASE.trim() }

  fun hasValidCredentials(): Boolean {
    return apiKey.isNotEmpty() &&
      apiKey != PLACEHOLDER_KEY &&
      secretKey.isNotEmpty() &&
      secretKey != PLACEHOLDER_SECRET &&
      passphrase.isNotEmpty() &&
      passphrase != PLACEHOLDER_PASSPHRASE
  }

  fun isUsingBuildConfigFallback(): Boolean {
    return (manualApiKey.isBlank() || manualSecretKey.isBlank() || manualPassphrase.isBlank()) &&
      hasValidCredentials()
  }

  /**
   * Computes Bitget V2 HMAC-SHA256 signature:
   * message = timestamp + METHOD + requestPathWithQuery + body
   */
  fun sign(
    timestamp: String,
    method: String,
    requestPathWithQuery: String,
    body: String,
    secret: String = secretKey,
  ): String {
    val preHash = "$timestamp${method.uppercase()}$requestPathWithQuery$body"
    val mac = Mac.getInstance("HmacSHA256")
    val keySpec = SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256")
    mac.init(keySpec)
    val rawHmac = mac.doFinal(preHash.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(rawHmac, Base64.NO_WRAP)
  }
}
