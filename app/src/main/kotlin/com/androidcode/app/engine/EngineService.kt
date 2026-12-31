package com.androidcode.app.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.androidcode.app.R
import com.androidcode.app.ui.MainActivity

class EngineService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        on = false
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "El modelo trabajando", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("El modelo está respondiendo")
            .setContentText("AndroidCode termina la respuesta en segundo plano")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else startForeground(1, n)
        return START_NOT_STICKY
    }

    companion object {
        private const val CHANNEL = "work"
        @Volatile
        private var on = false

        @Synchronized
        fun start(context: Context) {
            if (on) return
            on = true
            val started = runCatching { context.startForegroundService(Intent(context, EngineService::class.java)) }.isSuccess
            if (!started) on = false
        }

        @Synchronized
        fun stop(context: Context) {
            if (!on) return
            on = false
            runCatching { context.stopService(Intent(context, EngineService::class.java)) }
        }
    }
}
