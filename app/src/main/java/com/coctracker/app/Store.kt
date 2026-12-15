package com.coctracker.app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore("coc_tracker")

class TagStore(private val ctx: Context) {
    private val key = stringSetPreferencesKey("saved")

    val tags: Flow<List<SavedTag>> = ctx.ds.data.map { p ->
        (p[key] ?: emptySet()).mapNotNull {
            val i = it.indexOf('|')
            if (i < 0) null else SavedTag(it.substring(0, i), it.substring(i + 1))
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun save(t: SavedTag) {
        ctx.ds.edit { p ->
            val cur = (p[key] ?: emptySet()).filterNot { it.startsWith(t.tag + "|") }
            p[key] = (cur + "${t.tag}|${t.name}").toSet()
        }
    }

    suspend fun remove(tag: String) {
        ctx.ds.edit { p ->
            p[key] = (p[key] ?: emptySet()).filterNot { it.startsWith("$tag|") }.toSet()
        }
    }
}
