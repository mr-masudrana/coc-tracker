package com.coctracker.app

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.io.IOException

interface CocApi {
    @GET("v1/players/{tag}")
    suspend fun player(@Path("tag", encoded = true) tag: String): Player

    @GET("v1/clans/{tag}")
    suspend fun clan(@Path("tag", encoded = true) tag: String): Clan
}

object Net {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    val api: CocApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Authorization", "Bearer ${BuildConfig.COC_TOKEN}")
                        .build()
                )
            }
            .build()
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CocApi::class.java)
    }
}

/** ইউজারের লেখা ট্যাগ থেকে '#' ও ভুল অক্ষর সরিয়ে পরিষ্কার ট্যাগ বানায় (O → 0)। */
fun cleanTag(raw: String): String =
    raw.trim().uppercase().removePrefix("#").replace('O', '0')
        .filter { it in "0289PYLQGRJCUV" }

fun apiTag(clean: String) = "%23$clean"

fun friendlyError(e: Throwable): String = when (e) {
    is HttpException -> when (e.code()) {
        400 -> "ট্যাগ সঠিক নয়"
        403 -> "API কী বা IP অনুমতির সমস্যা (RoyaleAPI IP হোয়াইটলিস্ট করেছেন তো?)"
        404 -> "এই ট্যাগে কিছু পাওয়া যায়নি"
        429 -> "অনেক রিকোয়েস্ট হয়েছে, একটু পরে চেষ্টা করুন"
        503 -> "গেম এখন মেইনটেন্যান্সে আছে"
        else -> "সার্ভার সমস্যা (${e.code()})"
    }
    is IOException -> "ইন্টারনেট সংযোগ চেক করুন"
    else -> e.message ?: "অজানা সমস্যা"
}
