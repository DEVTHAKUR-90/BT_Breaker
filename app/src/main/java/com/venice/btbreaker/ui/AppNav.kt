package com.venice.btbreaker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venice.btbreaker.BreakerState
import com.venice.btbreaker.DeviceKind
import com.venice.btbreaker.Engine
import com.venice.btbreaker.History
import com.venice.btbreaker.Settings
import com.venice.btbreaker.Vector

@Composable
fun AppNav(state: BreakerState, settings: Settings, engine: Engine) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<String?>(null) }
    var auto by remember { mutableStateOf(settings.autoAttack) }
    var dwell by remember { mutableStateOf(settings.dwell) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                NavigationBarItem(tab == 0 && selected == null, { tab = 0; selected = null },
                    { Icon(Icons.Filled.Radar, null) }, label = { Text("Radar", fontSize = 8.sp, maxLines = 1) })
                NavigationBarItem(tab == 1 && selected == null, { tab = 1; selected = null },
                    { Icon(Icons.Filled.Star, null) }, label = { Text("Watch", fontSize = 8.sp, maxLines = 1) })
                NavigationBarItem(tab == 2 && selected == null, { tab = 2; selected = null },
                    { Icon(Icons.Filled.GridView, null) }, label = { Text("Matrix", fontSize = 8.sp, maxLines = 1) })
                NavigationBarItem(tab == 3 && selected == null, { tab = 3; selected = null },
                    { Icon(Icons.Filled.History, null) }, label = { Text("Log", fontSize = 8.sp, maxLines = 1) })
                NavigationBarItem(tab == 4 && selected == null, { tab = 4; selected = null },
                    { Icon(Icons.Filled.Settings, null) }, label = { Text("Setup", fontSize = 8.sp, maxLines = 1) })
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            TopBar(state, engine)

            val target = state.targets.firstOrNull { it.mac == selected }
            if (target != null) {
                DeviceScreen(
                    target, state.log,
                    onAttack = { engine.attack(target.mac) },
                    onWatch = { engine.toggleWatch(target.mac) },
                    onForget = { engine.forget(target.mac); selected = null },
                    onLure = { engine.lureFor(target.mac) },
                    onBack = { selected = null }
                )
                return@Column
            }

            when (tab) {
                0 -> {
                    RadarScreen(
                        state = state,
                        modifier = Modifier.weight(1f),
                        onSelect = { selected = it.mac },
                        onWatch = { engine.toggleWatch(it) }
                    )
                    TimelineStrip(state.log)
                }
                1 -> WatchlistScreen(state, { engine.chaseAll() }) { selected = it }
                2 -> HeatmapScreen(
                    { k: DeviceKind, v: Vector -> engine.winRate(k, v) },
                    { k: DeviceKind -> state.targets.any { it.kind == k && it.attempts > 0 } }
                )
                3 -> HistoryScreen(state.log) {
                    History.export(ctx, state.log, state.targets)?.let { History.share(ctx, it) }
                }
                else -> SettingsScreen(
                    state, auto, { auto = it; settings.autoAttack = it },
                    dwell, { dwell = it; settings.dwell = it },
                    state.aggression, { settings.aggression = it; engine.applySettings() },
                    state.maxRange, { settings.maxRange = it; engine.applySettings() },
                    { engine.cycleRadio() }, { engine.dropAll() }, { engine.stopLure() }
                )
            }
        }
    }
}

@Composable
private fun TopBar(state: BreakerState, engine: Engine) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("BT BREAKER", fontSize = 13.sp, fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary)
        Text("  ${state.phaseLabel}", fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f), maxLines = 1)
        IconButton(onClick = { if (state.paused) engine.resume() else engine.pause() }) {
            Text(if (state.paused) "▶" else "❚❚", fontSize = 13.sp,
                color = if (state.paused) Warn else MaterialTheme.colorScheme.primary)
        }
    }
}
