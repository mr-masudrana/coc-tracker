package com.coctracker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** উপরের সার্চ বাটন থেকে খোলে: যেকোনো প্লেয়ার বা ক্ল্যান ট্যাগ দিয়ে খোঁজা, আর সেভ করা প্লেয়ার */
@Composable
fun SearchScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onPlayer: (String) -> Unit,
    onClan: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableIntStateOf(0) } // 0 = প্লেয়ার, 1 = ক্ল্যান
    val saved by vm.savedTags.collectAsStateWithLifecycle()
    val clean = cleanTag(input)
    val canGo = clean.length >= 3
    val go: () -> Unit = {
        if (canGo) { if (mode == 0) onPlayer(clean) else onClan(clean) }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    LazyColumn(Modifier.fillMaxSize().background(Pal.Night).imePadding()) {
        item {
            Row(
                Modifier.fillMaxWidth().background(Pal.Panel).statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন", onBack)
                Spacer(Modifier.size(14.dp))
                Text("খুঁজুন", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Panel(Modifier.padding(16.dp).fillMaxWidth(), radius = 24.dp) {
                if (BuildConfig.COC_TOKEN.isBlank()) {
                    Text(
                        "COC_TOKEN সেট করা নেই। README দেখে টোকেন যোগ করুন।",
                        color = Pal.Red, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                Segmented(listOf("প্লেয়ার", "ক্ল্যান"), mode, { mode = it }, Modifier.fillMaxWidth())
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
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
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
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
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
        item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
    }
}
