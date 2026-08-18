package com.anvil.meetingindicator.data

import android.util.Log
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitFactory {

    /**
     * - `encodeDefaults = false` so PUT bodies only carry the fields the
     *   user actually changed (protocol.md §3.3 partial-update semantics).
     * - `ignoreUnknownKeys = true` so future firmware can add new response
     *   fields without breaking us.
     */
    val json: Json = Json {
        encodeDefaults = false
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mediaType = "application/json".toMediaType()

    fun build(host: String, port: Int = 80): DeviceApi {
        val baseUrl = "http://${normalizeHostForUrl(host)}:$port/"
        Log.i(TAG, "build: baseUrl=$baseUrl")

        val logger = HttpLoggingInterceptor { msg -> Log.d(HTTP_TAG, msg) }
            .apply { level = HttpLoggingInterceptor.Level.BASIC }

        val client = OkHttpClient.Builder()
            // 5 s is generous for a LAN GET. ARP resolution + mDNS .local
            // lookup can occasionally take ~2 s on a cold network, so 2 s
            // was too tight.
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor(logger)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory(mediaType))
            .build()

        return retrofit.create(DeviceApi::class.java)
    }

    /**
     * Bracket IPv6 addresses so the URL parser accepts them and strip the
     * `%scope` zone suffix that some HTTP stacks reject. IPv4 / hostnames
     * pass through unchanged.
     */
    private fun normalizeHostForUrl(host: String): String {
        val stripped = host.substringBefore('%')
        return if (stripped.contains(':') && !stripped.startsWith('[')) {
            "[$stripped]"
        } else {
            stripped
        }
    }

    private const val TAG = "AnvilRetrofit"
    private const val HTTP_TAG = "AnvilHTTP"
}
