package com.venice.btbreaker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.BreakerState

@Composable
fun SettingsScreen(
    state: BreakerState,
    auto: Boolean, onAuto: (Boolean) -> Unit,
    dwell: Boolean, onDwell: (Boolean) -> Unit,
    aggression: Int, onAggression: (Int) -> Unit,
    range: Double, onRange: (Double) -> Unit,
    onCycle: () -> Unit, onDropAll: () -> Unit, onStopLure: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Text("Setup", fontSize = 19.sp, fontWeight = FontWeight.Bold)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Auto-attack", fontSize = 13.sp)
                Text("Fire on high-confidence targets in range", fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(auto, onAuto)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Dwell", fontSize = 13.sp)
                Text("Wait on occupied targets for the holder to drop", fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(dwell, onDwell)
        }

        Column {
            Text("Aggression", fontSize = 13.sp)
            Text(when (aggression) {
                1 -> "Careful · 2 links · 4s cooldown"
                3 -> "Hammer · 6 links · 0.8s cooldown"
                else -> "Standard · 4 links · 2s cooldown"
            }, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(aggression.toFloat(), { onAggression(it.toInt().coerceIn(1, 3)) }, valueRange = 1f..3f, steps = 1)
        }

        Column {
            Text("Range gate · ${range.toInt()}m", fontSize = 13.sp)
            Text("Further devices are listed but not attacked", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(range.toFloat(), { onRange(it.toDouble()) }, valueRange = 5f..60f)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Button(onClick = onCycle, modifier = Modifier.weight(1f)) { Text("Cycle radio", maxLines = 1, fontSize = 11.sp) }
            Button(onClick = onDropAll, modifier = Modifier.weight(1f)) { Text("Drop all", maxLines = 1, fontSize = 11.sp) }
        }
        if (state.luring) Button(onClick = onStopLure, modifier = Modifier.fillMaxWidth()) { Text("Stop lure") }

        Text("Seen ${state.stats.discovered} · taken ${state.stats.taken}", fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "No over-the-air kick exists for a third-party link. Eviction is link key overwrite, " +
                "slot saturation and winning the reconnection race.",
            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
