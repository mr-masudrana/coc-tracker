package com.coctracker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ---------------- ছোট সহায়ক ফাংশন ----------------

/** API-র সময় "20261216T103000.000Z" -> মিলিসেকেন্ড */
private fun parseWarTime(s: String): Long? = try {
    SimpleDateFormat("yyyyMMdd'T'HHmmss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s)?.time
} catch (e: Exception) {
    null
}

private fun dateText(s: String): String =
    parseWarTime(s)?.let { SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(it)) } ?: ""

private fun fmt1(d: Double): String = String.format(Locale.US, "%.1f", d)

private fun starsText(n: Int): String = "★".repeat(n.coerceIn(0, 3)) + "☆".repeat((3 - n).coerceIn(0, 3))

private fun leftText(target: Long): String {
    val m = (target - System.currentTimeMillis()) / 60_000
    if (m <= 0) return "এখনই"
    val h = m / 60
    return when {
        h >= 24 -> "${h / 24} দিন ${h % 24} ঘণ্টা"
        h >= 1 -> "$h ঘণ্টা ${m % 60} মিনিট"
        else -> "$m মিনিট"
    }
}

private fun stateLabel(state: String) = when (state) {
    "preparation" -> "প্রস্তুতি চলছে"
    "inWar" -> "যুদ্ধ চলছে"
    "warEnded" -> "যুদ্ধ শেষ"
    else -> "যুদ্ধ নেই"
}

private fun stateColor(state: String) = when (state) {
    "preparation" -> Pal.Spell
    "inWar" -> Pal.Green
    else -> Pal.TextLo
}

private fun timeLine(w: ClanWar): String = when (w.state) {
    "preparation" -> parseWarTime(w.startTime)?.let { "যুদ্ধ শুরু হতে বাকি: ${leftText(it)}" } ?: ""
    "inWar" -> parseWarTime(w.endTime)?.let { "যুদ্ধ শেষ হতে বাকি: ${leftText(it)}" } ?: ""
    "warEnded" -> parseWarTime(w.endTime)?.let { "শেষ হয়েছে: ${ago(it)}" } ?: ""
    else -> ""
}

/** শেষ হওয়া যুদ্ধে প্রথম ক্ল্যানের দিক থেকে ফল: 1 জয়, -1 হার, 0 ড্র; শেষ না হলে null */
private fun outcome(w: ClanWar): Int? {
    if (w.state != "warEnded") return null
    return when {
        w.clan.stars != w.opponent.stars -> if (w.clan.stars > w.opponent.stars) 1 else -1
        w.clan.destructionPercentage != w.opponent.destructionPercentage ->
            if (w.clan.destructionPercentage > w.opponent.destructionPercentage) 1 else -1
        else -> 0
    }
}

private fun involves(w: ClanWar, tag: String) =
    w.clan.tag.removePrefix("#") == tag || w.opponent.tag.removePrefix("#") == tag

/** নিজের ক্ল্যানকে বামে রাখে */
private fun orient(w: ClanWar, tag: String): ClanWar =
    if (w.opponent.tag.removePrefix("#") == tag) w.copy(clan = w.opponent, opponent = w.clan) else w

// ---------------- সাধারণ কম্পোনেন্ট ----------------

@Composable
private fun LoadingRows() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Shimmer(Modifier.fillMaxWidth().height(120.dp))
        repeat(3) { Shimmer(Modifier.fillMaxWidth().height(60.dp)) }
    }
}

@Composable
private fun ErrorPanel(msg: String, retry: () -> Unit) {
    Panel(Modifier.padding(16.dp).fillMaxWidth(), radius = 18.dp) {
        Text(msg, color = Pal.TextLo)
        TextButton(onClick = retry) { Text("আবার চেষ্টা করুন", color = Pal.Gold) }
    }
}

@Composable
private fun InfoPanel(title: String, body: String) {
    Panel(Modifier.padding(16.dp).fillMaxWidth(), radius = 18.dp) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text(body, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
    }
}

