package com.venice.btbreaker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.Target
import com.venice.btbreaker.Tier

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(color.copy(alpha = 0.13f), RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) {
        Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun TierPill(t: Target) {
    val (l, c) = when (t.tier) {
        Tier.OWNED -> "OWNED" to Signal
        Tier.STRANGER_PAIRABLE -> "PAIRABLE" to Warn
        Tier.STRANGER_LOCKED -> "LOCKED" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Pill(l, c)
}

@Composable
fun ConfidenceBar(value: Float, modifier: Modifier = Modifier) {
    val v by animateFloatAsState(value.coerceIn(0.04f, 1f), label = "c")
    val c = when { value >= 0.7f -> Signal; value >= 0.45f -> Warn; else -> Danger }
    Box(
        modifier.fillMaxWidth().height(3.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
    ) {
        Box(Modifier.fillMaxWidth(v).height(3.dp).background(c, RoundedCornerShape(50)))
    }
}

@Composable
fun Meta(vararg parts: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        parts.filter { it.isNotBlank() }.forEach {
            Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
