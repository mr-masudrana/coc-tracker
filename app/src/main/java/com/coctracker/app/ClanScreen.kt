@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.coctracker.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private fun roleLabel(role: String) = when (role) {
    "leader" -> "লিডার"
    "coLeader" -> "কো-লিডার"
    "admin" -> "এল্ডার"
    else -> "সদস্য"
}

private fun joinLabel(type: String) = when (type) {
    "open" -> "সবার জন্য খোলা"
    "inviteOnly" -> "আমন্ত্রণ লাগবে"
    "closed" -> "বন্ধ"
    else -> type
}

@Composable
fun ClanScreen(
    vm: MainViewModel,
    tag: String,
    onBack: (() -> Unit)?,
    onSearch: (() -> Unit)?,
    onPlayer: (String) -> Unit,
) {
    LaunchedEffect(tag) { vm.loadClan(tag) }
    val state by vm.clan.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Pal.Night)) {
        StateCrossfade(state) { st -> when (val s = st) {
            UiState.Idle, UiState.Loading -> LoadingSkeleton(onBack)
            is UiState.Error -> ErrorState(s.msg, { vm.loadClan(tag) }, onBack)
            is UiState.Success -> {
                if (s.data.clan.tag.removePrefix("#") != tag) LoadingSkeleton(onBack)
                else ClanContent(s.data, vm, tag, onBack, onSearch, onPlayer)
            }
        } }
    }
}

