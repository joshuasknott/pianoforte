package com.example.pianoforte.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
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

    // Represents an active sounding note
    private class ActiveNote(
        val frequency: Float,
        var elapsedSamples: Long = 0,
        @Volatile var isReleased: Boolean = false,
        var releaseSamples: Long = 0
    )

    private val activeNotes = ConcurrentHashMap<Float, ActiveNote>()

    init {
        start()
    }

    @Synchronized
    fun start() {
        if (isRunning) return
        isRunning = true

        val minBufferSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        // Make sure our buffer size is at least the min buffer size required
        val bufferSizeBytes = maxOf(minBufferSize, BUFFER_SIZE_SAMPLES * 2 * 2)

        try {
            audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSizeBytes,
                AudioTrack.MODE_STREAM
            )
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
        } catch (e: Exception) {
            // Ignore
        }
        audioTrack = null
        activeNotes.clear()
        Log.i(TAG, "AudioSynth stopped.")
    }

    fun playNote(frequency: Float) {
        // If note is already playing, reset its elapsed time to start fresh (re-trigger)
        val note = activeNotes[frequency]
        if (note != null) {
            note.elapsedSamples = 0
            note.isReleased = false
        } else {
            activeNotes[frequency] = ActiveNote(frequency)
        }
    }

    fun releaseNote(frequency: Float) {
        val note = activeNotes[frequency]
        if (note != null) {
            note.isReleased = true
            note.releaseSamples = note.elapsedSamples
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
                // If silent, write zeroes to prevent pops and maintain audio clock, or just sleep briefly
                sampleBuffer.fill(0)
                audioTrack?.write(sampleBuffer, 0, sampleBuffer.size)
                try {
                    Thread.sleep(10)
                } catch (e: InterruptedException) {
                    break
                }
                continue
            }

            for (i in 0 until BUFFER_SIZE_SAMPLES) {
                var totalSample = 0.0

                val iterator = activeNotes.values.iterator()
                while (iterator.hasNext()) {
                    val note = iterator.next()
                    val t = note.elapsedSamples.toDouble() / SAMPLE_RATE

                    // Generate a wave with fundamental + odd/even harmonics for a warmer piano-like timbre
                    val f = note.frequency.toDouble()
                    val wave = sin(twopi * f * t) +
                            0.5 * sin(twopi * f * 2.0 * t) +
                            0.25 * sin(twopi * f * 3.0 * t) +
                            0.125 * sin(twopi * f * 4.0 * t)

                    // Exponential decay envelope
                    val decayRate = if (note.isReleased) 8.0 else 2.5
                    val amplitude = exp(-decayRate * t)

                    totalSample += wave * amplitude

                    note.elapsedSamples++

                    // If note has decayed completely, clean it up
                    if (amplitude < 0.002 || t > 4.0) {
                        iterator.remove()
                    }
                }

                // Compress / Soft clamp to avoid clipping and keep inside Short.MAX_VALUE / MIN_VALUE range
                totalSample = totalSample.coerceIn(-1.0, 1.0)
                val volumeScalar = 0.4 // Prevent blasting user ears
                sampleBuffer[i] = (totalSample * Short.MAX_VALUE * volumeScalar).toInt().toShort()
            }

            audioTrack?.write(sampleBuffer, 0, sampleBuffer.size)
        }
    }
}
