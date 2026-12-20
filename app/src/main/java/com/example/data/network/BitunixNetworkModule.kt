package com.example.data.network

import com.squareup.moshi.Moshi
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object BitunixNetworkModule {

  val moshi: Moshi by lazy { Moshi.Builder().build() }

  private val authInterceptor = Interceptor { chain ->
    val original = chain.request()
    val path = original.url.encodedPath
    val isPublicMarket = path.startsWith("/api/v1/futures/market/")
    val isTierPublicCandidate = path == "/api/v1/futures/position/get_position_tiers"

    if (isPublicMarket || (isTierPublicCandidate && !BitunixSigner.hasValidCredentials())) {
      return@Interceptor chain.proceed(original)
    }

    val url = original.url
    val sortedQuery =
      url.queryParameterNames
        .sorted()
        .joinToString("") { name ->
          val value = url.queryParameter(name).orEmpty()
          "$name$value"
        }

    val bodyStr =
      original.body?.let { body ->
        val buffer = Buffer()
        body.writeTo(buffer)
        buffer.readUtf8()
      } ?: ""

    val nonce = BitunixSigner.generateNonce()
    val timestamp = System.currentTimeMillis().toString()
    val signature =
      BitunixSigner.sign(
        nonce = nonce,
        timestamp = timestamp,
        sortedQueryString = sortedQuery,
        body = bodyStr,
      )

    val signedRequest =
      original
        .newBuilder()
        .header("api-key", BitunixSigner.apiKey)
        .header("nonce", nonce)
        .header("timestamp", timestamp)
        .header("sign", signature)
        .header("language", "en-US")
        .header("Content-Type", "application/json")
        .build()

    chain.proceed(signedRequest)
  }

  private val okHttpClient: OkHttpClient by lazy {
    val dispatcher =
      Dispatcher().apply {
        maxRequests = 32
        maxRequestsPerHost = 12
      }
    OkHttpClient.Builder()
      .dispatcher(dispatcher)
      .connectionPool(ConnectionPool(8, 90, TimeUnit.SECONDS))
      .retryOnConnectionFailure(true)
      .addInterceptor(authInterceptor)
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .writeTimeout(10, TimeUnit.SECONDS)
      .build()
  }

  val apiService: BitunixApiService by lazy {
    Retrofit.Builder()
      .baseUrl(BitunixApiService.BASE_URL)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(BitunixApiService::class.java)
  }
}
