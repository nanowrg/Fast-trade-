package com.example.data.network

import java.security.MessageDigest
import java.util.UUID

object BitunixSigner {

  @Volatile var apiKey: String = ""
    private set

  @Volatile var secretKey: String = ""
    private set

  @Volatile var takerFeeRate: Double = 0.0006
    private set

  fun updateCredentials(apiKey: String, secretKey: String, takerFeePct: Double = 0.06) {
    this.apiKey = cleanToken(apiKey)
    this.secretKey = cleanToken(secretKey)
    this.takerFeeRate = (takerFeePct / 100.0).coerceIn(0.0, 0.05)
  }

  private fun cleanToken(raw: String): String =
    raw.filterNot { it.isWhitespace() || it == '\u200B' || it == '\u200C' || it == '\u200D' || it == '\uFEFF' || it.code < 0x20 || it.code == 0x7F }

  fun hasValidCredentials(): Boolean = apiKey.isNotEmpty() && secretKey.isNotEmpty()

  fun generateNonce(): String = UUID.randomUUID().toString().replace("-", "")

  /**
   * Computes Bitunix Futures V1 Double SHA-256 signature:
   * firstHash = sha256Hex(nonce + timestamp + apiKey + sortedQueryParams + body)
   * sign = sha256Hex(firstHash + secretKey)
   */
  fun sign(
    nonce: String,
    timestamp: String,
    sortedQueryString: String,
    body: String,
    key: String = apiKey,
    secret: String = secretKey,
  ): String {
    val digestInput = "$nonce$timestamp$key$sortedQueryString$body"
    val firstHash = sha256Hex(digestInput)
    return sha256Hex("$firstHash$secret")
  }

  private fun sha256Hex(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
