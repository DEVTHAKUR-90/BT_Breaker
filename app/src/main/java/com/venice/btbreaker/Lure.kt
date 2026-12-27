package com.venice.btbreaker

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.ParcelUuid
import java.util.UUID

class Lure(private val ctx: Context) {

    companion object {
        val DEVICE_INFO: UUID = UUID.fromString("0000180A-0000-1000-8000-00805F9B34FB")
        val BATTERY: UUID = UUID.fromString("0000180F-0000-1000-8000-00805F9B34FB")
        val BATTERY_LEVEL: UUID = UUID.fromString("00002A19-0000-1000-8000-00805F9B34FB")
    }

    private val adapter get() =
        (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    private var server: BluetoothGattServer? = null
    private var originalName: String? = null
    private var callback: AdvertiseCallback? = null

    @Volatile private var active = false

    val isActive: Boolean get() = active

    @SuppressLint("MissingPermission")
    fun start(name: String): Boolean = runCatching {
        val a = adapter ?: return false
        if (!a.isEnabled) return false

        originalName = a.name
        val mgr = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val srv = mgr.openGattServer(ctx, object : BluetoothGattServerCallback() {}) ?: return false
        server = srv

        val battery = BluetoothGattService(BATTERY, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        battery.addCharacteristic(
            BluetoothGattCharacteristic(
                BATTERY_LEVEL,
                BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
            ).apply { value = byteArrayOf(87) }
        )
        runCatching { srv.addService(battery) }
        runCatching {
            srv.addService(BluetoothGattService(DEVICE_INFO, BluetoothGattService.SERVICE_TYPE_PRIMARY))
        }

        val cb = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) { active = true }
            override fun onStartFailure(errorCode: Int) { active = false }
        }
        callback = cb

        a.bluetoothLeAdvertiser?.startAdvertising(
            AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(true)
                .setTimeout(0)
                .build(),
            AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .addServiceUuid(ParcelUuid(BATTERY))
                .build(),
            cb
        )
        a.name = name.take(24)
        true
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun stop() {
        active = false
        runCatching { adapter?.bluetoothLeAdvertiser?.stopAdvertising(callback ?: object : AdvertiseCallback() {}) }
        runCatching { server?.clearServices() }
        runCatching { server?.close() }
        server = null
        callback = null
        originalName?.let { runCatching { adapter?.name = it } }
        originalName = null
    }
}