@Composable
private fun ClanContent(
    ui: ClanUi,
    vm: MainViewModel,
    tag: String,
    onBack: (() -> Unit)?,
    onSearch: (() -> Unit)?,
    onPlayer: (String) -> Unit,
) {
    val c = ui.clan
    var section by rememberSaveable { mutableStateOf(0) } // 0 সদস্য, 1 ওয়ার, 2 ওয়ার লগ, 3 CWL
    var warSide by rememberSaveable { mutableStateOf(0) }
    var cwlRound by rememberSaveable { mutableStateOf(-1) }
    val war by vm.war.collectAsStateWithLifecycle()
    val warLog by vm.warLog.collectAsStateWithLifecycle()
    val cwl by vm.cwl.collectAsStateWithLifecycle()
    LaunchedEffect(section, tag) {
        when (section) {
            1 -> vm.loadWar(tag)
            2 -> vm.loadWarLog(tag)
            3 -> vm.loadCwl(tag)
            else -> {}
        }
    }
    val tabRefreshing: Boolean = (when (section) {
        1 -> (war as? UiState.Success)?.data?.refreshing
        2 -> (warLog as? UiState.Success)?.data?.refreshing
        3 -> (cwl as? UiState.Success)?.data?.refreshing
        else -> false
    }) == true
    val onRefresh: () -> Unit = {
        vm.refreshClan(tag)
        when (section) {
            1 -> vm.refreshWar(tag)
            2 -> vm.refreshWarLog(tag)
            3 -> vm.refreshCwl(tag)
            else -> {}
        }
    }
    CocPullRefresh(isRefreshing = ui.refreshing || tabRefreshing, onRefresh = onRefresh) {
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.fillMaxWidth().background(Pal.Panel).statusBarsPadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন", onBack)
                    } else {
                        Text("আমার ক্ল্যান", style = MaterialTheme.typography.titleMedium, color = Pal.TextLo)
                    }
                    Spacer(Modifier.weight(1f))
                    if (onSearch != null) RoundIconButton(Icons.Default.Search, "খুঁজুন", onSearch)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.size(60.dp).clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(Pal.Elixir, Pal.PanelHi))),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("লেভেল", color = Pal.Text.copy(alpha = 0.8f), fontSize = 10.sp)
                        Text("${c.clanLevel}", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(c.tag, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                        FreshnessLine(ui.updatedAt, ui.note, Modifier.padding(top = 2.dp))
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("সদস্য", "${c.members}/50", Modifier.weight(1f))
                    StatTile("ক্ল্যান পয়েন্ট", "${c.clanPoints}", Modifier.weight(1f), Pal.Gold)
                    StatTile("জয়ের ধারা", "${c.warWinStreak}", Modifier.weight(1f))
                }
                if (c.isWarLogPublic) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("ওয়ার জয়", "${c.warWins}", Modifier.weight(1f), Pal.Green)
                        StatTile("ড্র", "${c.warTies}", Modifier.weight(1f))
                        StatTile("হার", "${c.warLosses}", Modifier.weight(1f), Pal.Red)
                    }
                } else {
                    Text("ওয়ার লগ প্রাইভেট, তাই জয়-হারের হিসাব দেখানো যাচ্ছে না।", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Panel(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), radius = 18.dp) {
                Text("জয়েন করার শর্ত", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.type.isNotBlank()) Pill(joinLabel(c.type), Pal.Spell)
                    Pill("কমপক্ষে TH${c.requiredTownhallLevel}", Pal.Gold)
                    Pill("${c.requiredTrophies} ট্রফি", Pal.Elixir)
                }
                if (c.description.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(c.description, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        stickyHeader {
            Column(Modifier.fillMaxWidth().background(Pal.Night).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Segmented(listOf("সদস্য", "ওয়ার", "ওয়ার লগ", "CWL"), section, { section = it }, Modifier.fillMaxWidth())
            }
        }

        if (section == 0) {

        items(c.memberList.sortedBy { it.clanRank }, key = { it.tag }) { m ->
            Panel(
                Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth(),
                radius = 18.dp, padding = 12.dp,
                onClick = { onPlayer(m.tag.removePrefix("#")) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${m.clanRank}",
                        Modifier.width(30.dp),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (m.clanRank <= 3) Pal.Gold else Pal.TextLo,
                    )
                    HallBadge(m.townHallLevel, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Pill(roleLabel(m.role), if (m.role == "member") Pal.TextLo else Pal.Gold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${m.trophies}", fontWeight = FontWeight.ExtraBold, color = Pal.Gold)
                        Text("দান ${m.donations}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        }
        when (section) {
            1 -> warSection(war, tag, warSide, { warSide = it }, onPlayer) { vm.refreshWar(tag) }
            2 -> warLogSection(warLog, tag) { vm.refreshWarLog(tag) }
            3 -> cwlSection(cwl, tag, cwlRound, { cwlRound = it }, warSide, { warSide = it }, onPlayer) { vm.refreshCwl(tag) }
            else -> {}
        }
        item { Disclaimer(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) }
        item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
    }
    }
}

/** বটম ট্যাব (ক্ল্যান): লগইন করা অ্যাকাউন্টের নিজের ক্ল্যান */
@Composable
fun MyClanScreen(vm: MainViewModel, activeTag: String, onSearch: () -> Unit, onPlayer: (String) -> Unit) {
    val me by vm.me.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Pal.Night)) {
        StateCrossfade(me) { st -> when (val s = st) {
            UiState.Idle, UiState.Loading -> LoadingSkeleton(null)
            is UiState.Error -> ErrorState(s.msg, { vm.loadMe(activeTag) }, null)
            is UiState.Success -> {
                val p = s.data.player
                val clan = p.clan
                when {
                    p.tag.removePrefix("#") != activeTag -> LoadingSkeleton(null)
                    clan == null -> NoClan(onSearch)
                    else -> ClanScreen(vm, clan.tag.removePrefix("#"), null, onSearch, onPlayer)
                }
            }
        } }
    }
}

@Composable
private fun NoClan(onSearch: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("আপনি এখন কোনো ক্ল্যানে নেই", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("চাইলে ট্যাগ দিয়ে যেকোনো ক্ল্যান খুঁজে দেখতে পারেন।", color = Pal.TextLo, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onSearch,
            colors = ButtonDefaults.buttonColors(containerColor = Pal.Gold, contentColor = Pal.OnGold),
            shape = RoundedCornerShape(14.dp),
        ) { Text("ক্ল্যান খুঁজুন", fontWeight = FontWeight.Bold) }
    }
}
