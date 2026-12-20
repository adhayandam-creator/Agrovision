package com.agrovision.agro.core.network

import com.agrovision.agro.BuildConfig
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import java.util.concurrent.atomic.AtomicReference

/**
 * Holds the fixed backend base URL (`https://laptop-idq4639e.tail356370.ts.net/`).
 */
class BaseUrlProvider {
    private val currentUrl = AtomicReference<String>(BuildConfig.BASE_URL)

    fun getBaseUrl(): String = currentUrl.get()

    fun setBaseUrl(newUrl: String?) {
        currentUrl.set(normalizeUrl(newUrl) ?: BuildConfig.BASE_URL)
    }

    fun resolveRelativeUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val base = getBaseUrl().trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$base$cleanPath"
    }

    fun dynamicBaseUrlInterceptor(): Interceptor = Interceptor { chain ->
        val original = chain.request()
        chain.proceed(rewriteRequestTo(original, currentUrl.get()))
    }

    private fun rewriteRequestTo(original: Request, targetBaseUrl: String): Request {
        val defaultHttpUrl: HttpUrl? = BuildConfig.BASE_URL.toHttpUrlOrNull()
        val activeHttpUrl: HttpUrl? = targetBaseUrl.toHttpUrlOrNull()
        return if (
            defaultHttpUrl != null &&
            activeHttpUrl != null &&
            original.url.host == defaultHttpUrl.host &&
            original.url.port == defaultHttpUrl.port
        ) {
            val rebuiltUrl = original.url.newBuilder()
                .scheme(activeHttpUrl.scheme)
                .host(activeHttpUrl.host)
                .port(activeHttpUrl.port)
                .build()
            original.newBuilder().url(rebuiltUrl).build()
        } else {
            original
        }
    }

    companion object {
        const val FIXED_BASE_URL = BuildConfig.BASE_URL

        fun defaultBaseUrlForDevice(): String = FIXED_BASE_URL

        fun normalizeUrl(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
