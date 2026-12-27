package com.venice.btbreaker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BreakerService : Service() {

    companion object {
        const val CHANNEL = "breaker"
        const val ID = 0x8B
    }

    private var wake: PowerManager.WakeLock? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var latest = BreakerState()
    private var collecting = false
    private val engine get() = (application as BreakerApp).engine

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        startForeground(ID, build())
        wake = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "btbreaker:run")
            .apply { acquire(45 * 60 * 1000L) }

        engine.start()

        if (!collecting) {
            collecting = true
            scope.launch {
                engine.state.collect { st ->
                    latest = st
                    update()
                }
            }
        }
        return START_STICKY
    }

    private fun build(): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun act(a: String) = PendingIntent.getBroadcast(this, a.hashCode(), Intent(a).setPackage(packageName), flags)

        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (latest.paused) "BT Breaker paused" else getString(R.string.svc_title))
            .setContentText("${latest.phaseLabel} · ${latest.stats.discovered} seen · ${latest.stats.taken} taken")
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags))
            .addAction(0, if (latest.paused) "Resume" else "Pause",
                act(if (latest.paused) "com.venice.btbreaker.RESUME" else "com.venice.btbreaker.PAUSE"))
            .addAction(0, "Stop", act("com.venice.btbreaker.STOP"))
            .setOngoing(true).setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun update() = runCatching {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(ID, build())
    }.let { }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val ch = NotificationChannel(CHANNEL, getString(R.string.svc_channel), NotificationManager.IMPORTANCE_LOW)
        ch.description = getString(R.string.svc_channel_desc)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
    }

    override fun onDestroy() {
        engine.stop()
        scope.cancel()
        runCatching { wake?.takeIf { it.isHeld }?.release() }
        super.onDestroy()
    }

    override fun onBind(i: Intent?): IBinder? = null
}
