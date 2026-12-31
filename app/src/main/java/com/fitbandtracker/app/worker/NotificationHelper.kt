package com.fitbandtracker.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fitbandtracker.app.MainActivity
import com.fitbandtracker.app.R

object NotificationHelper {
    const val CHANNEL_WATER_ID = "fitband_water_reminders"
    const val NOTIFICATION_WATER_ID = 1001
    const val ACTION_ADD_WATER = "com.fitbandtracker.app.ACTION_ADD_WATER"
    const val EXTRA_WATER_AMOUNT_ML = "extra_water_amount_ml"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_WATER_ID,
            "Rappels d'hydratation",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Rappels intelligents d'hydratation avec actions rapides +250 ml / +500 ml."
        }
        manager.createNotificationChannel(channel)
    }

    fun showWaterReminderNotification(
        context: Context,
        consumedMl: Int,
        targetMl: Int,
        isPostWorkoutBonus: Boolean = false,
        workoutTitle: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        createChannels(context)

        val remaining = (targetMl - consumedMl).coerceAtLeast(0)
        val title = if (isPostWorkoutBonus) {
            "Récupération post-séance : hydratez-vous !"
        } else {
            "Pause hydratation — FitBandTracker"
        }
        val body = if (isPostWorkoutBonus && !workoutTitle.isNullOrBlank()) {
            "Bravo pour « $workoutTitle » ! Objectif adapté : $consumedMl / $targetMl ml (reste $remaining ml)."
        } else {
            "Progression du jour : $consumedMl / $targetMl ml (il reste $remaining ml)."
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val add250PendingIntent = createWaterActionPendingIntent(context, 250, 201)
        val add500PendingIntent = createWaterActionPendingIntent(context, 500, 202)

        val notification = NotificationCompat.Builder(context, CHANNEL_WATER_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_water_drop, "+250 ml", add250PendingIntent)
            .addAction(R.drawable.ic_water_drop, "+500 ml", add500PendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_WATER_ID, notification)
    }

    fun cancelWaterNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_WATER_ID)
    }

    private fun createWaterActionPendingIntent(
        context: Context,
        amountMl: Int,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, WaterActionReceiver::class.java).apply {
            action = ACTION_ADD_WATER
            putExtra(EXTRA_WATER_AMOUNT_ML, amountMl)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
