package com.coctracker.app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore("coc_tracker")

class TagStore(private val ctx: Context) {
    private val savedKey = stringSetPreferencesKey("saved")
    private val accKey = stringSetPreferencesKey("accounts")
    private val activeKey = stringPreferencesKey("active")

    private fun encode(t: SavedTag) = "${t.tag}|${t.th}|${t.name}"

    private fun decode(s: String): SavedTag? {
        val parts = s.split('|', limit = 3)
        return when (parts.size) {
            3 -> SavedTag(parts[0], parts[2], parts[1].toIntOrNull() ?: 0)
            2 -> SavedTag(parts[0], parts[1])
            else -> null
        }
    }

    private fun Set<String>?.decoded(): List<SavedTag> = orEmpty().mapNotNull { decode(it) }

    // ---- সেভ করা প্লেয়ার ----
    val tags: Flow<List<SavedTag>> = ctx.ds.data.map { p ->
        p[savedKey].decoded().sortedBy { it.name.lowercase() }
    }

    suspend fun save(t: SavedTag) {
        ctx.ds.edit { p ->
            val cur = (p[savedKey] ?: emptySet()).filterNot { it.startsWith(t.tag + "|") }
            p[savedKey] = (cur + encode(t)).toSet()
        }
    }

    suspend fun remove(tag: String) {
        ctx.ds.edit { p ->
            p[savedKey] = (p[savedKey] ?: emptySet()).filterNot { it.startsWith("$tag|") }.toSet()
        }
    }

    // ---- লগইন করা অ্যাকাউন্ট ----
    val session: Flow<Session> = ctx.ds.data.map { p ->
        val accs = p[accKey].decoded().sortedBy { it.name.lowercase() }
        if (accs.isEmpty()) Session.LoggedOut
        else Session.In(accs.firstOrNull { it.tag == p[activeKey] } ?: accs.first(), accs)
    }

    suspend fun addAccount(t: SavedTag) {
        ctx.ds.edit { p ->
            val cur = (p[accKey] ?: emptySet()).filterNot { it.startsWith(t.tag + "|") }
            p[accKey] = (cur + encode(t)).toSet()
            p[activeKey] = t.tag
        }
    }

    suspend fun setActive(tag: String) {
        ctx.ds.edit { p -> p[activeKey] = tag }
    }

    /** শুধু আগে থেকে থাকা অ্যাকাউন্টের নাম/TH হালনাগাদ করে, সক্রিয় অ্যাকাউন্ট বদলায় না */
    suspend fun updateAccount(t: SavedTag) {
        ctx.ds.edit { p ->
            val cur = p[accKey] ?: return@edit
            if (cur.any { it.startsWith(t.tag + "|") }) {
                p[accKey] = (cur.filterNot { it.startsWith(t.tag + "|") } + encode(t)).toSet()
            }
        }
    }

    suspend fun removeAccount(tag: String) {
        ctx.ds.edit { p ->
            val rest = (p[accKey] ?: emptySet()).filterNot { it.startsWith("$tag|") }.toSet()
            p[accKey] = rest
            if (p[activeKey] == tag) {
                val next = rest.firstNotNullOfOrNull { decode(it) }?.tag
                if (next != null) p[activeKey] = next else p.remove(activeKey)
            }
        }
    }
}
