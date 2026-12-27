package com.venice.btbreaker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.Classifier
import com.venice.btbreaker.LogLine
import com.venice.btbreaker.Outcome
import com.venice.btbreaker.Target
import com.venice.btbreaker.Vector

@Composable
fun DeviceScreen(
    target: Target?,
    log: List<LogLine>,
    onAttack: () -> Unit,
    onWatch: () -> Unit,
    onForget: () -> Unit,
    onLure: () -> Unit,
    onBack: () -> Unit
) {
    if (target == null) {
        Column(Modifier.padding(24.dp)) {
            Text("Device gone", fontSize = 14.sp)
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    val plan = Classifier.plan(target)

    LazyColumn(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                TierPill(target)
                if (target.randomized) Pill("RANDOM MAC", Danger)
                Pill(target.transport.name, Ice)
                if (target.occupied) Pill("OCCUPIED", Warn)
            }
            Text(target.label, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            Text(target.mac, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Meta("kind ${target.kind.name.lowercase()}", "vendor ${target.vendor ?: "unknown"}")
            Meta("dist ${target.distanceText}", "rssi ${target.rssiFiltered.toInt()}dBm")
            Meta("conf ${(target.confidence * 100).toInt()}%", "${target.attempts} tries",
                "win ${(target.successRate * 100).toInt()}%")
            ConfidenceBar(target.confidence, Modifier.padding(top = 5.dp))
        }

        item {
            Text("PLAN", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
        items(plan) { v ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Pill(v.name, if (v == plan.first()) Signal else IceDim)
                Text("  ${explain(v)}", fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        item {
            Button(onClick = onAttack, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("Run ladder") }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = onWatch, modifier = Modifier.weight(1f)) {
                    Text(if (target.onWatchlist) "Unwatch" else "Watch", maxLines = 1, fontSize = 11.sp)
                }
                OutlinedButton(onClick = onLure, modifier = Modifier.weight(1f)) {
                    Text("Lure", maxLines = 1, fontSize = 11.sp)
                }
                OutlinedButton(onClick = onForget, modifier = Modifier.weight(1f)) {
                    Text("Forget", maxLines = 1, fontSize = 11.sp)
                }
            }
        }

        item {
            Text("RECENT", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        items(log.filter { it.mac == target.mac }.reversed().take(40)) { l ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(l.outcome.name, if (l.outcome == Outcome.OK) Signal else IceDim)
                Text("  ${l.vector.name.lowercase()}", fontSize = 10.sp)
                Text("  ${l.note}", fontSize = 9.sp, maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun explain(v: Vector) = when (v) {
    Vector.PAGE -> "3-burst page storm"
    Vector.SDP -> "service discovery flood"
    Vector.BOND -> "link key overwrite + camp"
    Vector.SLOT -> "HFP + A2DP + SCO hold"
    Vector.HID -> "HID host steal"
    Vector.GATT -> "LE central probe, held"
    Vector.RFCOMM -> "channel sweep 1–12"
    Vector.AVRCP -> "volume 0 + transport spam"
    Vector.SPOOF -> "name lure, peripheral mode"
}
