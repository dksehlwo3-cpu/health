package com.sanggi.health;

import android.app.AlarmManager;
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
 * - 알림창: 운동 경과 / 휴식 카운트다운 (+15초 · 건너뛰기) + 지금 세트(무게×횟수)
 * - 앱을 내려도(유튜브 등) 휴식 종료 시 알림음 + 음성 + 진동
 * - 이중 안전장치: 서비스 타이머 + 시스템 알람(AlarmManager). 서비스가 멈춰도 알람이 서비스를 깨워 울림
 */
public class WorkoutService extends Service {
    public static final String ACTION_SYNC = "com.sanggi.health.SYNC";
    public static final String ACTION_STOP = "com.sanggi.health.STOP";
    public static final String ACTION_ADD15 = "com.sanggi.health.ADD15";
    public static final String ACTION_SKIP = "com.sanggi.health.SKIP";
    public static final String ACTION_ALARM = "com.sanggi.health.ALARM";
    public static final String ACTION_TEST = "com.sanggi.health.TEST";
    public static final String ACTION_PIP_DONE = "com.sanggi.health.PIP_DONE";
    static final String CH_ONGOING = "workout_ongoing";
    static final String CH_DONE = "rest_done";
    static final int NOTIF_ID = 7101;
    static final int NOTIF_DONE = 7102;

    public interface Listener { void onRestChanged(long restEndAt); void onPipAction(String action); }
    public static volatile Listener listener;
    /** 지금 휴식 중인지 (PIP 버튼 갱신용) */
    public static volatile boolean resting = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Runnable> ticks = new ArrayList<>();
    private RestAlertPlayer player;
    private PowerManager.WakeLock wakeLock;

    private long workoutStart, restEndAt, scheduledEnd = -1, lastFinished = 0;
    private int restTotal;
    private String title = "운동", label = "", next = "", pipTitle = "", pipLine = "";
    private final RestAlertPlayer.Opt opt = new RestAlertPlayer.Opt();
    private boolean preBeep = true, testOnly = false, workoutOn = false;
    private String testText = "";

