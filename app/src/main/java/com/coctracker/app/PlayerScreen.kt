@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.coctracker.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PlayerScreen(vm: MainViewModel, tag: String, onBack: () -> Unit, onClan: (String) -> Unit) {
    LaunchedEffect(tag) { vm.loadPlayer(tag) }
    val state by vm.player.collectAsStateWithLifecycle()
    val saved by vm.savedTags.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Pal.Night)) {
        StateCrossfade(state) { st -> when (val s = st) {
            UiState.Idle, UiState.Loading -> LoadingSkeleton(onBack)
            is UiState.Error -> ErrorState(s.msg, { vm.loadPlayer(tag) }, onBack)
            is UiState.Success -> {
                val ui = s.data
                if (ui.player.tag.removePrefix("#") != tag) {
                    LoadingSkeleton(onBack)
                } else {
                    PlayerContent(
                        ui,
                        fixedVillage = null,
                        onRefresh = { vm.refreshPlayer(tag) },
                        onBack = onBack,
                        onSearch = null,
                        isSaved = saved.any { it.tag == tag },
                        onToggleSave = { vm.toggleSave(tag, ui.player.name, ui.player.townHallLevel) },
                        onClan = onClan,
                    )
                }
            }
        } }
    }
}

/** বটম ট্যাব (হোম/বিল্ডার): লগইন করা অ্যাকাউন্টের নিজের প্রোফাইল */
@Composable
fun MyVillageScreen(
    vm: MainViewModel,
    activeTag: String,
    village: String,
    onSearch: () -> Unit,
    onClan: (String) -> Unit,
) {
    val me by vm.me.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Pal.Night)) {
        StateCrossfade(me) { st -> when (val s = st) {
            UiState.Idle, UiState.Loading -> LoadingSkeleton(null)
            is UiState.Error -> ErrorState(s.msg, { vm.loadMe(activeTag) }, null)
            is UiState.Success -> {
                if (s.data.player.tag.removePrefix("#") != activeTag) {
                    LoadingSkeleton(null)
                } else {
                    PlayerContent(
                        s.data,
                        fixedVillage = village,
                        onRefresh = { vm.refreshMe(activeTag) },
                        onBack = null,
                        onSearch = onSearch,
                        isSaved = false,
                        onToggleSave = null,
                        onClan = onClan,
                    )
                }
            }
        } }
    }
}

