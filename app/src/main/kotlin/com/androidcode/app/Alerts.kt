package com.androidcode.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.androidcode.app.ui.MainActivity

object Alerts {
    const val EXTRA_SESSION = "com.androidcode.app.SESSION_ID"
    private const val CHANNEL = "session_alerts"
    private const val TAG = "session-alert"

    private var player: MediaPlayer? = null

    private fun soundUri(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/${R.raw.notify_chime}")

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(CHANNEL, "Respuestas y encuestas", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisa cuando el modelo termina una respuesta o pide una encuesta"
            setSound(soundUri(context), attrs)
            enableVibration(true)
            setShowBadge(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.areNotificationsEnabled()
    }

    fun playChime(context: Context) {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            am.getStreamVolume(AudioManager.STREAM_NOTIFICATION) == 0) return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val mp = MediaPlayer.create(
                context.applicationContext,
                R.raw.notify_chime,
                attrs,
                AudioManager.AUDIO_SESSION_ID_GENERATE,
            ) ?: return
            synchronized(this) {
                player?.let { old ->
                    runCatching { old.stop() }
                    runCatching { old.release() }
                }
                player = mp
            }
            mp.setOnCompletionListener { done ->
                synchronized(this) {
                    if (player === done) player = null
                }
                runCatching { done.release() }
            }
            mp.start()
        }
    }

    fun notify(context: Context, sessionId: String, title: String, body: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SESSION, sessionId)
            data = Uri.parse("androidcode://session/" + Uri.encode(sessionId))
        }
        val open = PendingIntent.getActivity(
            context,
            sessionId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(false)
            .build()
        val id = sessionId.hashCode()
        nm.cancel(TAG, id)
        nm.notify(TAG, id, n)
    }

    fun cancel(context: Context, sessionId: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.cancel(TAG, sessionId.hashCode())
    }
}
