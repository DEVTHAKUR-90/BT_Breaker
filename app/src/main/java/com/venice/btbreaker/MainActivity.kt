package com.venice.btbreaker

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.venice.btbreaker.ui.AppNav
import com.venice.btbreaker.ui.BreakerTheme

class MainActivity : ComponentActivity() {

    private val app by lazy { application as BreakerApp }

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (Perms.granted(this)) startEngine()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BreakerTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val blocked = Perms.blocked(this)
                    if (blocked != null) {
                        Gate(blocked) { permLauncher.launch(Perms.required()) }
                    } else {
                        val state by app.engine.state.collectAsStateWithLifecycle()
                        AppNav(state, app.settings, app.engine)
                    }
                }
            }
        }

        if (Perms.granted(this)) startEngine() else permLauncher.launch(Perms.required())
    }

    private fun startEngine() =
        ContextCompat.startForegroundService(this, Intent(this, BreakerService::class.java))

    @Composable
    private fun Gate(reason: String, onGrant: () -> Unit) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("BT Breaker", fontSize = 26.sp)
            Text(reason, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onGrant) { Text("Grant") }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Button(onClick = {
                    runCatching {
                        startActivity(
                            Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                .setData(android.net.Uri.parse("package:$packageName"))
                        )
                    }
                }) { Text("Exempt from battery saver") }
            }
        }
    }
}
