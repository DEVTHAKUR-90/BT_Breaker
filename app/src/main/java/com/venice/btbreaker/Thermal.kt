package com.venice.btbreaker

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

class Thermal(private val ctx: Context) {

    fun throttle(): Float {
        val level = (ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val status = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING

        if (!charging && level in 1..12) return 0.5f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = ctx.getSystemService(PowerManager::class.java)
            val thermal = pm?.currentThermalStatus ?: 0
            if (thermal >= PowerManager.THERMAL_STATUS_SEVERE) return 0.5f
            if (thermal >= PowerManager.THERMAL_STATUS_MODERATE) return 0.75f
        }
        return 1f
    }
}
