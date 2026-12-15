package com.sanggi.shealth.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.sanggi.shealth.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * 운동 중에만 켜지는 포그라운드 서비스.
 * - 알림창에 운동 경과 시간 / 휴식 카운트다운 표시 (+15초 · 건너뛰기 버튼)
 * - 앱을 내려도(유튜브 시청 등) 휴식 종료 시 이어폰으로 알림음 + 음성 + 진동
 */
class WorkoutService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: RestAlertPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var scheduledEnd = 0L

    private val finishRunnable = Runnable { onRestFinished() }
    private val tickRunnables = mutableListOf<Runnable>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
        player = RestAlertPlayer(this)
        startInForeground()
        scope.launch {
            WorkoutTimerState.state
                .map { Triple(it.workoutActive, it.restEndMillis, it.restLabel + "|" + it.nextLabel + "|" + it.workoutTitle) }
                .distinctUntilChanged()
                .collect {
                    val s = WorkoutTimerState.current
                    if (!s.workoutActive) {
                        stopSelfCleanly()
                        return@collect
                    }
                    reschedule(s)
                    notifyCurrent()
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ADD_15 -> WorkoutTimerState.update {
                if (it.resting) it.copy(restEndMillis = it.restEndMillis + 15_000L, restTotalSec = it.restTotalSec + 15) else it
            }
            ACTION_SKIP -> WorkoutTimerState.update { it.copy(restEndMillis = 0L) }
            else -> Unit
        }
        startInForeground()
        return START_NOT_STICKY
    }

    private fun startInForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(), type)
        } catch (_: Exception) {
        }
    }

    private fun reschedule(s: TimerSnapshot) {
        if (s.restEndMillis == scheduledEnd) return
        handler.removeCallbacks(finishRunnable)
        tickRunnables.forEach { handler.removeCallbacks(it) }
        tickRunnables.clear()
        scheduledEnd = s.restEndMillis
        if (!s.resting) {
            releaseWakeLock()
            return
        }
        val remain = s.restEndMillis - System.currentTimeMillis()
        if (remain <= 0L) {
            onRestFinished()
            return
        }
        acquireWakeLock(remain + 10_000L)
        handler.postDelayed(finishRunnable, remain)
        if (s.preBeep && s.alertMode != com.sanggi.shealth.model.RestAlertMode.VIBRATE) {
            for (sec in 1..3) {
                val at = remain - sec * 1000L
                if (at > 0L) {
                    val r = Runnable { player?.tick(WorkoutTimerState.current.alertVolume * 0.7f) }
                    tickRunnables.add(r)
                    handler.postDelayed(r, at)
                }
            }
        }
    }

    private fun onRestFinished() {
        val s = WorkoutTimerState.current
        if (!s.resting) return
        // 화면이 꺼져 Handler가 늦게 깨어난 경우를 대비해 실제 시각으로 다시 확인
        val late = System.currentTimeMillis() - s.restEndMillis
        if (late < -500L) {
            scheduledEnd = 0L
            reschedule(s)
            return
        }
        val speech = if (s.nextLabel.isNotBlank()) "휴식 끝. ${s.nextLabel} 시작하세요." else "휴식 끝. 다음 세트 시작하세요."
        player?.playFinish(s.alertMode, s.alertVolume, speech)
        showDoneHeadsUp(s)
        WorkoutTimerState.update { it.copy(restEndMillis = 0L) }
        handler.postDelayed({ releaseWakeLock() }, 6_000L)
    }

    private fun showDoneHeadsUp(s: TimerSnapshot) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val n = NotificationCompat.Builder(this, CHANNEL_DONE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("휴식 끝! 다음 세트 시작하세요")
            .setContentText(s.nextLabel.ifBlank { s.restLabel })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setTimeoutAfter(15_000L)
            .setContentIntent(openAppIntent())
            .build()
        runCatching { nm.notify(NOTIF_DONE_ID, n) }
    }

    private fun notifyCurrent() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(NOTIF_ID, buildNotification()) }
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_WORKOUT, true)
        }
        return PendingIntent.getActivity(this, 10, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun serviceAction(action: String, code: Int): PendingIntent {
        val i = Intent(this, WorkoutService::class.java).setAction(action)
        return PendingIntent.getService(this, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun buildNotification(): Notification {
        val s = WorkoutTimerState.current
        val b = NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(openAppIntent())
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (s.resting) {
            b.setContentTitle("휴식 중 · ${s.restLabel}")
                .setContentText(if (s.nextLabel.isNotBlank()) "다음: ${s.nextLabel}" else "곧 다음 세트")
                .setWhen(s.restEndMillis)
                .setChronometerCountDown(true)
                .addAction(0, "+15초", serviceAction(ACTION_ADD_15, 21))
                .addAction(0, "건너뛰기", serviceAction(ACTION_SKIP, 22))
        } else {
            b.setContentTitle("운동 중 · ${s.workoutTitle}")
                .setContentText("세트를 마치면 앱에서 ✓를 눌러 휴식 타이머를 시작하세요")
                .setWhen(if (s.workoutStartMillis > 0L) s.workoutStartMillis else System.currentTimeMillis())
                .setChronometerCountDown(false)
        }
        return b.build()
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sanggi:rest").apply { setReferenceCounted(false) }
            }
            wakeLock?.acquire(timeoutMs)
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
    }

    private fun stopSelfCleanly() {
        handler.removeCallbacksAndMessages(null)
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        releaseWakeLock()
        player?.release()
        player = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ONGOING = "sanggi_workout_ongoing"
        const val CHANNEL_DONE = "sanggi_rest_done_v2"
        const val NOTIF_ID = 7001
        const val NOTIF_DONE_ID = 7003
        const val ACTION_ADD_15 = "com.sanggi.shealth.REST_ADD_15"
        const val ACTION_SKIP = "com.sanggi.shealth.REST_SKIP"

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ongoing = NotificationChannel(CHANNEL_ONGOING, "운동 진행 · 휴식 타이머", NotificationManager.IMPORTANCE_LOW).apply {
                description = "운동 경과 시간과 휴식 카운트다운 (소리 없음)"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            val done = NotificationChannel(CHANNEL_DONE, "휴식 종료 알림", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "휴식이 끝나면 화면 위에 표시 (소리는 앱이 이어폰으로 직접 재생)"
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(ongoing)
            nm.createNotificationChannel(done)
        }

        /** 운동 시작 시(앱이 화면에 있을 때) 호출 */
        fun start(context: Context) {
            val i = Intent(context, WorkoutService::class.java)
            runCatching { ContextCompat.startForegroundService(context, i) }
        }
    }
}
