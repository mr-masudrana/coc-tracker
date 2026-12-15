package com.coctracker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeScreen(
    vm: MainViewModel,
    session: Session.In,
    onPlayer: (String) -> Unit,
    onClan: (String) -> Unit,
    onAddAccount: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableIntStateOf(0) } // 0 = প্লেয়ার, 1 = ক্ল্যান
    var showSwitcher by remember { mutableStateOf(false) }
    val saved by vm.savedTags.collectAsStateWithLifecycle()
    val me by vm.me.collectAsStateWithLifecycle()
    val active = session.active
    val clean = cleanTag(input)
    val canGo = clean.length >= 3
    val go: () -> Unit = {
        if (canGo) { if (mode == 0) onPlayer(clean) else onClan(clean) }
    }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(active.tag) { vm.loadMe(active.tag) }

    LazyColumn(
        Modifier.fillMaxSize().background(Pal.Night),
        contentPadding = PaddingValues(bottom = bottom + 24.dp),
    ) {
        // হেডার: সক্রিয় অ্যাকাউন্ট
        item {
            Row(
                Modifier.fillMaxWidth().background(Pal.Panel).statusBarsPadding().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (active.th > 0) HallBadge(active.th, 48.dp)
                else Avatar(active.name.take(1).uppercase().ifBlank { "?" }, Pal.Gold, 48.dp)
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(active.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("#${active.tag}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                }
                RoundIconButton(Icons.Default.Person, "অ্যাকাউন্ট বদলান", { showSwitcher = true })
            }
        }

        // আমার প্রগ্রেস
        item {
            val m = me
            when {
                m is UiState.Success && m.data.player.tag.removePrefix("#") == active.tag -> {
                    val ui = m.data
                    Panel(
                        Modifier.padding(16.dp).fillMaxWidth(), radius = 24.dp,
                        onClick = { onPlayer(active.tag) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("আমার প্রগ্রেস", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (ui.remaining > 0) "ম্যাক্স হতে আর ${ui.remaining} লেভেল বাকি" else "সবকিছু ম্যাক্স",
                                    color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                                    Pill("${ui.player.trophies} ট্রফি", Pal.Gold)
                                    ui.player.clan?.let { c ->
                                        Pill(c.name, Pal.Elixir, Modifier.clickable { onClan(c.tag.removePrefix("#")) })
                                    }
                                }
                                Text(
                                    "বিস্তারিত দেখুন",
                                    color = Pal.Gold, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                            Spacer(Modifier.size(12.dp))
                            RingProgress(ui.percent, 92.dp)
                        }
                    }
                }
                m is UiState.Error -> {
                    Panel(Modifier.padding(16.dp).fillMaxWidth(), radius = 24.dp) {
                        Text("প্রগ্রেস লোড হয়নি", fontWeight = FontWeight.SemiBold)
                        Text(m.msg, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                        TextButton(onClick = { vm.loadMe(active.tag) }) { Text("আবার চেষ্টা করুন", color = Pal.Gold) }
                    }
                }
                else -> Shimmer(Modifier.padding(16.dp).fillMaxWidth().height(132.dp))
            }
        }

        // সার্চ
        item {
            Panel(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), radius = 24.dp) {
                if (BuildConfig.COC_TOKEN.isBlank()) {
                    Text(
                        "COC_TOKEN সেট করা নেই। README দেখে টোকেন যোগ করুন।",
                        color = Pal.Red, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                Text("অন্য প্লেয়ার বা ক্ল্যান খুঁজুন", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Pal.PanelHi).padding(4.dp),
                ) {
                    listOf("প্লেয়ার", "ক্ল্যান").forEachIndexed { i, label ->
                        val sel = mode == i
                        Text(
                            label,
                            Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                .background(if (sel) Pal.Gold else Color.Transparent)
                                .clickable { mode = i }
                                .padding(vertical = 10.dp),
                            color = if (sel) Pal.OnGold else Pal.TextLo,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("ট্যাগ লিখুন বা পেস্ট করুন", color = Pal.TextLo) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Pal.TextLo) },
                    trailingIcon = {
                        if (input.isNotEmpty()) {
                            IconButton(onClick = { input = "" }) { Icon(Icons.Default.Close, "মুছুন", tint = Pal.TextLo) }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Pal.Gold,
                        unfocusedBorderColor = Pal.Line,
                        cursorColor = Pal.Gold,
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text,
                    ),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { go() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = go,
                    enabled = canGo,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Pal.Gold, contentColor = Pal.OnGold,
                        disabledContainerColor = Pal.PanelHi, disabledContentColor = Pal.TextLo,
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(if (mode == 0) "প্লেয়ার খুঁজুন" else "ক্ল্যান খুঁজুন", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }

        item {
            Text(
                "সেভ করা প্লেয়ার",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
            )
        }

        if (saved.isEmpty()) {
            item {
                Panel(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), radius = 18.dp) {
                    Text("এখানে কিছু নেই", fontWeight = FontWeight.SemiBold)
                    Text(
                        "কোনো প্লেয়ারের প্রোফাইল খুলে তারকা চিহ্নে ট্যাপ করলে সে এখানে জমা থাকবে।",
                        color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        } else {
            items(saved, key = { it.tag }) { s ->
                Panel(
                    Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth(),
                    radius = 18.dp, padding = 12.dp,
                    onClick = { onPlayer(s.tag) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (s.th > 0) HallBadge(s.th, 42.dp)
                        else Avatar(s.name.take(1).uppercase().ifBlank { "?" }, Pal.Gold, 42.dp)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${s.tag}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { vm.remove(s.tag) }) {
                            Icon(Icons.Default.Delete, "মুছে ফেলুন", tint = Pal.TextLo)
                        }
                    }
                }
            }
        }
        item { Disclaimer(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) }
    }

    if (showSwitcher) {
        Dialog(onDismissRequest = { showSwitcher = false }) {
            Panel(Modifier.fillMaxWidth(), radius = 24.dp) {
                Text("অ্যাকাউন্ট", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                session.accounts.forEach { a ->
                    val sel = a.tag == active.tag
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Pal.PanelHi else Color.Transparent)
                            .clickable { vm.switchAccount(a.tag); showSwitcher = false }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (a.th > 0) HallBadge(a.th, 40.dp)
                        else Avatar(a.name.take(1).uppercase().ifBlank { "?" }, Pal.Gold, 40.dp)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${a.tag}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                        }
                        if (sel) Icon(Icons.Default.Check, "সক্রিয়", tint = Pal.Gold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { showSwitcher = false; onAddAccount() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("অ্যাকাউন্ট যোগ করুন", color = Pal.Gold, fontWeight = FontWeight.SemiBold) }
                TextButton(
                    onClick = { showSwitcher = false; vm.logout(active.tag) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("এই অ্যাকাউন্ট থেকে লগআউট", color = Pal.Red) }
            }
        }
    }
}
