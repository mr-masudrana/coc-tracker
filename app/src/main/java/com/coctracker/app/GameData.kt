package com.coctracker.app

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class Section(val label: String) {
    HEROES("হিরো"),
    TROOPS("ট্রুপ"),
    SPELLS("স্পেল"),
    SIEGE("সিজ"),
    PETS("পেট"),
}

/** steps: (যে TH-তে ম্যাক্স লেভেল বদলায়, নতুন ম্যাক্স লেভেল) — TH অনুযায়ী সাজানো */
class ItemCap(val section: Section, private val steps: List<Pair<Int, Int>>) {
    /** এই TH-তে ম্যাক্স লেভেল; আনলক না হলে null */
    fun maxAt(th: Int): Int? = steps.lastOrNull { it.first <= th }?.second
}

class GameData(private val caps: Map<String, ItemCap>) {
    fun cap(name: String): ItemCap? = caps[norm(name)]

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
        )

        fun load(context: Context): GameData {
            val map = mutableMapOf<String, ItemCap>()
            for ((file, section) in files) {
                val text = context.assets.open("data/$file.json").bufferedReader().use { it.readText() }
                val root: JsonObject = Json.parseToJsonElement(text).jsonObject
                for ((name, table) in root) {
                    val steps = table.jsonObject
                        .map { (th, lvl) -> th.toInt() to lvl.jsonPrimitive.int }
                        .sortedBy { it.first }
                    map[norm(name)] = ItemCap(section, steps)
                }
            }
            return GameData(map)
        }
    }
}

data class ItemRow(val name: String, val level: Int, val max: Int)

data class SectionProgress(val section: Section, val rows: List<ItemRow>) {
    val sumLevel get() = rows.sumOf { it.level }
    val sumMax get() = rows.sumOf { it.max }
    val percent get() = if (sumMax == 0) 0 else sumLevel * 100 / sumMax
}

data class PlayerUi(val player: Player, val sections: List<SectionProgress>) {
    val totalLevel get() = sections.sumOf { it.sumLevel }
    val totalMax get() = sections.sumOf { it.sumMax }
    val percent get() = if (totalMax == 0) 0 else totalLevel * 100 / totalMax
    val remaining get() = totalMax - totalLevel
}

/** API-র বর্তমান লেভেলের সাথে JSON-এর TH অনুযায়ী ম্যাক্স লেভেল মেলায় (শুধু হোম ভিলেজ) */
fun buildProgress(player: Player, data: GameData): PlayerUi {
    val th = player.townHallLevel
    val grouped = (player.heroes + player.troops + player.spells)
        .filter { it.village == "home" }
        .mapNotNull { item ->
            val cap = data.cap(item.name) ?: return@mapNotNull null // সুপার ট্রুপ ইত্যাদি বাদ
            val max = cap.maxAt(th) ?: return@mapNotNull null
            cap.section to ItemRow(item.name, item.level, maxOf(max, item.level))
        }
        .groupBy({ it.first }, { it.second })
    val sections = Section.entries.mapNotNull { s -> grouped[s]?.let { SectionProgress(s, it) } }
    return PlayerUi(player, sections)
}
