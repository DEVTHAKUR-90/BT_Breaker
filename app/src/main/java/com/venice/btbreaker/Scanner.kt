package com.venice.btbreaker

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

class Scanner(
    private val ctx: Context,
    private val onFound: (BluetoothDevice, Transport, Int, Int?, Int?, Int?) -> Unit,
    private val onPhase: (String) -> Unit
) {

    private val adapter get() =
        (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    @Volatile private var busy = false
    private var registered = false

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            if (i?.action != BluetoothDevice.ACTION_FOUND) return
            val d = i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
            val rssi = i.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
            onFound(d, Transport.CLASSIC, rssi, d.bluetoothClass?.deviceClass, null, null)
        }
    }

    private val le = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val r = result.scanRecord
            val appearance = runCatching {
                r?.javaClass?.getMethod("getAppearance")?.invoke(r) as? Int
            }.getOrNull()
            onFound(result.device, Transport.LE, result.rssi, null, appearance, r?.txPowerLevel)
        }
        override fun onBatchScanResults(results: MutableList<ScanResult>) =
            results.forEach { onScanResult(0, it) }
    }

    @SuppressLint("MissingPermission")
    suspend fun sweep(classicMs: Long, leMs: Long) {
        if (busy) return
        busy = true
        val a = adapter
        if (a == null || !a.isEnabled) { busy = false; return }

        ContextCompat.registerReceiver(ctx, rx, IntentFilter(BluetoothDevice.ACTION_FOUND),
            ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true

        onPhase("inquiry")
        runCatching { a.startDiscovery() }
        delay(classicMs)
        runCatching { a.cancelDiscovery() }

        onPhase("le sweep")
        runCatching {
            a.bluetoothLeScanner?.startScan(null,
                ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
                    .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
                    .setReportDelay(0)
                    .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) setLegacy(false) }
                    .build(), le)
        }
        delay(leMs)
        teardown()
        busy = false
    }

    fun teardown() {
        runCatching { adapter?.cancelDiscovery() }
        runCatching { adapter?.bluetoothLeScanner?.stopScan(le) }
        if (registered) { runCatching { ctx.unregisterReceiver(rx) }; registered = false }
    }
}
