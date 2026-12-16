package com.sanggi.health;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.speech.tts.Voice;
import android.view.WindowManager;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.List;

/** 웹 화면 ↔ 안드로이드 휴식 타이머 서비스 연결 */
@CapacitorPlugin(name = "RestTimer")
public class RestTimerPlugin extends Plugin {

    private RestAlertPlayer testPlayer;

    @Override
    public void load() {
        WorkoutService.listener = new WorkoutService.Listener() {
            @Override public void onRestChanged(long endAt) {
                JSObject o = new JSObject();
                o.put("restEndAt", endAt);
                notifyListeners("restChanged", o);
            }
            @Override public void onPipAction(String action) {
                JSObject o = new JSObject();
                o.put("action", action);
                notifyListeners("pipAction", o);
            }
        };
        MainActivity.pipListener = pip -> {
            JSObject o = new JSObject();
            o.put("pip", pip);
            notifyListeners("pipMode", o);
        };
    }

    private static void putOpt(Intent i, PluginCall call) {
        i.putExtra("mode", call.getString("mode", "voice"));
        i.putExtra("route", call.getString("route", "media"));
        i.putExtra("voice", call.getString("voice", ""));
        i.putExtra("volume", (float) (double) call.getDouble("volume", 0.9));
        i.putExtra("rate", (float) (double) call.getDouble("rate", 0.85));
        i.putExtra("pitch", (float) (double) call.getDouble("pitch", 1.05));
    }

    private static RestAlertPlayer.Opt opt(PluginCall call) {
        RestAlertPlayer.Opt o = new RestAlertPlayer.Opt();
        o.mode = call.getString("mode", "voice");
        o.route = call.getString("route", "media");
        o.voice = call.getString("voice", "");
        o.volume = (float) (double) call.getDouble("volume", 0.9);
        o.rate = (float) (double) call.getDouble("rate", 0.85);
        o.pitch = (float) (double) call.getDouble("pitch", 1.05);
        return o;
    }

    private void start(Intent i) {
        Context ctx = getContext();
        try {
            ctx.startForegroundService(i);
        } catch (Exception e) {
            try { ctx.startService(i); } catch (Exception ignored) { }
        }
    }

    @PluginMethod
    public void sync(PluginCall call) {
        Intent i = new Intent(getContext(), WorkoutService.class).setAction(WorkoutService.ACTION_SYNC);
        i.putExtra("workoutStart", (long) (double) call.getDouble("workoutStart", 0.0));
        i.putExtra("restEndAt", (long) (double) call.getDouble("restEndAt", 0.0));
        i.putExtra("restTotal", (int) (double) call.getDouble("restTotal", 0.0));
        i.putExtra("title", call.getString("title", "운동"));
        i.putExtra("label", call.getString("label", ""));
        i.putExtra("next", call.getString("next", ""));
        i.putExtra("pipTitle", call.getString("pipTitle", ""));
        i.putExtra("pipLine", call.getString("pipLine", ""));
        i.putExtra("preBeep", call.getBoolean("preBeep", true));
        putOpt(i, call);
        start(i);
        setKeepAwake(call.getBoolean("keepAwake", true));
        MainActivity.setPipEnabled(true);
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        Context ctx = getContext();
        try { ctx.startService(new Intent(ctx, WorkoutService.class).setAction(WorkoutService.ACTION_STOP)); } catch (Exception ignored) { }
        setKeepAwake(false);
        MainActivity.setPipEnabled(false);
        call.resolve();
    }

    private RestAlertPlayer player() {
        if (testPlayer == null) testPlayer = new RestAlertPlayer(getContext().getApplicationContext());
        return testPlayer;
    }

    @PluginMethod
    public void test(PluginCall call) {
        final RestAlertPlayer.Opt o = opt(call);
        final String text = call.getString("text", "휴식 끝! 다음 세트 시작하세요.");
        player().whenReady(() -> player().playFinish(o, text));
        call.resolve();
    }

    /** 실전 테스트: 실제 서비스로 N초 뒤 울림 (앱을 내리고 확인) */
    @PluginMethod
    public void testBackground(PluginCall call) {
        Intent i = new Intent(getContext(), WorkoutService.class).setAction(WorkoutService.ACTION_TEST);
        i.putExtra("seconds", (int) (double) call.getDouble("seconds", 10.0));
        i.putExtra("text", call.getString("text", "테스트 성공!"));
        putOpt(i, call);
        start(i);
        call.resolve();
    }

    @PluginMethod
    public void voices(PluginCall call) {
        final RestAlertPlayer p = player();
        p.whenReady(() -> {
            JSArray arr = new JSArray();
            List<Voice> list = p.koreanVoices();
            for (Voice v : list) {
                JSObject o = new JSObject();
                o.put("name", v.getName());
                o.put("network", v.isNetworkConnectionRequired());
                o.put("quality", v.getQuality());
                arr.put(o);
            }
            JSObject r = new JSObject();
            r.put("voices", arr);
            r.put("engine", p.engine());
            call.resolve(r);
        });
    }

    /** 알람이 막히는 원인 점검 */
    @PluginMethod
    public void health(PluginCall call) {
        Context c = getContext();
        JSObject r = new JSObject();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        r.put("notifications", nm != null && nm.areNotificationsEnabled());
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        r.put("battery", pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName()));
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        r.put("exact", Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms()));
        call.resolve(r);
    }

    /** 배터리 최적화 예외 요청 (삼성: 백그라운드에서 앱이 멈추지 않게) */
    @PluginMethod
    public void fixBattery(PluginCall call) {
        Context c = getContext();
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + c.getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
            } catch (Exception ignored) { }
        }
        call.resolve();
    }

    /** 음성 엔진/목소리 설치 화면 */
    @PluginMethod
    public void openTtsSettings(PluginCall call) {
        try {
            Intent i = new Intent("com.android.settings.TTS_SETTINGS");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Settings.ACTION_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(i);
            } catch (Exception ignored) { }
        }
        call.resolve();
    }

    private void setKeepAwake(boolean on) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (on) getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
    }
}
