package com.sanggi.shealth.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sanggi.shealth.MainActivity

object RestTimerNotifier {
    private const val CHANNEL_TIMER = "sanggi_rest_timer"
    private const val CHANNEL_DONE = "sanggi_rest_done"
    private const val NOTIF_ID = 7001

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val timerCh = NotificationChannel(
            CHANNEL_TIMER,
            "세트 휴식 타이머",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "유튜브·음악 재생 중에도 끊기지 않는 휴식 카운트다운"
            setSound(null, null)
            enableVibration(false)
        }
        val doneCh = NotificationChannel(
            CHANNEL_DONE,
            "휴식 종료 알림",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "세트 간 휴식 시간이 끝났을 때 진동으로 알려줍니다"
            setSound(null, null)
            enableVibration(true)
        }
        nm.createNotificationChannel(timerCh)
        nm.createNotificationChannel(doneCh)
    }

    private fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun showCountdown(context: Context, exerciseName: String, remainingSec: Int) {
        if (!hasPermission(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val min = remainingSec / 60
        val sec = remainingSec % 60
        val timeText = String.format("%d:%02d", min, sec)

        val notif = NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("휴식 중 · $timeText 남음")
            .setContentText("다음 세트: $exerciseName")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notif)
    }

    fun showRestFinished(context: Context, exerciseName: String) {
        vibrateShort(context)
        if (!hasPermission(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("휴식 끝! 다음 세트 시작하세요")
            .setContentText(exerciseName)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notif)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID)
    }

    private fun vibrateShort(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 220), -1)
            )
        } catch (_: Exception) {
        }
    }
}
