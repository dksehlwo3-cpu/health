package com.sanggi.health;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

/**
 * 휴식 종료 알림음.
 * '내비게이션 안내' 오디오로 재생 → 블루투스/유선 이어폰으로 나오고, 유튜브·음악은 잠깐 작아졌다 돌아옴.
 */
public class RestAlertPlayer {
    private final Context ctx;
    private final AudioManager am;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private AudioFocusRequest focus;
    private final AudioAttributes attrs = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();

    public RestAlertPlayer(Context context) {
        ctx = context.getApplicationContext();
        am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        tts = new TextToSpeech(ctx, status -> {
            if (status == TextToSpeech.SUCCESS && tts != null) {
                tts.setLanguage(Locale.KOREAN);
                tts.setAudioAttributes(attrs);
                ttsReady = true;
            }
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { handler.postDelayed(RestAlertPlayer.this::abandonFocus, 300); }
            @Override public void onError(String id) { handler.post(RestAlertPlayer.this::abandonFocus); }
        });
    }

    private void requestFocus() {
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs).setOnAudioFocusChangeListener(f -> { }).build();
        try { am.requestAudioFocus(focus); } catch (Exception ignored) { }
    }

    private void abandonFocus() {
        if (focus != null) { try { am.abandonAudioFocusRequest(focus); } catch (Exception ignored) { } }
        focus = null;
    }

    public void tick(float volume) {
        playTones(new double[][]{{660, 90, 0}}, volume);
    }

    /** mode: voice | sound | vibrate */
    public void playFinish(String mode, float volume, String speech) {
        vibrate();
        if ("vibrate".equals(mode)) return;
        requestFocus();
        double[][] tones = {{880, 160, 90}, {880, 160, 90}, {1320, 380, 0}};
        long toneMs = 0;
        for (double[] t : tones) toneMs += (long) (t[1] + t[2]);
        playTones(tones, volume);
        if ("voice".equals(mode) && ttsReady) {
            final float v = Math.max(0.1f, Math.min(1f, volume));
            handler.postDelayed(() -> {
                Bundle p = new Bundle();
                p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, v);
                int r = tts.speak(speech, TextToSpeech.QUEUE_FLUSH, p, "rest_done");
                if (r != TextToSpeech.SUCCESS) abandonFocus();
            }, toneMs + 120);
        } else {
            handler.postDelayed(this::abandonFocus, toneMs + 300);
        }
    }

    private void playTones(double[][] tones, float volume) {
        final int rate = 44100;
        int total = 0;
        for (double[] t : tones) total += (int) ((t[1] + t[2]) * rate / 1000);
        short[] pcm = new short[total];
        int pos = 0;
        for (double[] t : tones) {
            int n = (int) (t[1] * rate / 1000);
            int fade = Math.min(n / 6, rate / 200);
            for (int i = 0; i < n; i++) {
                double amp = 0.85;
                if (i < fade) amp *= (double) i / fade;
                if (i > n - fade) amp *= (double) (n - i) / fade;
                pcm[pos + i] = (short) (Math.sin(2 * Math.PI * t[0] * i / rate) * amp * Short.MAX_VALUE);
            }
            pos += n + (int) (t[2] * rate / 1000);
        }
        try {
            final AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.length * 2)
                    .build();
            track.write(pcm, 0, pcm.length);
            track.setVolume(Math.max(0.05f, Math.min(1f, volume)));
            track.play();
            long dur = total * 1000L / rate;
            handler.postDelayed(() -> { try { track.stop(); track.release(); } catch (Exception ignored) { } }, dur + 200);
        } catch (Exception ignored) { }
    }

    private void vibrate() {
        try {
            Vibrator v;
            if (Build.VERSION.SDK_INT >= 31) v = ((VibratorManager) ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)).getDefaultVibrator();
            else v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            v.vibrate(VibrationEffect.createWaveform(new long[]{0, 250, 120, 250, 120, 450}, -1));
        } catch (Exception ignored) { }
    }

    public void release() {
        handler.removeCallbacksAndMessages(null);
        abandonFocus();
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Exception ignored) { }
        tts = null;
    }
}
