package com.coctracker.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

/** API-র উত্তর ফোনে JSON ফাইল হিসেবে জমা রাখে। ফাইলের lastModified-ই হালনাগাদের সময়। */
class DiskCache(ctx: Context) {
    private val dir = File(ctx.filesDir, "cache").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    suspend fun <T> read(name: String, ser: KSerializer<T>): Pair<T, Long>? = withContext(Dispatchers.IO) {
        val f = File(dir, name)
        if (!f.exists()) return@withContext null
        try {
            json.decodeFromString(ser, f.readText()) to f.lastModified()
        } catch (e: Exception) {
            null // নষ্ট ফাইল হলে ক্যাশ নেই ধরা হয়
        }
    }

    suspend fun <T> write(name: String, ser: KSerializer<T>, value: T) {
        withContext(Dispatchers.IO) {
            try {
                File(dir, name).writeText(json.encodeToString(ser, value))
            } catch (e: Exception) {
                // ক্যাশ না লিখতে পারলে অ্যাপ চলবে, শুধু পরের বার আবার নামাবে
            }
        }
    }
}
