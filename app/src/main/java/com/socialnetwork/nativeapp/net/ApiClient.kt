package com.socialnetwork.nativeapp.net

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
  private fun buildOkHttp(): OkHttpClient {
    val authInterceptor = Interceptor { chain ->
      val original = chain.request()
      val builder = original.newBuilder()
      if (AppSession.apiKey.isNotBlank()) {
        builder.header("X-API-Key", AppSession.apiKey)
      }
      val token = AppSession.token
      if (!token.isNullOrBlank()) {
        builder.header("Authorization", "Bearer $token")
      }
      val response = chain.proceed(builder.build())
      if (response.code == 401) {
        AppSession.token = null
      }
      response
    }

    val logging = HttpLoggingInterceptor()
    logging.level = HttpLoggingInterceptor.Level.BASIC

    return OkHttpClient.Builder()
      .addInterceptor(authInterceptor)
      .addInterceptor(logging)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  fun retrofit(): Retrofit {
    val base = AppSession.baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
    return Retrofit.Builder()
      .baseUrl(base)
      .client(buildOkHttp())
      .addConverterFactory(GsonConverterFactory.create())
      .build()
  }
}

