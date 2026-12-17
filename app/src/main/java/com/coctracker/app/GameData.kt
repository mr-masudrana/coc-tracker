package com.coctracker.app

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

const val HOME = "home"
const val BUILDER = "builderBase"

enum class Section(val label: String, val village: String) {
    HEROES("হিরো", HOME),
    EQUIPMENT("ইকুইপমেন্ট", HOME),
    TROOPS("ট্রুপ", HOME),
    SPELLS("স্পেল", HOME),
    SIEGE("সিজ", HOME),
    PETS("পেট", HOME),
    SQUADS("স্কোয়াড", HOME),
    GUARDIANS("গার্ডিয়ান", HOME),
    SUPER("সুপার ট্রুপ", HOME),
    BB_HEROES("হিরো", BUILDER),
    BB_TROOPS("ট্রুপ", BUILDER),
}

/** steps: (যে লেভেলে ম্যাক্স বদলায়, নতুন ম্যাক্স) — হোমে TH, বিল্ডার বেসে বিল্ডার হলের লেভেল */
class ItemCap(val section: Section, private val steps: List<Pair<Int, Int>>, val owner: String? = null) {
    /** এই হল লেভেলে ম্যাক্স; আনলক না হলে null */
    fun maxAt(hallLevel: Int): Int? = steps.lastOrNull { it.first <= hallLevel }?.second
}

class GameData(private val caps: Map<String, ItemCap>) {
    // হোম ও বিল্ডার বেসে একই নাম থাকতে পারে (যেমন Baby Dragon), তাই ভিলেজসহ কী
    fun cap(name: String, village: String): ItemCap? = caps["$village|${norm(name)}"]

    companion object {
        fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

        private val files = listOf(
            "heroes" to Section.HEROES,
            "troops" to Section.TROOPS,
            "dark_troops" to Section.TROOPS,
            "spells" to Section.SPELLS,
            "dark_spells" to Section.SPELLS,
            "siege_machines" to Section.SIEGE,
            "pets" to Section.PETS,
            "squads" to Section.SQUADS,
            "guardians" to Section.GUARDIANS,
            "super_troops" to Section.SUPER,
            "bh_heroes" to Section.BB_HEROES,
            "bh_troops" to Section.BB_TROOPS,
        )

        private fun steps(table: kotlinx.serialization.json.JsonElement) =
            table.jsonObject
                .map { (lvl, max) -> lvl.toInt() to max.jsonPrimitive.int }
                .sortedBy { it.first }

        private fun read(context: Context, file: String): JsonObject? = try {
            val text = context.assets.open("data/$file.json").bufferedReader().use { it.readText() }
            Json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            null // ফাইল না থাকলে বা ভুল হলে ওই অংশ বাদ
        }

        fun load(context: Context): GameData {
            val map = mutableMapOf<String, ItemCap>()
            for ((file, section) in files) {
                val root = read(context, file) ?: continue
                for ((name, table) in root) {
                    map["${section.village}|${norm(name)}"] = ItemCap(section, steps(table))
                }
            }
            // ইকুইপমেন্ট: হিরো -> ইকুইপমেন্ট -> {TH: ম্যাক্স}
            read(context, "equipments")?.let { root ->
                for ((hero, equips) in root) {
                    for ((name, table) in equips.jsonObject) {
                        map["$HOME|${norm(name)}"] = ItemCap(Section.EQUIPMENT, steps(table), owner = hero)
                    }
                }
            }
            return GameData(map)
        }
    }
}

data class ItemRow(val name: String, val level: Int, val max: Int, val owner: String? = null)

data class SectionProgress(val section: Section, val rows: List<ItemRow>) {
    val sumLevel get() = rows.sumOf { it.level }
    val sumMax get() = rows.sumOf { it.max }
    val percent get() = if (sumMax == 0) 0 else sumLevel * 100 / sumMax
}

data class PlayerUi(
    val player: Player,
    val sections: List<SectionProgress>,
    val updatedAt: Long = 0L,      // ক্যাশ/নেটওয়ার্ক থেকে তথ্য আসার সময়
    val refreshing: Boolean = false,
    val note: String? = null,      // রিফ্রেশ ব্যর্থ হলে কারণ (আগের তথ্য দেখানো হচ্ছে)
) {
    fun sectionsOf(village: String) = sections.filter { it.section.village == village }
    fun percentOf(village: String): Int {
        val s = sectionsOf(village)
        val max = s.sumOf { it.sumMax }
        return if (max == 0) 0 else s.sumOf { it.sumLevel } * 100 / max
    }
    fun remainingOf(village: String): Int {
        val s = sectionsOf(village)
        return s.sumOf { it.sumMax } - s.sumOf { it.sumLevel }
    }

    // হোম ভিলেজের সারাংশ (হোম স্ক্রিনের "আমার প্রগ্রেস")
    val percent get() = percentOf(HOME)
    val remaining get() = remainingOf(HOME)
}

/** API-র বর্তমান লেভেলের সাথে JSON-এর ম্যাক্স লেভেল মেলায়: হোমে TH, বিল্ডার বেসে বিল্ডার হল অনুযায়ী */
fun buildProgress(player: Player, data: GameData): PlayerUi {
    val bh = player.builderHallLevel ?: 0
    val grouped = (player.heroes + player.heroEquipment + player.troops + player.spells + player.squads + player.guardians)
        .mapNotNull { item ->
            val village = item.village.ifBlank { HOME }
            val cap = data.cap(item.name, village) ?: return@mapNotNull null // ডেটা নেই এমন আইটেম বাদ
            val hall = if (village == BUILDER) bh else player.townHallLevel
            val max = cap.maxAt(hall) ?: return@mapNotNull null
            cap.section to ItemRow(item.name, item.level, maxOf(max, item.level), cap.owner)
        }
        .groupBy({ it.first }, { it.second })
    val sections = Section.entries.mapNotNull { s -> grouped[s]?.let { SectionProgress(s, it) } }
    return PlayerUi(player, sections)
}