@Composable
private fun PlayerContent(
    ui: PlayerUi,
    fixedVillage: String?, // null হলে হোম/বিল্ডার টগল দেখায়; না হলে বটম ট্যাবের নির্দিষ্ট ভিলেজ
    onRefresh: () -> Unit,
    onBack: (() -> Unit)?,
    onSearch: (() -> Unit)?,
    isSaved: Boolean,
    onToggleSave: (() -> Unit)?,
    onClan: (String) -> Unit,
) {
    val p = ui.player
    val hasBuilder = ui.sectionsOf(BUILDER).isNotEmpty()
    var villageState by rememberSaveable { mutableStateOf(HOME) }
    val village = fixedVillage ?: if (hasBuilder) villageState else HOME
    var tab by rememberSaveable(village) { mutableStateOf(0) }
    var onlyPending by rememberSaveable { mutableStateOf(false) }
    val sections = ui.sectionsOf(village)
    val idx = tab.coerceIn(0, maxOf(0, sections.lastIndex))
    val current = sections.getOrNull(idx)
    val accent = current?.section?.accent() ?: Pal.Gold
    val rows = current?.rows.orEmpty().let { r -> if (onlyPending) r.filter { it.level < it.max } else r }

    CocPullRefresh(isRefreshing = ui.refreshing, onRefresh = onRefresh) {
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.fillMaxWidth().background(Pal.Panel).statusBarsPadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন", onBack)
                    } else {
                        Text(
                            if (village == HOME) "হোম ভিলেজ" else "বিল্ডার বেস",
                            style = MaterialTheme.typography.titleMedium, color = Pal.TextLo,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (onSearch != null) {
                        RoundIconButton(Icons.Default.Search, "খুঁজুন", onSearch)
                    }
                    if (onToggleSave != null) {
                        Spacer(Modifier.size(8.dp))
                        RoundIconButton(
                            Icons.Default.Star,
                            if (isSaved) "সেভ থেকে সরান" else "সেভ করুন",
                            onToggleSave,
                            tint = if (isSaved) Pal.Gold else Pal.TextLo,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HallBadge(if (village == BUILDER) p.builderHallLevel ?: 0 else p.townHallLevel, 46.dp, builder = village == BUILDER)
                            Spacer(Modifier.size(12.dp))
                            Column {
                                Text(p.name, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(p.tag, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        p.clan?.let { c ->
                            Text(
                                "ক্ল্যান: ${c.name}",
                                Modifier.padding(top = 12.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Pal.PanelHi)
                                    .clickable { onClan(c.tag.removePrefix("#")) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                color = Pal.Text, style = MaterialTheme.typography.labelMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.size(12.dp))
                    RingProgress(ui.percentOf(village), 96.dp)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (ui.remainingOf(village) > 0) "ম্যাক্স হতে আর ${ui.remainingOf(village)} লেভেল বাকি" else "সবকিছু ম্যাক্স",
                    color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                )
                FreshnessLine(ui.updatedAt, ui.note, Modifier.padding(top = 2.dp))
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (fixedVillage == null && hasBuilder) {
                    Segmented(
                        listOf("হোম ভিলেজ", "বিল্ডার বেস"),
                        if (village == HOME) 0 else 1,
                        { villageState = if (it == 0) HOME else BUILDER },
                        Modifier.fillMaxWidth(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (village == HOME) {
                        StatTile("ট্রফি", "${p.trophies}", Modifier.weight(1f), Pal.Gold)
                        StatTile("ওয়ার স্টার", "${p.warStars}", Modifier.weight(1f))
                        StatTile("দান করেছেন", "${p.donations}", Modifier.weight(1f))
                    } else {
                        StatTile("বিল্ডার হল", "${p.builderHallLevel ?: 0}", Modifier.weight(1f), Pal.Gold)
                        StatTile("বিল্ডার ট্রফি", "${p.builderBaseTrophies}", Modifier.weight(1f))
                        StatTile("ম্যাক্স", "${ui.percentOf(BUILDER)}%", Modifier.weight(1f))
                    }
                }
            }
        }

        stickyHeader {
            Column(Modifier.fillMaxWidth().background(Pal.Night).padding(top = 4.dp, bottom = 6.dp)) {
                if (sections.isNotEmpty()) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(sections) { i, s ->
                            val sel = i == idx
                            val c = s.section.accent()
                            val chipBg by animateColorAsState(if (sel) c else Pal.PanelHi, tween(220), label = "chipBg")
                            val chipFg by animateColorAsState(if (sel) Pal.OnGold else Pal.TextLo, tween(220), label = "chipFg")
                            Text(
                                "${s.section.label} ${s.percent}%",
                                Modifier.clip(RoundedCornerShape(50))
                                    .background(chipBg)
                                    .clickable { tab = i }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                color = chipFg,
                                fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("যেগুলো ম্যাক্স হয়নি শুধু সেগুলো", Modifier.weight(1f), color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = onlyPending, onCheckedChange = { onlyPending = it },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = Pal.Gold, checkedThumbColor = Pal.OnGold,
                                uncheckedTrackColor = Pal.PanelHi, uncheckedThumbColor = Pal.TextLo,
                                uncheckedBorderColor = Pal.Line,
                            ),
                        )
                    }
                }
            }
        }

        current?.let { sp ->
            item("summary_${sp.section.name}") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sp.section.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${sp.sumLevel}/${sp.sumMax} লেভেল পূর্ণ",
                                color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Text("${sp.percent}%", color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    AnimatedBar(sp.percent / 100f, accent, 6.dp)
                }
            }
        }

        if (sections.isEmpty()) {
            item {
                Text("এই প্লেয়ারের জন্য লেভেল ডেটা পাওয়া যায়নি।", Modifier.padding(20.dp), color = Pal.TextLo)
            }
        } else if (rows.isEmpty()) {
            item {
                Panel(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("এই ট্যাবের সবকিছু ম্যাক্স", fontWeight = FontWeight.Bold, color = Pal.Green)
                    Text("বাকি কিছু নেই। অন্য ট্যাব দেখুন।", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            items(rows, key = { it.name }) { r -> ItemCard(r, accent, current?.section ?: Section.TROOPS, Modifier.animateItem()) }
        }
        item { Disclaimer(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) }
        item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
    }
    }
}

@Composable
private fun ItemCard(r: ItemRow, accent: Color, section: Section, modifier: Modifier = Modifier) {
    val maxed = r.level >= r.max
    val color = if (maxed) Pal.Green else accent
    Panel(modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth(), radius = 18.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(section, r.name, color)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        r.owner?.let { Text(it, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall) }
                    }
                    Text("${r.level}", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text(" / ${r.max}", color = Pal.TextLo, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                AnimatedBar(if (r.max == 0) 0f else r.level.toFloat() / r.max, color)
                Spacer(Modifier.height(8.dp))
                if (maxed) Pill("ম্যাক্স", Pal.Green) else Pill("বাকি ${r.max - r.level} লেভেল", accent)
            }
        }
    }
}
