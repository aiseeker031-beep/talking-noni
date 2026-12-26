package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class GameSfx {
    TAP_POP,
    GIGGLE,
    POKE_BOING,
    PET_CHIME,
    EAT_CRUNCH,
    BUBBLE_POP,
    WATER_SPLASH,
    COIN_DING,
    LEVEL_UP,
    JUMP_WHOOSH,
    SLEEP_YAWN,
    TOY_SQUEAK,
    DANCE_NOTE_1,
    DANCE_NOTE_2,
    DANCE_NOTE_3,
    DANCE_NOTE_4,
    SHOP_PURCHASE,
    ERROR_BUZZ
}

/**
 * Procedural Web-Audio-style PCM synthesizer and haptic engine for instant,
 * zero-dependency sound effects and dance music on Android.
 */
class SoundEffectsEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopDanceMusic()
        }

    @Volatile
    var vibrationEnabled: Boolean = true

    fun vibrate(durationMs: Long = 22L, amplitude: Int = 90) {
        if (!vibrationEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs,
                        amplitude.coerceIn(1, 255)
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    fun play(sfx: GameSfx) {
        if (!soundEnabled) return
        scope.launch {
            val pcm = synthesize(sfx)
            playPcm(pcm, sampleRate = 22050)
        }
    }

    fun startDanceMusic() {
        if (!musicEnabled) return
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val melody = floatArrayOf(
                523.25f, 659.25f, 783.99f, 659.25f,
                587.33f, 698.46f, 880.00f, 783.99f
            )
            var step = 0
            while (isActive && musicEnabled) {
                val freq = melody[step % melody.size]
                val bass = if (step % 2 == 0) 130.81f else 196.00f
                val beat = synthesizeBeatStep(freq, bass, durationSec = 0.22)
                playPcm(beat, sampleRate = 22050)
                step++
                delay(240L)
            }
        }
    }

    fun stopDanceMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        stopDanceMusic()
    }

    private fun synthesizeBeatStep(melodyHz: Float, bassHz: Float, durationSec: Double): ShortArray {
        val sr = 22050
        val count = (sr * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            val env = exp(-t * 9.0)
            val mel = sin(2.0 * PI * melodyHz * t) * 0.24 * env
            val sub = sin(2.0 * PI * bassHz * t) * 0.22 * exp(-t * 14.0)
            out[i] = ((mel + sub) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesize(sfx: GameSfx): ShortArray {
        val sr = 22050
        return when (sfx) {
            GameSfx.TAP_POP -> chirp(sr, 0.09, 380.0, 740.0, 0.45)
            GameSfx.POKE_BOING -> boing(sr, 0.26, 220.0, 560.0)
            GameSfx.PET_CHIME -> arpeggio(sr, listOf(523.25, 659.25, 783.99, 1046.5), 0.075, 0.35)
            GameSfx.GIGGLE -> arpeggio(sr, listOf(680.0, 920.0, 760.0, 1060.0, 860.0), 0.06, 0.38)
            GameSfx.EAT_CRUNCH -> crunch(sr, 0.24)
            GameSfx.BUBBLE_POP -> chirp(sr, 0.08, 480.0, 1280.0, 0.45)
            GameSfx.WATER_SPLASH -> splash(sr, 0.28)
            GameSfx.COIN_DING -> arpeggio(sr, listOf(987.77, 1318.51), 0.085, 0.42)
            GameSfx.LEVEL_UP -> arpeggio(sr, listOf(523.25, 659.25, 783.99, 1046.5, 1318.51), 0.09, 0.44)
            GameSfx.JUMP_WHOOSH -> chirp(sr, 0.22, 240.0, 880.0, 0.42)
            GameSfx.SLEEP_YAWN -> chirp(sr, 0.42, 460.0, 210.0, 0.32)
            GameSfx.TOY_SQUEAK -> arpeggio(sr, listOf(900.0, 1320.0, 960.0), 0.055, 0.40)
            GameSfx.DANCE_NOTE_1 -> chirp(sr, 0.14, 523.25, 554.37, 0.42)
            GameSfx.DANCE_NOTE_2 -> chirp(sr, 0.14, 659.25, 698.46, 0.42)
            GameSfx.DANCE_NOTE_3 -> chirp(sr, 0.14, 783.99, 830.61, 0.42)
            GameSfx.DANCE_NOTE_4 -> chirp(sr, 0.16, 1046.5, 1108.73, 0.44)
            GameSfx.SHOP_PURCHASE -> arpeggio(sr, listOf(587.33, 880.0, 1174.66), 0.08, 0.42)
            GameSfx.ERROR_BUZZ -> chirp(sr, 0.18, 220.0, 150.0, 0.35)
        }
    }

    private fun chirp(sr: Int, duration: Double, fStart: Double, fEnd: Double, vol: Double): ShortArray {
        val n = (sr * duration).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val frac = i.toDouble() / n
            val freq = fStart + (fEnd - fStart) * frac
            phase += 2.0 * PI * freq / sr
            val env = sin(PI * frac) * exp(-frac * 1.4)
            out[i] = (sin(phase) * vol * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun boing(sr: Int, duration: Double, fBase: Double, fPeak: Double): ShortArray {
        val n = (sr * duration).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val frac = i.toDouble() / n
            val wobble = sin(2.0 * PI * 18.0 * t) * 75.0 * (1.0 - frac)
            val freq = fBase + (fPeak - fBase) * sin(PI * frac) + wobble
            phase += 2.0 * PI * freq / sr
            val env = exp(-t * 5.0)
            out[i] = (sin(phase) * 0.46 * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun arpeggio(sr: Int, freqs: List<Double>, noteSec: Double, vol: Double): ShortArray {
        val noteLen = (sr * noteSec).toInt()
        val out = ShortArray(noteLen * freqs.size)
        freqs.forEachIndexed { idx, freq ->
            val offset = idx * noteLen
            for (i in 0 until noteLen) {
                val frac = i.toDouble() / noteLen
                val env = sin(PI * frac)
                val sample = sin(2.0 * PI * freq * i / sr) * vol * env
                out[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun crunch(sr: Int, duration: Double): ShortArray {
        val n = (sr * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val frac = i.toDouble() / n
            val burst = if (frac < 0.42 || frac > 0.56) 1.0 else 0.15
            val env = sin(PI * frac) * burst
            val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.34
            val thump = sin(2.0 * PI * 180.0 * i / sr) * 0.2
            out[i] = ((noise + thump) * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun splash(sr: Int, duration: Double): ShortArray {
        val n = (sr * duration).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val frac = i.toDouble() / n
            val env = sin(PI * frac) * exp(-frac * 1.5)
            val white = Random.nextDouble() * 2.0 - 1.0
            lp = lp * 0.72 + white * 0.28
            out[i] = (lp * 0.45 * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray, sampleRate: Int) {
        if (samples.isEmpty()) return
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2.coerceAtLeast(minBuf))
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = ((samples.size.toDouble() / sampleRate) * 1000.0).toLong() + 60L
            Thread.sleep(durationMs.coerceIn(80L, 1200L))
            track.stop()
            track.release()
        }
    }
}
