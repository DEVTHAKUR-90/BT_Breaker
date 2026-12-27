package com.venice.btbreaker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.DeviceKind
import com.venice.btbreaker.Vector

@Composable
fun HeatmapScreen(rate: (DeviceKind, Vector) -> Float, seen: (DeviceKind) -> Boolean) {
    val kinds = DeviceKind.entries.filter(seen)
    val vectors = Vector.entries

    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("Learned matrix", fontSize = 19.sp)
        Text("Win rate per kind and vector. Plans reorder from this.",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (kinds.isEmpty()) {
            Text("No attempts recorded yet.", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
            return@Column
        }

        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.width(66.dp).height(15.dp))
            vectors.forEach {
                Text(it.name.take(3), fontSize = 7.sp, maxLines = 1, modifier = Modifier.width(23.dp))
            }
        }

        kinds.forEach { k ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(k.name.lowercase().take(8), fontSize = 9.sp, maxLines = 1, modifier = Modifier.width(66.dp))
                vectors.forEach { v ->
                    val r = rate(k, v)
                    val tried = r > 0f
                    val c = when {
                        !tried -> MaterialTheme.colorScheme.surfaceVariant
                        r >= 0.6f -> Signal
                        r >= 0.3f -> Warn
                        else -> Danger
                    }
                    Box(
                        Modifier.size(width = 23.dp, height = 19.dp)
                            .background(c.copy(alpha = if (tried) 0.85f else 0.32f), RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 5.dp)) {
            listOf(Signal to "≥60%", Warn to "30–59%", Danger to "<30%").forEach { (c, l) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(c, RoundedCornerShape(2.dp)))
                    Text(" $l", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