/** লোডিং, ত্রুটি, ক্যাশের হালনাগাদ লাইন সামলে কনটেন্ট দেখায় */
private fun <T> LazyListScope.cachedItems(
    state: UiState<Cached<T>>,
    key: String,
    retry: () -> Unit,
    content: LazyListScope.(Cached<T>) -> Unit,
) {
    when (state) {
        UiState.Idle, UiState.Loading -> item("w_loading") { LoadingRows() }
        is UiState.Error -> item("w_error") { ErrorPanel(state.msg, retry) }
        is UiState.Success -> {
            val c = state.data
            if (c.key != key) {
                item("w_loading") { LoadingRows() }
            } else {
                item("w_fresh") { FreshnessLine(c.updatedAt, c.note, Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                content(c)
            }
        }
    }
}

// ---------------- চলমান ওয়ার ----------------

@Composable
private fun ScoreSide(c: WarClan, total: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c.name, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text("${c.stars} ★", color = Pal.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
        Text("${fmt1(c.destructionPercentage)}%", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
        Text("অ্যাটাক ${c.attacks}/$total", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Scoreboard(w: ClanWar) {
    val total = w.teamSize * w.attacksPerMember
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(), radius = 22.dp) {
        Row(verticalAlignment = Alignment.Top) {
            ScoreSide(w.clan, total, Modifier.weight(1f))
            Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Pill(stateLabel(w.state), stateColor(w.state))
                Text("${w.teamSize} vs ${w.teamSize}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                outcome(w)?.let {
                    Pill(
                        when (it) { 1 -> "জয়"; -1 -> "হার"; else -> "ড্র" },
                        when (it) { 1 -> Pal.Green; -1 -> Pal.Red; else -> Pal.TextLo },
                        Modifier.padding(top = 6.dp),
                    )
                }
            }
            ScoreSide(w.opponent, total, Modifier.weight(1f))
        }
        val t = timeLine(w)
        if (t.isNotEmpty()) {
            Text(t, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        }
    }
}

@Composable
private fun WarMemberRow(m: WarMember, others: List<WarMember>, war: ClanWar, onPlayer: (String) -> Unit) {
    Panel(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
        radius = 16.dp, padding = 10.dp,
        onClick = { onPlayer(m.tag.removePrefix("#")) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${m.mapPosition}", Modifier.width(28.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold, color = Pal.TextLo)
            HallBadge(m.townhallLevel, 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(m.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (m.attacks.isEmpty()) {
                    when (war.state) {
                        "inWar" -> Text("এখনো অ্যাটাক করেননি", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                        "warEnded" -> Text("অ্যাটাক করেননি", color = Pal.Red, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    m.attacks.forEach { a ->
                        val pos = others.firstOrNull { it.tag == a.defenderTag }?.mapPosition
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(starsText(a.stars), color = Pal.Gold, fontSize = 13.sp)
                            Text("  ${a.destructionPercentage.toInt()}%", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                            if (pos != null) Text("  → #$pos", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

/** স্কোরবোর্ড ও দুই পক্ষের সদস্যদের অ্যাটাক */
private fun LazyListScope.warBodyItems(war: ClanWar, side: Int, onSide: (Int) -> Unit, onPlayer: (String) -> Unit) {
    item("war_score") { Scoreboard(war) }
    if (war.clan.members.isNotEmpty()) {
        item("war_side") {
            Segmented(
                listOf("আমাদের সদস্য", "প্রতিপক্ষ"), side, onSide,
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
            )
        }
        val mine = if (side == 0) war.clan.members else war.opponent.members
        val others = if (side == 0) war.opponent.members else war.clan.members
        items(mine.sortedBy { it.mapPosition }, key = { "war_${side}_${it.tag}" }) { m ->
            WarMemberRow(m, others, war, onPlayer)
        }
    }
}

fun LazyListScope.warSection(
    state: UiState<Cached<ClanWar>>,
    tag: String,
    side: Int,
    onSide: (Int) -> Unit,
    onPlayer: (String) -> Unit,
    retry: () -> Unit,
) {
    cachedItems(state, tag, retry) { c ->
        val w = c.value
        if (w.state == "notInWar" || w.state.isBlank()) {
            item("war_none") { InfoPanel("এখন কোনো যুদ্ধ চলছে না", "যুদ্ধ শুরু হলে এখানে স্কোর ও সদস্যদের অ্যাটাক দেখা যাবে।") }
        } else {
            warBodyItems(w, side, onSide, onPlayer)
        }
    }
}

// ---------------- ওয়ার লগ ----------------

@Composable
private fun WarLogRow(e: WarLogEntry) {
    val isCwl = e.result == null && e.opponent.name.isBlank()
    val (label, color) = when {
        isCwl -> "CWL" to Pal.Violet
        e.result == "win" -> "জয়" to Pal.Green
        e.result == "lose" -> "হার" to Pal.Red
        else -> "ড্র" to Pal.TextLo
    }
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth(), radius = 18.dp, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (isCwl) "ক্ল্যান ওয়ার লিগ" else e.opponent.name,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(label, color)
                    Text(
                        "${e.teamSize} vs ${e.teamSize}  ${dateText(e.endTime)}",
                        color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (isCwl) {
                    Text("${e.clan.stars} ★", color = Pal.Gold, fontWeight = FontWeight.ExtraBold)
                } else {
                    Text("${e.clan.stars} - ${e.opponent.stars} ★", color = Pal.Gold, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${fmt1(e.clan.destructionPercentage)}% - ${fmt1(e.opponent.destructionPercentage)}%",
                        color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

fun LazyListScope.warLogSection(state: UiState<Cached<WarLog>>, tag: String, retry: () -> Unit) {
    cachedItems(state, tag, retry) { c ->
        if (c.value.items.isEmpty()) {
            item("log_empty") { InfoPanel("ওয়ার লগ খালি", "এই ক্ল্যানের এখনো কোনো যুদ্ধের রেকর্ড নেই।") }
        } else {
            itemsIndexed(c.value.items, key = { i, _ -> "log_$i" }) { _, e -> WarLogRow(e) }
        }
    }
}

// ---------------- CWL ----------------

private data class Standing(
    val tag: String,
    val name: String,
    val wins: Int,
    val stars: Int,
    val destruction: Double,
) {
    /** CWL র‍্যাংকিং: স্টার + প্রতিটি জয়ের জন্য ১০ বোনাস স্টার */
    val score get() = stars + 10 * wins
}

private fun standings(cwl: CwlUi): List<Standing> {
    val stars = HashMap<String, Int>()
    val dest = HashMap<String, Double>()
    val wins = HashMap<String, Int>()
    val names = LinkedHashMap<String, String>()
    cwl.group.clans.forEach { names[it.tag] = it.name }
    for (r in cwl.rounds) for (w in r.wars) {
        if (w.state != "inWar" && w.state != "warEnded") continue
        for (c in listOf(w.clan, w.opponent)) {
            stars[c.tag] = (stars[c.tag] ?: 0) + c.stars
            dest[c.tag] = (dest[c.tag] ?: 0.0) + c.destructionPercentage
        }
        when (outcome(w)) {
            1 -> wins[w.clan.tag] = (wins[w.clan.tag] ?: 0) + 1
            -1 -> wins[w.opponent.tag] = (wins[w.opponent.tag] ?: 0) + 1
            else -> {}
        }
    }
    return names.map { (t, n) -> Standing(t, n, wins[t] ?: 0, stars[t] ?: 0, dest[t] ?: 0.0) }
        .sortedWith(compareByDescending<Standing> { it.score }.thenByDescending { it.destruction })
}

@Composable
private fun StandingsTable(cwl: CwlUi, tag: String) {
    val rows = standings(cwl)
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(), radius = 20.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("গ্রুপ র‍্যাংকিং", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Text("স্কোর", Modifier.width(48.dp), color = Pal.TextLo, textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall)
            Text("জয়", Modifier.width(36.dp), color = Pal.TextLo, textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall)
            Text("ধ্বংস", Modifier.width(60.dp), color = Pal.TextLo, textAlign = TextAlign.End, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(6.dp))
        rows.forEachIndexed { i, s ->
            val me = s.tag.removePrefix("#") == tag
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (me) Pal.PanelHi else Color.Transparent)
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", Modifier.width(22.dp), color = if (i < 3) Pal.Gold else Pal.TextLo, fontWeight = FontWeight.ExtraBold)
                Text(
                    s.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (me) Pal.Gold else Pal.Text, fontWeight = if (me) FontWeight.Bold else FontWeight.Normal,
                )
                Text("${s.score}", Modifier.width(48.dp), textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
                Text("${s.wins}", Modifier.width(36.dp), textAlign = TextAlign.End)
                Text("${s.destruction.toInt()}%", Modifier.width(60.dp), textAlign = TextAlign.End, color = Pal.TextLo)
            }
        }
        Text(
            "স্কোর = স্টার + প্রতি জয়ে ১০ বোনাস স্টার। স্কোর সমান হলে মোট ধ্বংস দিয়ে ক্রম ঠিক হয়।",
            color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

fun LazyListScope.cwlSection(
    state: UiState<Cached<CwlUi>>,
    tag: String,
    round: Int,
    onRound: (Int) -> Unit,
    side: Int,
    onSide: (Int) -> Unit,
    onPlayer: (String) -> Unit,
    retry: () -> Unit,
) {
    cachedItems(state, tag, retry) { c ->
        val cwl = c.value
        item("cwl_head") {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("সিজন ${cwl.group.season}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Pill(stateLabel(cwl.group.state), stateColor(cwl.group.state))
            }
        }
        item("cwl_table") { StandingsTable(cwl, tag) }

        val rounds = cwl.rounds
        val latest = rounds.lastOrNull { it.wars.isNotEmpty() }?.round ?: 1
        val sel = if (round in 1..rounds.size) round else latest
        item("cwl_rounds") {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(rounds, key = { it.round }) { r ->
                    val on = r.round == sel
                    Text(
                        "রাউন্ড ${r.round}",
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (on) Pal.Gold else Pal.PanelHi)
                            .clickable { onRound(r.round) }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        color = if (on) Pal.OnGold else if (r.wars.isEmpty()) Pal.Line else Pal.TextLo,
                        fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    )
                }
            }
        }
        val ourWar = rounds.getOrNull(sel - 1)?.wars?.firstOrNull { involves(it, tag) }?.let { orient(it, tag) }
        if (ourWar == null) {
            item("cwl_none") { InfoPanel("এই রাউন্ড এখনো শুরু হয়নি", "রাউন্ড শুরু হলে এখানে যুদ্ধের তথ্য আসবে।") }
        } else {
            warBodyItems(ourWar, side, onSide, onPlayer)
        }
    }
}
