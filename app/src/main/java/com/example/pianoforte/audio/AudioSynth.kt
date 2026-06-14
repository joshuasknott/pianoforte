package com.example.pianoforte.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.exp
import kotlin.math.sin

/**
 * A lightweight polyphonic additive synthesizer that renders a piano-like waveform to an
 * [AudioTrack] in real time on a dedicated synthesis thread.
 *
 * Each note is shaped by an exponential percussive decay envelope. A short linear attack ramp
 * (3 ms) is applied on note-on to eliminate the audible click that occurs when a waveform begins
 * mid-cycle, and a faster exponential release is applied on note-off for a natural tail-off.
 */
class AudioSynth {

    companion object {
        private const val TAG = "AudioSynth"
        private const val SAMPLE_RATE = 44100
        private const val BUFFER_SIZE_SAMPLES = 512
        private const val ATTACK_SAMPLES = (SAMPLE_RATE * 0.003).toInt() // ~3 ms linear attack
        private const val RELEASE_DECAY = 8.0          // faster decay during release tail
        private const val SUSTAIN_DECAY = 2.5          // natural percussive decay
        private const val SILENCE_THRESHOLD = 0.002    // amplitude below which a note is reaped
        private const val MAX_NOTE_SECONDS = 4.0       // hard cap so notes always terminate
        private const val VOLUME_SCALAR = 0.4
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

        // 1 channel x 2 bytes per 16-bit sample
        val bufferSizeBytes = maxOf(minBufferSize, BUFFER_SIZE_SAMPLES * 2)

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
            // Re-trigger: reset the envelope from the attack phase.
            note.elapsedSamples.set(0)
            note.isReleased = false
            note.releaseSamples = 0
        } else {
            activeNotes[frequency] = ActiveNote(frequency)
        }
    }

    fun releaseNote(frequency: Float) {
        val note = activeNotes[frequency] ?: return
        if (note.isReleased) return
        // Capture the release point BEFORE flipping the flag so the synthesis loop never observes
        // isReleased == true with a stale releaseSamples value (prevents an audible level jump).
        note.releaseSamples = note.elapsedSamples.get()
        note.isReleased = true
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
                    val elapsed = note.elapsedSamples.getAndIncrement()
                    val t = elapsed.toDouble() / SAMPLE_RATE

                    val f = note.frequency.toDouble()
                    // Additive synthesis: fundamental plus three harmonics for a richer tone.
                    val wave = sin(twopi * f * t) +
                        0.5 * sin(twopi * f * 2.0 * t) +
                        0.25 * sin(twopi * f * 3.0 * t) +
                        0.125 * sin(twopi * f * 4.0 * t)

                    // Natural percussive decay while the key is held.
                    val sustainAmp = exp(-SUSTAIN_DECAY * t)

                    val amplitude = if (note.isReleased && note.releaseSamples > 0) {
                        val tRelease = note.releaseSamples.toDouble() / SAMPLE_RATE
                        if (t <= tRelease) {
                            sustainAmp
                        } else {
                            // Continue from the held level, then decay faster through the release.
                            exp(-SUSTAIN_DECAY * tRelease) * exp(-RELEASE_DECAY * (t - tRelease))
                        }
                    } else {
                        sustainAmp
                    }

                    // Short linear attack ramp to avoid the click of a hard note-on.
                    val attackGain = (elapsed.toDouble() / ATTACK_SAMPLES).coerceIn(0.0, 1.0)
                    val gained = amplitude * attackGain

                    totalSample += wave * gained

                    if (gained < SILENCE_THRESHOLD || t > MAX_NOTE_SECONDS) {
                        iterator.remove()
                    }
                }

                totalSample = totalSample.coerceIn(-1.0, 1.0)
                sampleBuffer[i] = (totalSample * Short.MAX_VALUE * VOLUME_SCALAR).toInt().toShort()
            }

            audioTrack?.write(sampleBuffer, 0, sampleBuffer.size)
        }
    }
}
