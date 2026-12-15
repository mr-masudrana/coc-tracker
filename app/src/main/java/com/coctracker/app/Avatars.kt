package com.coctracker.app

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** assets/avatars/<ফোল্ডার>/<ফাইল>.webp থেকে ছবি খোঁজা ও লোড করা */
object Avatars {
    private val raw = HashMap<String, Set<String>>()
    private val keyed = HashMap<String, Map<String, String>>()
    private val cache = LruCache<String, ImageBitmap>(160)

    /** ফাইলের নাম থেকে মেলানোর কী: Avatar_/Avatar_Hero_ ও _info অংশ বাদ */
    private fun key(file: String): String {
        var n = file.removeSuffix(".webp")
        n = n.removePrefix("Avatar_Hero_").removePrefix("Avatar_").removePrefix("Guardians_")
        n = n.replace(Regex("_info\\d*$"), "")
        n = n.removeSuffix("_Equipment") // Fireball_Equipment.webp -> "Fireball"
        return GameData.norm(n)
    }

    private fun files(ctx: Context, folder: String): Set<String> =
        raw.getOrPut(folder) { ctx.assets.list("avatars/$folder")?.toSet() ?: emptySet() }

    private fun keys(ctx: Context, folder: String): Map<String, String> =
        keyed.getOrPut(folder) { files(ctx, folder).associateBy { key(it) } }

    // কিছু ট্রুপ/স্পেল JSON-এ একটা ফাইলে থাকলেও ছবি অন্য ফোল্ডারে, তাই দুটোই খোঁজা হয়
    private fun folders(s: Section): List<String> = when (s) {
        Section.HEROES -> listOf("heros")
        Section.EQUIPMENT -> listOf("equipments")
        Section.TROOPS -> listOf("troops", "dark_troops")
        Section.SPELLS -> listOf("spells", "dark_spells")
        Section.SIEGE -> listOf("siege_machines")
        Section.PETS -> listOf("pets")
        Section.SQUADS -> listOf("squads")
        Section.GUARDIANS -> listOf("guardians")
        Section.SUPER -> listOf("super_troops")
        Section.BB_HEROES -> listOf("bh_heros")
        Section.BB_TROOPS -> listOf("bh_troops")
    }

    fun find(ctx: Context, section: Section, name: String): String? {
        val k = GameData.norm(name)
        for (f in folders(section)) keys(ctx, f)[k]?.let { return "avatars/$f/$it" }
        return null
    }

    fun hall(ctx: Context, level: Int, builder: Boolean): String? {
        val folder = if (builder) "builder_hall" else "town_hall"
        val file = (if (builder) "Builder_Hall" else "Town_Hall") + "$level.webp"
        return if (file in files(ctx, folder)) "avatars/$folder/$file" else null
    }

    fun peek(path: String): ImageBitmap? = cache.get(path)

    fun load(ctx: Context, path: String): ImageBitmap? {
        cache.get(path)?.let { return it }
        return try {
            ctx.assets.open(path).use { BitmapFactory.decodeStream(it) }
                ?.asImageBitmap()?.also { cache.put(path, it) }
        } catch (e: Exception) {
            null
        }
    }
}
