package com.sanggi.health;

import android.Manifest;
import android.app.PendingIntent;
import android.app.PictureInPictureParams;
import android.app.RemoteAction;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import com.getcapacitor.BridgeActivity;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BridgeActivity {
    /** 운동 중이면 홈으로 나갈 때 작은 화면(PIP)으로 */
    static volatile boolean pipEnabled = false;
    private static WeakReference<MainActivity> current = new WeakReference<>(null);
    public interface PipListener { void onPipMode(boolean pip); }
    static volatile PipListener pipListener;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(RestTimerPlugin.class);
        registerPlugin(SanggiPlugin.class);
        super.onCreate(savedInstanceState);
        current = new WeakReference<>(this);
        // 휴식 타이머 알림을 보여주려면 Android 13+에서 알림 권한 필요
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
        WorkoutService.ensureChannels(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        current = new WeakReference<>(this);
    }

    private PictureInPictureParams pipParams() {
        PictureInPictureParams.Builder b = new PictureInPictureParams.Builder().setAspectRatio(new Rational(4, 5));
        List<RemoteAction> acts = new ArrayList<>();
        if (WorkoutService.resting) {
            acts.add(remote(android.R.drawable.ic_media_ff, "+15초", WorkoutService.ACTION_ADD15, 41));
            acts.add(remote(android.R.drawable.ic_media_next, "건너뛰기", WorkoutService.ACTION_SKIP, 42));
        } else {
            acts.add(remote(android.R.drawable.checkbox_on_background, "세트 완료", WorkoutService.ACTION_PIP_DONE, 43));
        }
        b.setActions(acts);
        if (Build.VERSION.SDK_INT >= 31) {
            b.setAutoEnterEnabled(pipEnabled);
            b.setSeamlessResizeEnabled(false);
        }
        return b.build();
    }

    private RemoteAction remote(int icon, String title, String action, int code) {
        PendingIntent pi = WorkoutService.servicePi(this, action, code);
        return new RemoteAction(Icon.createWithResource(this, icon), title, title, pi);
    }

    /** 운동 상태가 바뀔 때마다 PIP 버튼 갱신 */
    static void refreshPip() {
        MainActivity a = current.get();
        if (a == null) return;
        a.runOnUiThread(() -> {
            try { a.setPictureInPictureParams(a.pipParams()); } catch (Exception ignored) { }
        });
    }

    static void setPipEnabled(boolean on) {
        pipEnabled = on;
        refreshPip();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        // Android 12+는 autoEnter로 자동 진입, 그 아래는 직접 진입
        if (pipEnabled && Build.VERSION.SDK_INT < 31) {
            try { enterPictureInPictureMode(pipParams()); } catch (Exception ignored) { }
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        PipListener l = pipListener;
        if (l != null) l.onPipMode(isInPictureInPictureMode);
    }
}