    private final Runnable finish = this::onRestFinished;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannels(this);
        player = new RestAlertPlayer(this);
    }

    private void readOpt(Intent i) {
        String m = i.getStringExtra("mode"); if (m != null) opt.mode = m;
        String r = i.getStringExtra("route"); if (r != null) opt.route = r;
        String v = i.getStringExtra("voice"); if (v != null) opt.voice = v;
        opt.volume = i.getFloatExtra("volume", opt.volume);
        opt.rate = i.getFloatExtra("rate", opt.rate);
        opt.pitch = i.getFloatExtra("pitch", opt.pitch);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) { stopAll(); return START_NOT_STICKY; }
        if (ACTION_SYNC.equals(action)) {
            workoutOn = true; testOnly = false;
            workoutStart = intent.getLongExtra("workoutStart", System.currentTimeMillis());
            restEndAt = intent.getLongExtra("restEndAt", 0);
            restTotal = intent.getIntExtra("restTotal", 0);
            title = nz(intent.getStringExtra("title"), "운동");
            label = nz(intent.getStringExtra("label"), "");
            next = nz(intent.getStringExtra("next"), "");
            pipTitle = nz(intent.getStringExtra("pipTitle"), "");
            pipLine = nz(intent.getStringExtra("pipLine"), "");
            readOpt(intent);
            preBeep = intent.getBooleanExtra("preBeep", true);
        } else if (ACTION_TEST.equals(action)) {
            readOpt(intent);
            testText = nz(intent.getStringExtra("text"), "테스트");
            if (!workoutOn) { testOnly = true; title = "알람 테스트"; workoutStart = System.currentTimeMillis(); }
            int sec = intent.getIntExtra("seconds", 10);
            restEndAt = System.currentTimeMillis() + sec * 1000L;
            restTotal = sec; label = "알람 테스트"; next = "";
        } else if (ACTION_ADD15.equals(action)) {
            if (restEndAt > 0) { restEndAt += 15_000; restTotal += 15; notifyJs(); }
        } else if (ACTION_SKIP.equals(action)) {
            restEndAt = 0; notifyJs();
        } else if (ACTION_PIP_DONE.equals(action)) {
            Listener l = listener;
            if (l != null) handler.post(() -> l.onPipAction("done"));
        } else if (ACTION_ALARM.equals(action)) {
            // 시스템 알람이 깨움: 서비스 타이머가 이미 울렸으면 무시
            long end = intent.getLongExtra("endAt", 0);
            if (end > 0 && end != lastFinished) {
                if (restEndAt <= 0) { // 서비스가 새로 시작된 경우: 알람에 담긴 정보로 울림
                    readOpt(intent);
                    next = nz(intent.getStringExtra("next"), "");
                    restEndAt = end;
                    workoutOn = true;
                }
                if (restEndAt == end) { goForeground(); onRestFinished(); return START_NOT_STICKY; }
            }
        }
        goForeground();
        reschedule();
        return START_NOT_STICKY;
    }

    private static String nz(String s, String d) { return s == null ? d : s; }

    private void goForeground() {
        Notification n = build();
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(NOTIF_ID, n);
        } catch (Exception e) {
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_ID, n);
        }
    }

    private PendingIntent alarmIntent(long end) {
        Intent i = new Intent(this, WorkoutService.class).setAction(ACTION_ALARM)
                .putExtra("endAt", end).putExtra("next", next)
                .putExtra("mode", opt.mode).putExtra("route", opt.route).putExtra("voice", opt.voice)
                .putExtra("volume", opt.volume).putExtra("rate", opt.rate).putExtra("pitch", opt.pitch);
        return PendingIntent.getForegroundService(this, 31, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void setBackupAlarm(long end) {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (am == null) return;
        try {
            PendingIntent pi = alarmIntent(end);
            // 서비스 타이머가 먼저 울리도록 0.8초 늦게
            long at = end + 800;
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (Exception ignored) { }
    }

    private void cancelBackupAlarm() {
        try {
            AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (am != null) am.cancel(alarmIntent(0));
        } catch (Exception ignored) { }
    }

    private void reschedule() {
        resting = restEndAt > System.currentTimeMillis();
        MainActivity.refreshPip();
        if (restEndAt == scheduledEnd) return;
        handler.removeCallbacks(finish);
        for (Runnable r : ticks) handler.removeCallbacks(r);
        ticks.clear();
        scheduledEnd = restEndAt;
        long left = restEndAt - System.currentTimeMillis();
        if (restEndAt <= 0 || left <= 0) { cancelBackupAlarm(); releaseWake(); return; }
        acquireWake(left + 10_000);
        handler.postDelayed(finish, left);
        setBackupAlarm(restEndAt);
        if (preBeep && !"vibrate".equals(opt.mode)) {
            for (int s = 1; s <= 3; s++) {
                long at = left - s * 1000L;
                if (at > 0) {
                    Runnable r = () -> player.tick(opt);
                    ticks.add(r);
                    handler.postDelayed(r, at);
                }
            }
        }
    }

    private void onRestFinished() {
        if (restEndAt <= 0) return;
        long early = restEndAt - System.currentTimeMillis();
        if (early > 500) { scheduledEnd = -1; reschedule(); return; } // 일찍 깨어난 경우 다시 맞춤
        lastFinished = restEndAt;
        cancelBackupAlarm();
        String speech = testOnly ? testText : next.isEmpty() ? "휴식 끝! 다음 세트 시작하세요." : "휴식 끝! " + next + ".";
        final String sp = speech;
        player.whenReady(() -> player.playFinish(opt, sp));
        showDone();
        restEndAt = 0;
        scheduledEnd = 0;
        resting = false;
        MainActivity.refreshPip();
        if (testOnly) { handler.postDelayed(this::stopAll, 9_000); return; }
        notifyJs();
        handler.postDelayed(this::releaseWake, 6_000);
    }

    private void notifyJs() {
        Listener l = listener;
        long end = restEndAt;
        if (l != null) handler.post(() -> l.onRestChanged(end));
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_ID, build());
        reschedule();
    }

    private PendingIntent openApp() {
        Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(this, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent servicePi(Context c, String act, int code) {
        Intent i = new Intent(c, WorkoutService.class).setAction(act);
        return PendingIntent.getService(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification.Action action(String act, String text, int code) {
        return new Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_ff), text, servicePi(this, act, code)).build();
    }

    private Notification build() {
        Notification.Builder b = new Notification.Builder(this, CH_ONGOING)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openApp());
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        String now = pipTitle.isEmpty() ? "" : pipTitle + (pipLine.isEmpty() ? "" : " · " + pipLine);
        if (restEndAt > System.currentTimeMillis()) {
            b.setContentTitle("휴식 중 · " + label)
             .setContentText(next.isEmpty() ? "곧 다음 세트" : "다음: " + next)
             .setWhen(restEndAt)
             .setChronometerCountDown(true)
             .addAction(action(ACTION_ADD15, "+15초", 21))
             .addAction(action(ACTION_SKIP, "건너뛰기", 22));
        } else {
            b.setContentTitle("운동 중 · " + title)
             .setContentText(now.isEmpty() ? "세트를 마치면 ✓를 눌러 휴식 타이머 시작" : now)
             .setWhen(workoutStart > 0 ? workoutStart : System.currentTimeMillis())
             .setChronometerCountDown(false);
            if (!testOnly && !now.isEmpty()) b.addAction(action(ACTION_PIP_DONE, "✓ 세트 완료", 23));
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
        cancelBackupAlarm();
        releaseWake();
        restEndAt = 0;
        resting = false;
        workoutOn = false;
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
        a.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        NotificationChannel d = new NotificationChannel(CH_DONE, "휴식 종료", NotificationManager.IMPORTANCE_HIGH);
        d.setDescription("휴식이 끝나면 화면 위에 표시 (소리는 앱이 직접 재생)");
        d.setSound(null, null);
        d.enableVibration(false);
        nm.createNotificationChannel(a);
        nm.createNotificationChannel(d);
    }
}
