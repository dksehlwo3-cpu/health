package com.sanggi.health;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import java.util.ArrayList;
import java.util.List;

/**
 * 운동 중에만 켜지는 포그라운드 서비스.
 * - 알림창: 운동 경과 시간 / 휴식 카운트다운 (+15초 · 건너뛰기)
 * - 앱을 내려도(유튜브 등) 휴식 종료 시 이어폰 알림음 + 음성 + 진동
 * - 시간은 '끝나는 시각' 기준이라 화면이 꺼져도 정확
 */
public class WorkoutService extends Service {
    public static final String ACTION_SYNC = "com.sanggi.health.SYNC";
    public static final String ACTION_STOP = "com.sanggi.health.STOP";
    public static final String ACTION_ADD15 = "com.sanggi.health.ADD15";
    public static final String ACTION_SKIP = "com.sanggi.health.SKIP";
    static final String CH_ONGOING = "workout_ongoing";
    static final String CH_DONE = "rest_done";
    static final int NOTIF_ID = 7101;
    static final int NOTIF_DONE = 7102;

    public interface Listener { void onRestChanged(long restEndAt); }
    public static volatile Listener listener;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Runnable> ticks = new ArrayList<>();
    private RestAlertPlayer player;
    private PowerManager.WakeLock wakeLock;

    private long workoutStart, restEndAt, scheduledEnd = -1;
    private int restTotal;
    private String title = "운동", label = "", next = "", mode = "voice";
    private float volume = 0.9f;
    private boolean preBeep = true;

    private final Runnable finish = this::onRestFinished;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannels(this);
        player = new RestAlertPlayer(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) { stopAll(); return START_NOT_STICKY; }
        if (ACTION_SYNC.equals(action)) {
            workoutStart = intent.getLongExtra("workoutStart", System.currentTimeMillis());
            restEndAt = intent.getLongExtra("restEndAt", 0);
            restTotal = intent.getIntExtra("restTotal", 0);
            title = intent.getStringExtra("title");
            label = intent.getStringExtra("label");
            next = intent.getStringExtra("next");
            mode = intent.getStringExtra("mode");
            volume = intent.getFloatExtra("volume", 0.9f);
            preBeep = intent.getBooleanExtra("preBeep", true);
            if (title == null) title = "운동";
            if (label == null) label = "";
            if (next == null) next = "";
            if (mode == null) mode = "voice";
        } else if (ACTION_ADD15.equals(action)) {
            if (restEndAt > 0) { restEndAt += 15_000; restTotal += 15; notifyJs(); }
        } else if (ACTION_SKIP.equals(action)) {
            restEndAt = 0; notifyJs();
        }
        goForeground();
        reschedule();
        return START_NOT_STICKY;
    }

    private void goForeground() {
        Notification n = build();
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(NOTIF_ID, n);
        } catch (Exception e) {
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_ID, n);
        }
    }

    private void reschedule() {
        if (restEndAt == scheduledEnd) return;
        handler.removeCallbacks(finish);
        for (Runnable r : ticks) handler.removeCallbacks(r);
        ticks.clear();
        scheduledEnd = restEndAt;
        long left = restEndAt - System.currentTimeMillis();
        if (restEndAt <= 0 || left <= 0) { releaseWake(); return; }
        acquireWake(left + 10_000);
        handler.postDelayed(finish, left);
        if (preBeep && !"vibrate".equals(mode)) {
            for (int s = 1; s <= 3; s++) {
                long at = left - s * 1000L;
                if (at > 0) {
                    Runnable r = () -> player.tick(volume * 0.7f);
                    ticks.add(r);
                    handler.postDelayed(r, at);
                }
            }
        }
    }

    private void onRestFinished() {
        if (restEndAt <= 0) return;
        long early = restEndAt - System.currentTimeMillis();
        if (early > 500) { scheduledEnd = -1; reschedule(); return; } // 늦게/일찍 깨어난 경우 다시 맞춤
        String speech = next.isEmpty() ? "휴식 끝. 다음 세트 시작하세요." : "휴식 끝. " + next + " 시작하세요.";
        player.playFinish(mode, volume, speech);
        showDone();
        restEndAt = 0;
        scheduledEnd = 0;
        notifyJs();
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_ID, build());
        handler.postDelayed(this::releaseWake, 6_000);
    }

    private void notifyJs() {
        Listener l = listener;
        if (l != null) handler.post(() -> l.onRestChanged(restEndAt));
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_ID, build());
        reschedule();
    }

    private PendingIntent openApp() {
        Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(this, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification.Action action(String act, String text, int code) {
        Intent i = new Intent(this, WorkoutService.class).setAction(act);
        PendingIntent pi = PendingIntent.getService(this, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_ff), text, pi).build();
    }

    private Notification build() {
        Notification.Builder b = new Notification.Builder(this, CH_ONGOING)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setContentIntent(openApp());
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        if (restEndAt > System.currentTimeMillis()) {
            b.setContentTitle("휴식 중 · " + label)
             .setContentText(next.isEmpty() ? "곧 다음 세트" : "다음: " + next)
             .setWhen(restEndAt)
             .setChronometerCountDown(true)
             .addAction(action(ACTION_ADD15, "+15초", 21))
             .addAction(action(ACTION_SKIP, "건너뛰기", 22));
        } else {
            b.setContentTitle("운동 중 · " + title)
             .setContentText("세트를 마치면 ✓를 눌러 휴식 타이머 시작")
             .setWhen(workoutStart > 0 ? workoutStart : System.currentTimeMillis())
             .setChronometerCountDown(false);
        }
        return b.build();
    }

    private void showDone() {
        Notification n = new Notification.Builder(this, CH_DONE)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("휴식 끝! 다음 세트 시작하세요")
                .setContentText(next.isEmpty() ? label : next)
                .setCategory(Notification.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setTimeoutAfter(15_000)
                .setContentIntent(openApp())
                .build();
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_DONE, n); } catch (Exception ignored) { }
    }

    private void acquireWake(long ms) {
        try {
            if (wakeLock == null) {
                wakeLock = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sanggi:rest");
                wakeLock.setReferenceCounted(false);
            }
            wakeLock.acquire(ms);
        } catch (Exception ignored) { }
    }

    private void releaseWake() {
        try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Exception ignored) { }
    }

    private void stopAll() {
        handler.removeCallbacksAndMessages(null);
        releaseWake();
        restEndAt = 0;
        try { stopForeground(STOP_FOREGROUND_REMOVE); } catch (Exception ignored) { }
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releaseWake();
        if (player != null) player.release();
        super.onDestroy();
    }

    public static void ensureChannels(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel a = new NotificationChannel(CH_ONGOING, "운동 진행 · 휴식 타이머", NotificationManager.IMPORTANCE_LOW);
        a.setDescription("운동 시간과 휴식 카운트다운 (소리 없음)");
        a.setSound(null, null);
        a.enableVibration(false);
        a.setShowBadge(false);
        NotificationChannel d = new NotificationChannel(CH_DONE, "휴식 종료", NotificationManager.IMPORTANCE_HIGH);
        d.setDescription("휴식이 끝나면 화면 위에 표시 (소리는 앱이 이어폰으로 직접 재생)");
        d.setSound(null, null);
        d.enableVibration(false);
        nm.createNotificationChannel(a);
        nm.createNotificationChannel(d);
    }
}
