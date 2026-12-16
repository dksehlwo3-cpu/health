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
import android.speech.tts.Voice;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 휴식 종료 알림음 + 음성.
 * route "media": 내비게이션 안내 오디오 → 이어폰으로 나오고 유튜브·음악은 잠깐 작아졌다 돌아옴 (미디어 음량)
 * route "alarm": 알람 오디오 → 알람 음량으로, 이어폰과 스피커 모두 (가장 확실)
 */
public class RestAlertPlayer {
    public static class Opt {
        public String mode = "voice", route = "media", voice = "";
        public float volume = 0.9f, rate = 0.85f, pitch = 1.05f;
    }

    private final Context ctx;
    private final AudioManager am;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final List<Runnable> onReady = new ArrayList<>();
    private AudioFocusRequest focus;

    public RestAlertPlayer(Context context) {
        ctx = context.getApplicationContext();
        am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        tts = new TextToSpeech(ctx, status -> {
            if (status == TextToSpeech.SUCCESS && tts != null) {
                tts.setLanguage(Locale.KOREAN);
                ttsReady = true;
            }
            for (Runnable r : onReady) handler.post(r);
            onReady.clear();
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { handler.postDelayed(RestAlertPlayer.this::abandonFocus, 300); }
            @Override public void onError(String id) { handler.post(RestAlertPlayer.this::abandonFocus); }
        });
    }

    /** TTS 엔진 준비 후 실행 (준비 실패해도 실행) */
    public void whenReady(Runnable r) {
        if (ttsReady || tts == null) handler.post(r); else onReady.add(r);
    }

    static AudioAttributes attrs(String route) {
        boolean alarm = "alarm".equals(route);
        return new AudioAttributes.Builder()
                .setUsage(alarm ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
    }

    /** 한국어 목소리 목록 */
    public List<Voice> koreanVoices() {
        List<Voice> out = new ArrayList<>();
        if (!ttsReady || tts == null) return out;
        try {
            for (Voice v : tts.getVoices()) {
                Locale l = v.getLocale();
                if (l != null && "ko".equals(l.getLanguage())) out.add(v);
            }
        } catch (Exception ignored) { }
        return out;
    }

    public String engine() {
        try { return tts != null ? tts.getDefaultEngine() : ""; } catch (Exception e) { return ""; }
    }

    private void requestFocus(AudioAttributes a) {
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(a).setOnAudioFocusChangeListener(f -> { }).build();
        try { am.requestAudioFocus(focus); } catch (Exception ignored) { }
    }

    private void abandonFocus() {
        if (focus != null) { try { am.abandonAudioFocusRequest(focus); } catch (Exception ignored) { } }
        focus = null;
    }

    public void tick(Opt o) {
        playTones(new double[][]{{660, 90, 0}}, o.volume * 0.7f, attrs(o.route));
    }

    public void playFinish(Opt o, String speech) {
        vibrate();
        if ("vibrate".equals(o.mode)) return;
        AudioAttributes a = attrs(o.route);
        requestFocus(a);
        double[][] tones = {{880, 160, 90}, {880, 160, 90}, {1320, 380, 0}};
        long toneMs = 0;
        for (double[] t : tones) toneMs += (long) (t[1] + t[2]);
        playTones(tones, o.volume, a);
        if ("voice".equals(o.mode) && ttsReady && tts != null) {
            final float v = Math.max(0.1f, Math.min(1f, o.volume));
            handler.postDelayed(() -> {
                try {
                    tts.setAudioAttributes(a);
                    tts.setSpeechRate(Math.max(0.5f, Math.min(1.5f, o.rate)));
                    tts.setPitch(Math.max(0.7f, Math.min(1.5f, o.pitch)));
                    if (o.voice != null && !o.voice.isEmpty()) {
                        for (Voice vc : tts.getVoices()) if (o.voice.equals(vc.getName())) { tts.setVoice(vc); break; }
                    }
                } catch (Exception ignored) { }
                Bundle p = new Bundle();
                p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, v);
                int r = tts.speak(speech, TextToSpeech.QUEUE_FLUSH, p, "rest_done");
                if (r != TextToSpeech.SUCCESS) abandonFocus();
            }, toneMs + 120);
        } else {
            handler.postDelayed(this::abandonFocus, toneMs + 300);
        }
    }

    private void playTones(double[][] tones, float volume, AudioAttributes a) {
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
                    .setAudioAttributes(a)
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
