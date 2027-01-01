package com.androidcode.app.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.androidcode.app.R
import com.androidcode.app.ui.MainActivity

class EngineService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var startedForeground = false

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        applyState()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
            working = false
            keepAlive = false
        }
        releaseLocks()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    private fun applyState() {
        val work = working
        val keep = keepAlive
        if (!work && !keep) {
            if (!startedForeground) {
                // A startForegroundService() request still requires startForeground() before stopping.
                startForegroundCompat(buildNotification(false))
                startedForeground = true
            }
            shutdown()
            return
        }
        startForegroundCompat(buildNotification(work))
        startedForeground = true
        if (work) acquireLocks() else releaseLocks()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun shutdown() {
        releaseLocks()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        startedForeground = false
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun acquireLocks() {
        val pm = getSystemService(PowerManager::class.java)
        val wl = wakeLock ?: runCatching {
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AndroidCode:work").apply { setReferenceCounted(false) }
        }.getOrNull().also { wakeLock = it }
        if (wl != null && !wl.isHeld) runCatching { wl.acquire() }

        val wm = applicationContext.getSystemService(WifiManager::class.java)
        val wifi = wifiLock ?: runCatching {
            val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                else WifiManager.WIFI_MODE_FULL_HIGH_PERF
            wm?.createWifiLock(mode, "AndroidCode:net")?.apply { setReferenceCounted(false) }
        }.getOrNull().also { wifiLock = it }
        if (wifi != null && !wifi.isHeld) runCatching { wifi.acquire() }
    }

    private fun releaseLocks() {
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        runCatching { wifiLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
        wifiLock = null
    }

    private fun buildNotification(work: Boolean): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Segundo plano", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Mantiene los chats activos con la app en segundo plano"
                setShowBadge(false)
            }
        )
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(if (work) "El modelo está respondiendo" else "AndroidCode sigue activo")
            .setContentText(if (work) "Termina la respuesta en segundo plano" else "Listo para continuar donde lo dejaste")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    companion object {
        private const val CHANNEL = "work"
        private const val NOTIFICATION_ID = 1

        @Volatile
        private var working = false
        @Volatile
        private var keepAlive = false
        @Volatile
        private var instance: EngineService? = null

        @Synchronized
        fun setState(context: Context, working: Boolean, keepAlive: Boolean) {
            val need = working || keepAlive
            if (this.working == working && this.keepAlive == keepAlive) {
                if (!need || instance != null) return
            }
            this.working = working
            this.keepAlive = keepAlive
            val app = context.applicationContext
            if (!need) {
                val inst = instance
                if (inst != null) inst.applyState()
                else runCatching { app.stopService(Intent(app, EngineService::class.java)) }
                return
            }
            val inst = instance
            if (inst != null) {
                inst.applyState()
                return
            }
            runCatching { app.startForegroundService(Intent(app, EngineService::class.java)) }
        }

        @Synchronized
        fun stop(context: Context) {
            working = false
            keepAlive = false
            val app = context.applicationContext
            val inst = instance
            if (inst != null) inst.applyState()
            runCatching { app.stopService(Intent(app, EngineService::class.java)) }
        }
    }
}
