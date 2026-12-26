package com.agrovision.agro.core.network

import com.agrovision.agro.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private fun authInterceptor(tokenProvider: (() -> String?)?): Interceptor = Interceptor { chain ->
        val original = chain.request()
        val token = tokenProvider?.invoke()?.trim().orEmpty()
        if (token.isNotEmpty() && original.header("Authorization") == null) {
            chain.proceed(
                original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            )
        } else {
            chain.proceed(original)
        }
    }

    fun createOkHttpClient(
        baseUrlProvider: BaseUrlProvider,
        tokenProvider: (() -> String?)? = null,
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(baseUrlProvider.dynamicBaseUrlInterceptor())
            .addInterceptor(authInterceptor(tokenProvider))
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }
        return builder.build()
    }

    fun createSseOkHttpClient(
        baseUrlProvider: BaseUrlProvider,
        tokenProvider: (() -> String?)? = null,
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(baseUrlProvider.dynamicBaseUrlInterceptor())
            .addInterceptor(authInterceptor(tokenProvider))
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun createAgroApiService(okHttpClient: OkHttpClient): AgroApiService {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(AgroApiService::class.java)
    }
}
