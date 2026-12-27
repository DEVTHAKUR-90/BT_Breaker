package com.venice.btbreaker

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator

class BreakerApp : Application() {

    lateinit var settings: Settings
        private set
    lateinit var store: Store
        private set
    lateinit var engine: Engine
        private set

    override fun onCreate() {
        super.onCreate()
        settings = Settings(this)
        store = Store(this)
        engine = Engine(this, settings, store) { ok -> buzz(ok) }
    }

    private fun buzz(ok: Boolean) {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (ok) v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 28, 55, 28), -1))
        else v.vibrate(VibrationEffect.createOneShot(16, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
