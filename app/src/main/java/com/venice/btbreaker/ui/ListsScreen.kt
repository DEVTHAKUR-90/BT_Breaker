package com.venice.btbreaker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.BreakerState
import com.venice.btbreaker.LogLine
import com.venice.btbreaker.Outcome

@Composable
fun WatchlistScreen(state: BreakerState, onChase: () -> Unit, onSelect: (String) -> Unit) {
    val watched = state.targets.filter { state.watchlist.contains(it.mac) }
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Watchlist", fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = onChase, enabled = watched.isNotEmpty()) { Text("Chase") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(watched, key = { it.mac }) { t ->
                Surface(
                    onClick = { onSelect(t.mac) },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(11.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(t.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                            TierPill(t)
                        }
                        Meta(t.distanceText, "win ${(t.successRate * 100).toInt()}%", "${t.attempts} tries")
                    }
                }
            }
            if (watched.isEmpty()) {
                item {
                    Text("Star a device on the radar to auto-attack it.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp))
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(log: List<LogLine>, onExport: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Attempts", fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = onExport, enabled = log.isNotEmpty()) { Text("CSV") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(log.reversed()) { l ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(l.outcome.name, if (l.outcome == Outcome.OK) Signal else IceDim)
                    Column(Modifier.weight(1f).padding(start = 5.dp)) {
                        Text(l.mac, fontSize = 10.sp)
                        Text(l.note, fontSize = 9.sp, maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(l.vector.name.lowercase(), fontSize = 9.sp)
                }
            }
            if (log.isEmpty()) {
                item {
                    Text("No attempts yet.", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp))
                }
            }
        }
    }
}
