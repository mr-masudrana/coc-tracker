package com.coctracker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
fun ClanScreen(vm: MainViewModel, tag: String, onBack: () -> Unit, onPlayer: (String) -> Unit) {
    LaunchedEffect(tag) { vm.loadClan(tag) }
    val state by vm.clan.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Pal.Night)) {
        when (val s = state) {
            UiState.Idle, UiState.Loading -> LoadingSkeleton(onBack)
            is UiState.Error -> ErrorState(s.msg, { vm.loadClan(tag) }, onBack)
            is UiState.Success -> {
                if (s.data.tag.removePrefix("#") != tag) LoadingSkeleton(onBack)
                else ClanContent(s.data, onBack, onPlayer)
            }
        }
    }
}

@Composable
private fun ClanContent(c: Clan, onBack: () -> Unit, onPlayer: (String) -> Unit) {
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottom + 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().background(Pal.Panel).statusBarsPadding().padding(16.dp)) {
                RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন", onBack)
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

        item {
            Text(
                "সদস্য তালিকা",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp),
            )
        }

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
        item { Disclaimer(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) }
    }
}
