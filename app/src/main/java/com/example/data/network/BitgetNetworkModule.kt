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

object BitgetNetworkModule {

  val moshi: Moshi by lazy { Moshi.Builder().build() }

  private val authInterceptor = Interceptor { chain ->
    val original = chain.request()
    val path = original.url.encodedPath
    val isPrivateEndpoint =
      path.startsWith("/api/v2/mix/account/") ||
        path.startsWith("/api/v2/mix/order/") ||
        path.startsWith("/api/v2/mix/position/")

    if (!isPrivateEndpoint) {
      return@Interceptor chain.proceed(original)
    }

    val timestamp = System.currentTimeMillis().toString()
    val query = original.url.encodedQuery
    val pathWithQuery = if (!query.isNullOrEmpty()) "$path?$query" else path

    val bodyStr =
      original.body?.let { body ->
        val buffer = Buffer()
        body.writeTo(buffer)
        buffer.readUtf8()
      } ?: ""

    val signature =
      BitgetSigner.sign(
        timestamp = timestamp,
        method = original.method,
        requestPathWithQuery = pathWithQuery,
        body = bodyStr,
      )

    val signedRequest =
      original
        .newBuilder()
        .header("ACCESS-KEY", BitgetSigner.apiKey)
        .header("ACCESS-SIGN", signature)
        .header("ACCESS-TIMESTAMP", timestamp)
        .header("ACCESS-PASSPHRASE", BitgetSigner.passphrase)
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

  val apiService: BitgetApiService by lazy {
    Retrofit.Builder()
      .baseUrl(BitgetApiService.BASE_URL)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(BitgetApiService::class.java)
  }
}
