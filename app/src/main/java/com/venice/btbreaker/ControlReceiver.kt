package com.venice.btbreaker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ControlReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context?, intent: Intent?) {
        val app = ctx?.applicationContext as? BreakerApp ?: return
        when (intent?.action) {
            "com.venice.btbreaker.PAUSE" -> app.engine.pause()
            "com.venice.btbreaker.RESUME" -> app.engine.resume()
            "com.venice.btbreaker.STOP" -> ctx.stopService(Intent(ctx, BreakerService::class.java))
        }
    }
}
