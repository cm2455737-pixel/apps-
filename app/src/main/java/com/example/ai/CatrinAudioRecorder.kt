package com.example.ai

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class CatrinAudioRecorder {
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private val pcmStream = ByteArrayOutputStream()

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope): Result<Unit> {
        if (_isRecording.value) return Result.success(Unit)
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBuf <= 0) {
            return Result.failure(IllegalStateException("Microphone AudioRecord is not supported on this device."))
        }
        val bufferSize = maxOf(minBuf * 2, 4096)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )
        } catch (e: Exception) {
            return Result.failure(e)
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return Result.failure(IllegalStateException("Could not initialize microphone recorder."))
        }

        pcmStream.reset()
        audioRecord = recorder
        _isRecording.value = true
        recorder.startRecording()

        recordJob = scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(bufferSize)
            val maxPcmBytes = sampleRate * 2 * 90 // Cap at 90s (~2.88 MB) safely below 20 MB Gemini limit
            try {
                while (isActive && _isRecording.value && pcmStream.size() < maxPcmBytes) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        pcmStream.write(buffer, 0, read)
                        _amplitude.value = computeNormalizedAmplitude(buffer, read)
                    }
                }
            } finally {
                _amplitude.value = 0f
            }
        }
        return Result.success(Unit)
    }

    suspend fun stopAndBuildWav(): ByteArray = withContext(Dispatchers.IO) {
        _isRecording.value = false
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        recordJob?.join()
        recordJob = null
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
        _amplitude.value = 0f

        val pcmBytes = pcmStream.toByteArray()
        pcmStream.reset()
        wrapPcmAsWav(pcmBytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
    }

    fun release() {
        _isRecording.value = false
        recordJob?.cancel()
        recordJob = null
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
        _amplitude.value = 0f
    }

    private fun computeNormalizedAmplitude(bytes: ByteArray, length: Int): Float {
        var peak = 0
        var i = 0
        while (i + 1 < length) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt() shl 8
            val sample = (hi or lo).toShort().toInt()
            val magnitude = abs(sample)
            if (magnitude > peak) peak = magnitude
            i += 2
        }
        return (peak / 32767f).coerceIn(0f, 1f)
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return header + pcmData
    }
}
