package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.NotificationSoundPlayer
import com.example.data.model.NotificationSoundOption
import kotlinx.coroutines.CoroutineScope

object AppNotificationHelper {
    private const val CHANNEL_ID = "mastercard_push_channel"
    private const val CHANNEL_NAME = "MasterCard Activity & Comments"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showPushNotification(
        context: Context,
        title: String,
        body: String,
        soundOption: NotificationSoundOption,
        scope: CoroutineScope
    ) {
        ensureChannel(context)
        if (soundOption != NotificationSoundOption.SILENT) {
            NotificationSoundPlayer.play(soundOption, scope)
        }
        if (!hasNotificationPermission(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setSilent(true) // Audio played cleanly via NotificationSoundPlayer

        try {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts for new comments, uploads, and account updates"
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
