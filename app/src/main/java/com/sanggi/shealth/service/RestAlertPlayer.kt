package com.sanggi.shealth.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.sanggi.shealth.model.RestAlertMode
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * 휴식 종료 알림음.
 * - '내비게이션 안내' 오디오 용도로 재생 → 블루투스/유선 이어폰으로 나오고
 *   유튜브·음악은 잠깐 작아졌다가(덕킹) 다시 커진다.
 * - 효과음 파일 없이 직접 사인파를 만들어 재생 (기기마다 알림음이 달라 안 들리는 문제 방지).
 */
class RestAlertPlayer(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var focusRequest: AudioFocusRequest? = null

    private val attrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setLanguage(Locale.KOREAN)
                tts?.setAudioAttributes(attrs)
                ttsReady = true
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                handler.postDelayed({ abandonFocus() }, 300L)
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handler.post { abandonFocus() }
            }
        })
    }

    private fun requestFocus() {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { }
            .build()
        focusRequest = req
        runCatching { audioManager.requestAudioFocus(req) }
    }

    private fun abandonFocus() {
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    /** 3·2·1 카운트다운용 짧은 틱 */
    fun tick(volume: Float) {
        playTones(listOf(Tone(660.0, 90, 0)), volume, keepFocusMs = 0)
    }

    /** 휴식 종료: 삐-삐-삐익 + (선택) 음성 안내 + 진동 */
    fun playFinish(mode: RestAlertMode, volume: Float, speech: String) {
        vibrate()
        if (mode == RestAlertMode.VIBRATE) return
        requestFocus()
        val tones = listOf(Tone(880.0, 160, 90), Tone(880.0, 160, 90), Tone(1320.0, 380, 0))
        val toneMs = tones.sumOf { it.ms + it.gapMs }.toLong()
        playTones(tones, volume, keepFocusMs = -1)
        if (mode == RestAlertMode.SOUND_VOICE && ttsReady) {
            handler.postDelayed({
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.1f, 1f))
                }
                val r = tts?.speak(speech, TextToSpeech.QUEUE_FLUSH, params, "rest_done")
                if (r != TextToSpeech.SUCCESS) abandonFocus()
            }, toneMs + 120L)
        } else {
            handler.postDelayed({ abandonFocus() }, toneMs + 300L)
        }
    }

    private data class Tone(val freq: Double, val ms: Int, val gapMs: Int)

    private fun playTones(tones: List<Tone>, volume: Float, keepFocusMs: Int) {
        val rate = 44100
        val totalSamples = tones.sumOf { (it.ms + it.gapMs) * rate / 1000 }
        val pcm = ShortArray(totalSamples)
        var pos = 0
        for (t in tones) {
            val n = t.ms * rate / 1000
            val fade = min(n / 6, rate / 200)
            for (i in 0 until n) {
                var amp = 0.85
                if (i < fade) amp *= i.toDouble() / fade
                if (i > n - fade) amp *= (n - i).toDouble() / fade
                pcm[pos + i] = (sin(2.0 * PI * t.freq * i / rate) * amp * Short.MAX_VALUE).toInt().toShort()
            }
            pos += n + t.gapMs * rate / 1000
        }
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setVolume(volume.coerceIn(0.05f, 1f))
            track.play()
            val durMs = totalSamples * 1000L / rate
            handler.postDelayed({ runCatching { track.stop(); track.release() } }, durMs + 200L)
        } catch (_: Exception) {
        }
    }

    private fun vibrate() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250, 120, 450), -1))
        } catch (_: Exception) {
        }
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        abandonFocus()
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }
}
