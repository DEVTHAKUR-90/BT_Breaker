package com.venice.btbreaker

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class RadioCtl(private val ctx: Context) {

    private val adapter: BluetoothAdapter?
        get() = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    suspend fun cycle(worker: RadioWorker): Boolean {
        val a = adapter ?: return false
        worker.run(RadioWorker.P_NORMAL) { runCatching { a.disable() } }
        withTimeoutOrNull(9_000) { awaitState(BluetoothAdapter.STATE_OFF) }
        val back = worker.run(RadioWorker.P_NORMAL) {
            runCatching { a.enable() }
            withTimeoutOrNull(9_000) { awaitState(BluetoothAdapter.STATE_ON) }
        }
        return back == true
    }

    /** setScanMode returns boolean, so it is not exposed as a property setter. */
    fun pageOnly() {
        val a = adapter ?: return
        runCatching {
            BluetoothAdapter::class.java
                .getMethod("setScanMode", Int::class.javaPrimitiveType)
                .invoke(a, BluetoothAdapter.SCAN_MODE_CONNECTABLE)
        }
    }

    fun profileState(profile: Int): Int {
        val a = adapter ?: return BluetoothProfile.STATE_DISCONNECTED
        return runCatching {
            BluetoothAdapter::class.java
                .getMethod("getProfileConnectionState", Int::class.javaPrimitiveType)
                .invoke(a, profile) as Int
        }.getOrDefault(BluetoothProfile.STATE_DISCONNECTED)
    }

    private suspend fun awaitState(want: Int): Boolean = suspendCancellableCoroutine { cont ->
        val rx = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                if (i?.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1) == want) {
                    runCatching { ctx.unregisterReceiver(this) }
                    if (cont.isActive) cont.resume(true)
                }
            }
        }
        ContextCompat.registerReceiver(
            ctx, rx, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        cont.invokeOnCancellation { runCatching { ctx.unregisterReceiver(rx) } }
    }
}
