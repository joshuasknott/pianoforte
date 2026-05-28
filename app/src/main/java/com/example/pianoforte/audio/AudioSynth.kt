package com.example.pianoforte.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.exp
import kotlin.math.sin

class AudioSynth {

    companion object {
        private const val TAG = "AudioSynth"
        private const val SAMPLE_RATE = 44100
        private const val BUFFER_SIZE_SAMPLES = 512
    }

    private var audioTrack: AudioTrack? = null
    private var synthThread: Thread? = null
    @Volatile
    private var isRunning = false

    private class ActiveNote(
        val frequency: Float,
        val elapsedSamples: AtomicLong = AtomicLong(0),
        @Volatile var isReleased: Boolean = false,
        @Volatile var releaseSamples: Long = 0
    )

    private val activeNotes = ConcurrentHashMap<Float, ActiveNote>()

    @Synchronized
    fun start() {
        if (isRunning) return
        isRunning = true

        val minBufferSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val bufferSizeBytes = maxOf(minBufferSize, BUFFER_SIZE_SAMPLES * 2 * 2)

        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            audioTrack = AudioTrack(attributes, format, bufferSizeBytes, AudioTrack.MODE_STREAM, 0)
            audioTrack?.play()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AudioTrack", e)
            isRunning = false
            return
        }

        synthThread = Thread {
            synthesisLoop()
        }.apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
        Log.i(TAG, "AudioSynth started successfully.")
    }

    @Synchronized
    fun stop() {
        isRunning = false
        synthThread?.interrupt()
        synthThread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        activeNotes.clear()
        Log.i(TAG, "AudioSynth stopped.")
    }

    fun playNote(frequency: Float) {
        val note = activeNotes[frequency]
        if (note != null) {
            note.elapsedSamples.set(0)
            note.isReleased = false
        } else {
            activeNotes[frequency] = ActiveNote(frequency)
        }
    }

    fun releaseNote(frequency: Float) {
        val note = activeNotes[frequency]
        if (note != null && !note.isReleased) {
            note.isReleased = true
            note.releaseSamples = note.elapsedSamples.get()
        }
    }

    fun releaseAll() {
        activeNotes.clear()
    }

    private fun synthesisLoop() {
        val sampleBuffer = ShortArray(BUFFER_SIZE_SAMPLES)
        val twopi = 2.0 * Math.PI

        while (isRunning) {
            if (activeNotes.isEmpty()) {
                sampleBuffer.fill(0)
                audioTrack?.write(sampleBuffer, 0, sampleBuffer.size)
                try {
                    Thread.sleep(10)
                } catch (_: InterruptedException) {
                    break
                }
                continue
            }

            for (i in 0 until BUFFER_SIZE_SAMPLES) {
                var totalSample = 0.0

                val iterator = activeNotes.entries.iterator()
                while (iterator.hasNext()) {
                    val (_, note) = iterator.next()
                    val t = note.elapsedSamples.getAndIncrement().toDouble() / SAMPLE_RATE

                    val f = note.frequency.toDouble()
                    val wave = sin(twopi * f * t) +
                            0.5 * sin(twopi * f * 2.0 * t) +
                            0.25 * sin(twopi * f * 3.0 * t) +
                            0.125 * sin(twopi * f * 4.0 * t)

                    val amplitude = if (note.isReleased) {
                        val tRelease = note.releaseSamples.toDouble() / SAMPLE_RATE
                        if (t < tRelease) {
                            exp(-2.5 * t)
                        } else {
                            exp(-2.5 * tRelease) * exp(-8.0 * (t - tRelease))
                        }
                    } else {
                        exp(-2.5 * t)
                    }

                    totalSample += wave * amplitude

                    if (amplitude < 0.002 || t > 4.0) {
                        iterator.remove()
                    }
                }

                totalSample = totalSample.coerceIn(-1.0, 1.0)
                val volumeScalar = 0.4
                sampleBuffer[i] = (totalSample * Short.MAX_VALUE * volumeScalar).toInt().toShort()
            }

            audioTrack?.write(sampleBuffer, 0, sampleBuffer.size)
        }
    }
}
