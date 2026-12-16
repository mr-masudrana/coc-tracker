package com.coctracker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** বটম ট্যাব (অ্যাকাউন্ট): সক্রিয় অ্যাকাউন্ট, সুইচ, যোগ করা ও লগআউট */
@Composable
fun AccountScreen(
    vm: MainViewModel,
    session: Session.In,
    onSearch: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val me by vm.me.collectAsStateWithLifecycle()
    val active = session.active

    LazyColumn(Modifier.fillMaxSize().background(Pal.Night)) {
        item {
            Row(
                Modifier.fillMaxWidth().background(Pal.Panel).statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("অ্যাকাউন্ট", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                RoundIconButton(Icons.Default.Search, "খুঁজুন", onSearch)
            }
        }

        item {
            Panel(Modifier.padding(16.dp).fillMaxWidth(), radius = 24.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (active.th > 0) HallBadge(active.th, 56.dp)
                    else Avatar(active.name.take(1).uppercase().ifBlank { "?" }, Pal.Gold, 56.dp)
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(active.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("#${active.tag}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                    }
                }
                val m = me
                if (m is UiState.Success && m.data.player.tag.removePrefix("#") == active.tag) {
                    val p = m.data.player
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                        StatTile("ট্রফি", "${p.trophies}", Modifier.weight(1f), Pal.Gold)
                        StatTile("ওয়ার স্টার", "${p.warStars}", Modifier.weight(1f))
                        StatTile("XP লেভেল", "${p.expLevel}", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Text(
                "সব অ্যাকাউন্ট",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
        }

        items(session.accounts, key = { it.tag }) { a ->
            val sel = a.tag == active.tag
            Panel(
                Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth(),
                radius = 18.dp, padding = 12.dp,
                onClick = { vm.switchAccount(a.tag) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (a.th > 0) HallBadge(a.th, 42.dp)
                    else Avatar(a.name.take(1).uppercase().ifBlank { "?" }, Pal.Gold, 42.dp)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("#${a.tag}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
                    }
                    if (sel) Icon(Icons.Default.Check, "সক্রিয়", tint = Pal.Gold)
                }
            }
        }

        item {
            Column(Modifier.padding(16.dp)) {
                OutlinedButton(
                    onClick = onAddAccount,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("অ্যাকাউন্ট যোগ করুন", color = Pal.Gold, fontWeight = FontWeight.SemiBold) }
                TextButton(
                    onClick = { vm.logout(active.tag) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("এই অ্যাকাউন্ট থেকে লগআউট", color = Pal.Red) }
            }
        }

        item { Disclaimer(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) }
        item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
    }
}
