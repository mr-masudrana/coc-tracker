@file:OptIn(ExperimentalMaterial3Api::class)

package com.coctracker.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private val Green = Color(0xFF2E7D32)

@Composable
fun App(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm,
                onPlayer = { nav.navigate("player/$it") },
                onClan = { nav.navigate("clan/$it") },
            )
        }
        composable("player/{tag}") { e ->
            PlayerScreen(
                vm, e.arguments?.getString("tag").orEmpty(),
                onBack = { nav.popBackStack() },
                onClan = { nav.navigate("clan/$it") },
            )
        }
        composable("clan/{tag}") { e ->
            ClanScreen(
                vm, e.arguments?.getString("tag").orEmpty(),
                onBack = { nav.popBackStack() },
                onPlayer = { nav.navigate("player/$it") },
            )
        }
    }
}

@Composable
fun HomeScreen(vm: MainViewModel, onPlayer: (String) -> Unit, onClan: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    val saved by vm.savedTags.collectAsStateWithLifecycle()
    val clean = cleanTag(input)
    Scaffold(topBar = { TopAppBar(title = { Text("CoC Tracker") }) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp)) {
            if (BuildConfig.COC_TOKEN.isBlank()) {
                Text("⚠ COC_TOKEN সেট করা নেই (README দেখুন)", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("ট্যাগ (#ABC123)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onPlayer(clean) }, enabled = clean.length >= 3) { Text("প্লেয়ার") }
                OutlinedButton(onClick = { onClan(clean) }, enabled = clean.length >= 3) { Text("ক্ল্যান") }
            }
            Spacer(Modifier.height(16.dp))
            Text("সেভ করা প্লেয়ার", fontWeight = FontWeight.Bold)
            LazyColumn {
                items(saved, key = { it.tag }) { s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPlayer(s.tag) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name)
                            Text("#${s.tag}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { vm.remove(s.tag) }) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছুন")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun PlayerScreen(vm: MainViewModel, tag: String, onBack: () -> Unit, onClan: (String) -> Unit) {
    LaunchedEffect(tag) { vm.loadPlayer(tag) }
    val state by vm.player.collectAsStateWithLifecycle()
    val saved by vm.savedTags.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("#$tag") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন") }
            },
        )
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Idle, UiState.Loading ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> ErrorBox(s.msg) { vm.loadPlayer(tag) }
                is UiState.Success -> {
                    val ui = s.data
                    if (ui.player.tag.removePrefix("#") != tag) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        PlayerContent(
                            ui,
                            isSaved = saved.any { it.tag == tag },
                            onToggleSave = { vm.toggleSave(tag, ui.player.name) },
                            onClan = onClan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerContent(
    ui: PlayerUi,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onClan: (String) -> Unit,
) {
    val p = ui.player
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Card(Modifier.fillMaxWidth().padding(12.dp)) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("TH${p.townHallLevel} • XP ${p.expLevel} • 🏆 ${p.trophies} • ⭐ ${p.warStars}")
                    }
                    TextButton(onClick = onToggleSave) { Text(if (isSaved) "সেভ করা ✓" else "সেভ করুন") }
                }
                p.clan?.let { c ->
                    TextButton(onClick = { onClan(c.tag.removePrefix("#")) }) { Text("ক্ল্যান: ${c.name}") }
                }
                Spacer(Modifier.height(4.dp))
                Text("সব মিলিয়ে: ${ui.percent}% ম্যাক্স (বাকি ${ui.remaining} লেভেল)")
                LinearProgressIndicator(
                    progress = { if (ui.totalMax == 0) 0f else ui.totalLevel.toFloat() / ui.totalMax },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
        val sections = ui.sections
        if (sections.isEmpty()) {
            Text("ডেটা পাওয়া যায়নি", Modifier.padding(16.dp))
            return@Column
        }
        val idx = tab.coerceIn(0, sections.lastIndex)
        ScrollableTabRow(selectedTabIndex = idx, edgePadding = 8.dp) {
            sections.forEachIndexed { i, s ->
                Tab(selected = i == idx, onClick = { tab = i }, text = { Text("${s.section.label} ${s.percent}%") })
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            items(sections[idx].rows, key = { it.name }) { r ->
                val maxed = r.level >= r.max
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row {
                        Text(r.name, Modifier.weight(1f))
                        Text("${r.level}/${r.max}", color = if (maxed) Green else Color.Unspecified, fontWeight = FontWeight.Medium)
                    }
                    LinearProgressIndicator(
                        progress = { if (r.max == 0) 0f else (r.level.toFloat() / r.max).coerceIn(0f, 1f) },
                        color = if (maxed) Green else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ClanScreen(vm: MainViewModel, tag: String, onBack: () -> Unit, onPlayer: (String) -> Unit) {
    LaunchedEffect(tag) { vm.loadClan(tag) }
    val state by vm.clan.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("ক্ল্যান #$tag") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন") }
            },
        )
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Idle, UiState.Loading ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                is UiState.Error -> ErrorBox(s.msg) { vm.loadClan(tag) }
                is UiState.Success -> {
                    val c = s.data
                    if (c.tag.removePrefix("#") != tag) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                            item {
                                Card(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(c.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text("লেভেল ${c.clanLevel} • সদস্য ${c.members}/50 • পয়েন্ট ${c.clanPoints}")
                                        Text("ওয়ার: ${c.warWins}W / ${c.warTies}T / ${c.warLosses}L • স্ট্রিক ${c.warWinStreak}")
                                        if (c.type.isNotBlank()) Text("জয়েন: ${c.type} • মিন TH ${c.requiredTownhallLevel} • মিন 🏆 ${c.requiredTrophies}")
                                        if (c.description.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(c.description, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("সদস্য", fontWeight = FontWeight.Bold)
                            }
                            items(c.memberList.sortedBy { it.clanRank }, key = { it.tag }) { m ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable { onPlayer(m.tag.removePrefix("#")) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${m.clanRank}", Modifier.padding(end = 8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(m.name)
                                        Text(
                                            "TH${m.townHallLevel} • ${m.role} • দান ${m.donations}/${m.donationsReceived}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Text("🏆 ${m.trophies}")
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBox(msg: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(msg, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text("আবার চেষ্টা করুন") }
    }
}
