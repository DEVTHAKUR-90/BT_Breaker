package com.venice.btbreaker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.LogLine
import com.venice.btbreaker.Outcome

@Composable
fun TimelineStrip(log: List<LogLine>) {
    val recent = log.takeLast(70)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row {
            Text("TRACE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("  ${log.count { it.outcome == Outcome.OK }}/${log.size} ok", fontSize = 9.sp, color = Signal)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 3.dp)) {
            items(recent) { l ->
                val c = when (l.outcome) {
                    Outcome.OK -> Signal
                    Outcome.STACK_BUSY -> MaterialTheme.colorScheme.onSurfaceVariant
                    Outcome.REJECTED -> Warn
                    else -> Danger
                }
                Box(Modifier.width(4.dp).height(16.dp).background(c.copy(alpha = 0.85f), RoundedCornerShape(2.dp)))
            }
        }
    }
}
