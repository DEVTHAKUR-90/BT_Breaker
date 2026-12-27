package com.venice.btbreaker.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.BreakerState
import com.venice.btbreaker.Target
import com.venice.btbreaker.Tier
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarScreen(
    state: BreakerState,
    modifier: Modifier = Modifier,
    onSelect: (Target) -> Unit,
    onWatch: (String) -> Unit
) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill("${state.targets.size} seen", Ice)
            Pill("${state.stats.owned} owned", Signal)
            Pill("${state.stats.held} held", Warn)
            if (state.luring) Pill("LURING", Signal)
            if (state.paused) Pill("PAUSED", Warn)
        }

        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Radar(state) }

        LazyColumn(
            Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(state.targets, key = { it.mac }) { t -> DeviceRow(t, onSelect, onWatch) }
            if (state.targets.isEmpty()) {
                item {
                    Text(
                        if (state.running) "Sweeping…" else "Not running",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Radar(state: BreakerState) {
    val tr = rememberInfiniteTransition(label = "s")
    val angle by tr.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart), label = "a"
    )

    Canvas(Modifier.fillMaxWidth().aspectRatio(1.55f)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) / 2f * 0.95f

        listOf(0.34f, 0.66f, 1f).forEach {
            drawCircle(Edge.copy(alpha = 0.65f), r * it, Offset(cx, cy), style = Stroke(1f))
        }

        val rad = Math.toRadians(angle.toDouble())
        drawArc(
            Brush.sweepGradient(listOf(Ice.copy(alpha = 0f), Ice.copy(alpha = 0.4f)), Offset(cx, cy)),
            angle - 90f, 55f, true, Offset(cx - r, cy - r), Size(r * 2, r * 2)
        )
        drawLine(
            Ice.copy(alpha = 0.45f), Offset(cx, cy),
            Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat()), 1.4f
        )

        state.targets.forEach { t ->
            val frac = ((t.distanceM.takeIf { !it.isNaN() } ?: 12.0) / state.maxRange).coerceIn(0.08, 1.0)
            val a = Math.toRadians((((t.mac.hashCode() % 360) + 360) % 360).toDouble())
            val p = Offset(cx + (r * frac * cos(a)).toFloat(), cy + (r * frac * sin(a)).toFloat())
            val c = when (t.tier) {
                Tier.OWNED -> Signal
                Tier.STRANGER_PAIRABLE -> Warn
                else -> IceDim
            }
            drawCircle(c.copy(alpha = 0.18f), 9f, p)
            drawCircle(c, 3.5f, p)
            if (t.occupied) {
                drawCircle(Warn.copy(alpha = 0.32f), 14f, p, style = Stroke(1.5f))
                drawCircle(Warn.copy(alpha = 0.15f), 20f, p, style = Stroke(1f))
            }
        }
    }
}

@Composable
private fun DeviceRow(t: Target, onSelect: (Target) -> Unit, onWatch: (String) -> Unit) {
    Surface(
        onClick = { onSelect(t) },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(13.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                    TierPill(t)
                    if (t.randomized) Pill("RND", Danger)
                }
                Meta(
                    t.kind.name.lowercase(), t.vendor ?: "", t.distanceText,
                    "${t.rssiFiltered.toInt()}dBm",
                    if (t.attempts > 0) "${(t.successRate * 100).toInt()}%" else ""
                )
                ConfidenceBar(t.confidence, Modifier.padding(top = 4.dp))
            }
            IconButton(onClick = { onWatch(t.mac) }, modifier = Modifier.padding(start = 4.dp)) {
                Icon(
                    Icons.Filled.Star, null,
                    tint = if (t.onWatchlist) Warn else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
