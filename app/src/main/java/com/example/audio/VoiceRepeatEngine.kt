package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

enum class VoicePhase {
    IDLE,
    RECORDING,
    PLAYING
}

data class VoiceUiState(
    val phase: VoicePhase = VoicePhase.IDLE,
    val amplitude: Float = 0f,
    val elapsedSeconds: Int = 0,
    val maxSeconds: Int = 10,
    val hasRecording: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Local-only voice recording and pitch-shifted repeat engine.
 * Captures PCM 16-bit audio on device, never uploads anywhere, plays back with a playful
 * higher-pitched buddy voice, and emits live RMS amplitude for character mouth lip-sync.
 */
class VoiceRepeatEngine(private val context: Context) {

    companion object {
        private const val RECORD_SAMPLE_RATE = 16000
        private const val MAX_RECORD_SECONDS = 10
        private const val CACHE_FILENAME = "milo_last_voice.pcm"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    private val cacheFile: File
        get() = File(context.cacheDir, CACHE_FILENAME)

    private val _state = MutableStateFlow(
        VoiceUiState(hasRecording = cacheFile.exists() && cacheFile.length() > 1600L)
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    @Volatile
    private var shouldStopRecording = false

    @Volatile
    var voicePitchMultiplier: Float = 1.48f

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    @SuppressLint("MissingPermission")
    fun startRecording(onFinishedRecording: (recordedSamples: Boolean) -> Unit) {
        if (_state.value.phase == VoicePhase.RECORDING) return
        stopPlayback()
        shouldStopRecording = false

        activeJob = scope.launch {
            var recorder: AudioRecord? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    RECORD_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) {
                    _state.update {
                        it.copy(
                            phase = VoicePhase.IDLE,
                            errorMessage = "Microphone is unavailable on this device."
                        )
                    }
                    onFinishedRecording(false)
                    return@launch
                }

                val bufferSize = (minBuf * 2).coerceAtLeast(4096)
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    RECORD_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    _state.update {
                        it.copy(
                            phase = VoicePhase.IDLE,
                            errorMessage = "Could not initialize microphone."
                        )
                    }
                    onFinishedRecording(false)
                    return@launch
                }

                val pcmBuffer = ByteArrayOutputStream()
                val shortChunk = ShortArray(1024)
                val byteChunk = ByteArray(shortChunk.size * 2)
                val startTime = System.currentTimeMillis()
                val maxDurationMs = MAX_RECORD_SECONDS * 1000L

                recorder.startRecording()
                _state.update {
                    it.copy(
                        phase = VoicePhase.RECORDING,
                        amplitude = 0f,
                        elapsedSeconds = 0,
                        errorMessage = null
                    )
                }

                while (isActive && !shouldStopRecording) {
                    val read = recorder.read(shortChunk, 0, shortChunk.size)
                    if (read > 0) {
                        val amp = computeNormalizedRms(shortChunk, read)
                        val elapsedMs = System.currentTimeMillis() - startTime
                        val elapsedSec = (elapsedMs / 1000L).toInt().coerceAtMost(MAX_RECORD_SECONDS)
                        _state.update {
                            it.copy(
                                amplitude = amp,
                                elapsedSeconds = elapsedSec
                            )
                        }

                        val bb = ByteBuffer.wrap(byteChunk).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until read) {
                            bb.putShort(shortChunk[i])
                        }
                        pcmBuffer.write(byteChunk, 0, read * 2)

                        if (elapsedMs >= maxDurationMs) {
                            break
                        }
                    } else if (read < 0) {
                        break
                    }
                }

                runCatching { recorder.stop() }
                val recordedBytes = pcmBuffer.toByteArray()
                val valid = recordedBytes.size >= 3200 // >= 0.1s of audio
                if (valid) {
                    cacheFile.writeBytes(recordedBytes)
                }

                _state.update {
                    it.copy(
                        phase = VoicePhase.IDLE,
                        amplitude = 0f,
                        hasRecording = valid || (cacheFile.exists() && cacheFile.length() >= 3200)
                    )
                }
                onFinishedRecording(valid)
                if (valid) {
                    playSavedRecordingInternal()
                }
            } catch (e: SecurityException) {
                _state.update {
                    it.copy(
                        phase = VoicePhase.IDLE,
                        amplitude = 0f,
                        errorMessage = "Microphone permission is required to talk with Milo."
                    )
                }
                onFinishedRecording(false)
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        phase = VoicePhase.IDLE,
                        amplitude = 0f,
                        errorMessage = "Could not record audio on this device."
                    )
                }
                onFinishedRecording(false)
            } finally {
                runCatching { recorder?.release() }
            }
        }
    }

    fun stopRecording() {
        shouldStopRecording = true
    }

    fun replayLastRecording() {
        if (_state.value.phase == VoicePhase.RECORDING) return
        if (!cacheFile.exists() || cacheFile.length() < 3200L) {
            _state.update { it.copy(hasRecording = false) }
            return
        }
        stopPlayback()
        activeJob = scope.launch {
            playSavedRecordingInternal()
        }
    }

    fun deleteRecording() {
        stopPlayback()
        runCatching { if (cacheFile.exists()) cacheFile.delete() }
        _state.update {
            it.copy(
                phase = VoicePhase.IDLE,
                amplitude = 0f,
                hasRecording = false,
                errorMessage = null
            )
        }
    }

    fun stopPlayback() {
        shouldStopRecording = true
        activeJob?.cancel()
        activeJob = null
        _state.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
    }

    fun release() {
        stopPlayback()
    }

    private fun playSavedRecordingInternal() {
        val rawBytes = runCatching { cacheFile.readBytes() }.getOrNull() ?: return
        if (rawBytes.size < 3200) return

        // Convert to short samples and apply gentle gain normalization so Milo sounds crisp & lively
        val sampleCount = rawBytes.size / 2
        val rawSamples = ShortArray(sampleCount)
        ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(rawSamples)

        var peak = 1
        for (s in rawSamples) {
            val a = kotlin.math.abs(s.toInt())
            if (a > peak) peak = a
        }
        val gain = (26000f / peak).coerceIn(1.0f, 3.2f)
        for (i in rawSamples.indices) {
            rawSamples[i] = (rawSamples[i] * gain).toInt().coerceIn(-32767, 32767).toShort()
        }

        // Playing 16kHz PCM at pitch-shifted sample rate gives a crisp, cheerful high-pitched voice
        // across every Android device without codec overhead.
        val pitch = voicePitchMultiplier.coerceIn(1.22f, 1.78f)
        val playbackRate = (RECORD_SAMPLE_RATE * pitch).toInt().coerceIn(19200, 32000)

        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                playbackRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(playbackRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
                .build()

            track.play()
            _state.update { it.copy(phase = VoicePhase.PLAYING, amplitude = 0.25f) }

            val chunkSize = 800
            var cursor = 0
            while (cursor < rawSamples.size && activeJob?.isActive != false) {
                val len = (rawSamples.size - cursor).coerceAtMost(chunkSize)
                val amp = computeNormalizedRms(rawSamples, len, offset = cursor)
                _state.update { it.copy(amplitude = amp) }
                track.write(rawSamples, cursor, len)
                cursor += len
            }

            runCatching { track.stop() }
        } catch (_: Exception) {
            // Gracefully end playback on audio output error
        } finally {
            runCatching { track?.release() }
            _state.update { it.copy(phase = VoicePhase.IDLE, amplitude = 0f) }
        }
    }

    private fun computeNormalizedRms(samples: ShortArray, length: Int, offset: Int = 0): Float {
        if (length <= 0) return 0f
        var sumSq = 0.0
        for (i in offset until offset + length) {
            val v = samples[i].toDouble() / 32768.0
            sumSq += v * v
        }
        val rms = sqrt(sumSq / length)
        return (rms * 5.2).toFloat().coerceIn(0f, 1f)
    }
}
