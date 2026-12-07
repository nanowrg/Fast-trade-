package com.example.data.network

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BitunixSignerTest {

  @Test
  fun `double sha256 signature matches Bitunix OpenAPI specification`() {
    val nonce = "0123456789abcdef0123456789abcdef"
    val timestamp = "1700000000000"
    val apiKey = "test_key"
    val secretKey = "test_secret"
    val query = "marginCoinUSDT"
    val body = """{"symbol":"BTCUSDT","leverage":10}"""

    val actual =
      BitunixSigner.sign(
        nonce = nonce,
        timestamp = timestamp,
        sortedQueryString = query,
        body = body,
        key = apiKey,
        secret = secretKey,
      )

    val sha256 = MessageDigest.getInstance("SHA-256")
    val first =
      sha256.digest("$nonce$timestamp$apiKey$query$body".toByteArray()).joinToString("") {
        "%02x".format(it)
      }
    val expected =
      sha256.digest("$first$secretKey".toByteArray()).joinToString("") { "%02x".format(it) }

    assertEquals(expected, actual)
    assertEquals(64, actual.length)
    assertTrue(actual.all { it in '0'..'9' || it in 'a'..'f' })
  }
}
