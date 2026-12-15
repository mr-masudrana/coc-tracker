package com.coctracker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** প্লেয়ার ট্যাগ দিয়ে লগইন। onCancel != null হলে "অ্যাকাউন্ট যোগ করুন" মোড। */
@Composable
fun LoginScreen(vm: MainViewModel, onCancel: (() -> Unit)?, onDone: () -> Unit) {
    var input by remember { mutableStateOf("") }
    val state by vm.login.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.resetLogin() }
    val clean = cleanTag(input)
    val loading = state is UiState.Loading
    val go: () -> Unit = { if (clean.length >= 3 && !loading) vm.findAccount(clean) }

    Column(
        Modifier.fillMaxSize().background(Pal.Night)
            .statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        if (onCancel != null) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন", onCancel)
        } else {
            Spacer(Modifier.height(40.dp))
        }
        Spacer(Modifier.height(28.dp))

        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Pal.Gold, Pal.GoldDeep))),
            contentAlignment = Alignment.Center,
        ) { Text("CoC", color = Pal.OnGold, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp) }
        Spacer(Modifier.height(20.dp))

        val s = state
        if (s is UiState.Success) {
            val p = s.data
            Text("এটাই কি আপনার প্রোফাইল?", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            Panel(Modifier.fillMaxWidth(), radius = 24.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HallBadge(p.townHallLevel, 56.dp)
                    Spacer(Modifier.size(14.dp))
                    Column {
                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                        Text(p.tag, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("ট্রফি", "${p.trophies}", Modifier.weight(1f), Pal.Gold)
                    StatTile("ওয়ার স্টার", "${p.warStars}", Modifier.weight(1f))
                    StatTile("XP লেভেল", "${p.expLevel}", Modifier.weight(1f))
                }
                p.clan?.let {
                    Text("ক্ল্যান: ${it.name}", color = Pal.TextLo, modifier = Modifier.padding(top = 12.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.confirmLogin(p); onDone() },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Pal.Gold, contentColor = Pal.OnGold),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("হ্যাঁ, এটাই আমি", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            TextButton(onClick = { vm.resetLogin() }, modifier = Modifier.fillMaxWidth()) {
                Text("না, অন্য ট্যাগ দেব", color = Pal.TextLo)
            }
        } else {
            Text("আপনার প্লেয়ার ট্যাগ দিন", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "ট্যাগ জমা থাকলে প্রতিবার খুলেই আপনার প্রগ্রেস দেখতে পাবেন। পাসওয়ার্ড লাগে না।",
                color = Pal.TextLo, style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("#ABC123", color = Pal.TextLo) },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { input = "" }) { Icon(Icons.Default.Close, "মুছুন", tint = Pal.TextLo) }
                    }
                },
                singleLine = true,
                isError = s is UiState.Error,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Pal.Gold,
                    unfocusedBorderColor = Pal.Line,
                    cursorColor = Pal.Gold,
                    focusedTextColor = Pal.Text,
                    unfocusedTextColor = Pal.Text,
                ),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { go() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (s is UiState.Error) {
                Text(s.msg, color = Pal.Red, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = go,
                enabled = clean.length >= 3 && !loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Pal.Gold, contentColor = Pal.OnGold,
                    disabledContainerColor = Pal.PanelHi, disabledContentColor = Pal.TextLo,
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Pal.OnGold, strokeWidth = 2.5.dp)
                else Text("প্রোফাইল খুঁজুন", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(24.dp))
            Panel(Modifier.fillMaxWidth(), radius = 18.dp) {
                Text("ট্যাগ কোথায় পাবেন?", fontWeight = FontWeight.SemiBold)
                Text(
                    "গেম খুলে উপরে বাম কোণে আপনার নাম বা XP ব্যাজে ট্যাপ করুন। প্রোফাইলে নামের নিচে # দিয়ে শুরু হওয়া কোডটাই আপনার ট্যাগ।",
                    color = Pal.TextLo, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Disclaimer()
    }
}
