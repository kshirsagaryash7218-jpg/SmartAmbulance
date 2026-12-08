package com.smartambulance.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object NotificationHelper {

    private const val TAG = "AMB_NOTIFICATION"

    // New channel ID
    private const val CHANNEL_ID =
        "ambulance_alert_channel_v4"

    private const val NOTIFICATION_ID = 1001

    /**
     * Create emergency notification channel.
     */
    fun createChannel(context: Context) {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val soundUri =
            RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_ALARM
            )

        val audioAttributes =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(
                    AudioAttributes.CONTENT_TYPE_SONIFICATION
                )
                .build()

        val channel =
            NotificationChannel(
                CHANNEL_ID,
                "Ambulance Emergency Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {

                description =
                    "High priority emergency ambulance alerts"

                enableVibration(true)

                vibrationPattern =
                    longArrayOf(
                        0,
                        1000,
                        500,
                        1000,
                        500,
                        1500
                    )

                setSound(
                    soundUri,
                    audioAttributes
                )
            }

        val manager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        manager.createNotificationChannel(channel)

        Log.d(
            TAG,
            "Notification channel created: $CHANNEL_ID"
        )
    }

    /**
     * Show ambulance emergency alert.
     */
    fun showAmbulanceAlert(context: Context) {

        Log.d(
            TAG,
            "showAmbulanceAlert() called"
        )

        createChannel(context)

        // Android 13+
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            val permission =
                context.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
                )

            if (
                permission !=
                PackageManager.PERMISSION_GRANTED
            ) {

                Log.e(
                    TAG,
                    "POST_NOTIFICATIONS permission NOT granted"
                )

                return
            }

            Log.d(
                TAG,
                "POST_NOTIFICATIONS permission granted"
            )
        }

        // Check global notification setting
        if (
            !NotificationManagerCompat
                .from(context)
                .areNotificationsEnabled()
        ) {

            Log.e(
                TAG,
                "Notifications are DISABLED for this app"
            )

            return
        }

        val soundUri =
            RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_ALARM
            )

        val vibrationPattern =
            longArrayOf(
                0,
                1000,
                500,
                1000,
                500,
                1500
            )

        val notification =
            NotificationCompat.Builder(
                context,
                CHANNEL_ID
            )
                .setSmallIcon(
                    android.R.drawable.ic_dialog_alert
                )
                .setContentTitle(
                    "🚨 AMBULANCE APPROACHING"
                )
                .setContentText(
                    "Emergency ambulance detected within 500 meters."
                )
                .setPriority(
                    NotificationCompat.PRIORITY_MAX
                )
                .setCategory(
                    NotificationCompat.CATEGORY_ALARM
                )
                .setVisibility(
                    NotificationCompat.VISIBILITY_PUBLIC
                )
                .setAutoCancel(true)
                .setVibrate(
                    vibrationPattern
                )
                .setSound(soundUri)
                .build()

        try {

            NotificationManagerCompat
                .from(context)
                .notify(
                    NOTIFICATION_ID,
                    notification
                )

            Log.d(
                TAG,
                "🚨 AMBULANCE NOTIFICATION SENT SUCCESSFULLY"
            )

        } catch (e: SecurityException) {

            Log.e(
                TAG,
                "Notification permission/security error",
                e
            )

        } catch (e: Exception) {

            Log.e(
                TAG,
                "Failed to send notification",
                e
            )
        }
    }
}