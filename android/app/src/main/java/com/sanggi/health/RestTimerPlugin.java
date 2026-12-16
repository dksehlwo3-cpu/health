package com.sanggi.health;

import android.content.Context;
import android.content.Intent;
import android.view.WindowManager;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** 웹 화면 ↔ 안드로이드 휴식 타이머 서비스 연결 */
@CapacitorPlugin(name = "RestTimer")
public class RestTimerPlugin extends Plugin {

    private RestAlertPlayer testPlayer;

    @Override
    public void load() {
        WorkoutService.listener = endAt -> {
            JSObject o = new JSObject();
            o.put("restEndAt", endAt);
            notifyListeners("restChanged", o);
        };
    }

    @PluginMethod
    public void sync(PluginCall call) {
        Context ctx = getContext();
        Intent i = new Intent(ctx, WorkoutService.class).setAction(WorkoutService.ACTION_SYNC);
        i.putExtra("workoutStart", (long) (double) call.getDouble("workoutStart", 0.0));
        i.putExtra("restEndAt", (long) (double) call.getDouble("restEndAt", 0.0));
        i.putExtra("restTotal", (int) (double) call.getDouble("restTotal", 0.0));
        i.putExtra("title", call.getString("title", "운동"));
        i.putExtra("label", call.getString("label", ""));
        i.putExtra("next", call.getString("next", ""));
        i.putExtra("mode", call.getString("mode", "voice"));
        i.putExtra("volume", (float) (double) call.getDouble("volume", 0.9));
        i.putExtra("preBeep", call.getBoolean("preBeep", true));
        boolean keepAwake = call.getBoolean("keepAwake", true);
        try {
            ctx.startForegroundService(i);
        } catch (Exception e) {
            // 백그라운드 시작 제한 등: 이미 실행 중이면 일반 전달
            try { ctx.startService(i); } catch (Exception ignored) { }
        }
        setKeepAwake(keepAwake);
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        Context ctx = getContext();
        try { ctx.startService(new Intent(ctx, WorkoutService.class).setAction(WorkoutService.ACTION_STOP)); } catch (Exception ignored) { }
        setKeepAwake(false);
        call.resolve();
    }

    @PluginMethod
    public void test(PluginCall call) {
        if (testPlayer == null) testPlayer = new RestAlertPlayer(getContext().getApplicationContext());
        final String mode = call.getString("mode", "voice");
        final float vol = (float) (double) call.getDouble("volume", 0.9);
        final String text = call.getString("text", "휴식 끝. 다음 세트 시작하세요.");
        // TTS 엔진 준비 시간
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> testPlayer.playFinish(mode, vol, text), 600);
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
