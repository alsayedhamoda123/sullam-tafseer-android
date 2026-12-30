package com.example.core.common

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Calm synthesized chime player for lesson question checks.
 * Uses pure AudioTrack sine envelopes so no copyrighted audio files are required,
 * and fails silently on headless/muted environments.
 */
object FeedbackSoundPlayer {

    private const val SAMPLE_RATE = 22050

    suspend fun playCorrect() = withContext(Dispatchers.Default) {
        runCatching {
            // Soft warm rising fifth chime (calm, serene, non-jarring)
            playChordSequence(
                listOf(
                    ToneSegment(523.25, 110, 0.20), // C5
                    ToneSegment(659.25, 180, 0.22), // E5
                )
            )
        }
    }

    suspend fun playIncorrect() = withContext(Dispatchers.Default) {
        runCatching {
            // Gentle muted descending cue
            playChordSequence(
                listOf(
                    ToneSegment(330.0, 120, 0.16), // E4
                    ToneSegment(261.63, 190, 0.16), // C4
                )
            )
        }
    }

    private data class ToneSegment(
        val freqHz: Double,
        val durationMs: Int,
        val amplitude: Double,
    )

    private fun playChordSequence(segments: List<ToneSegment>) {
        val totalSamples = segments.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
        val pcm = ShortArray(totalSamples)
        var offset = 0

        for (seg in segments) {
            val count = (SAMPLE_RATE * seg.durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count.coerceAtLeast(1)
                val attack = (i / 180.0).coerceAtMost(1.0)
                val decay = exp(-progress * 3.5)
                val env = attack * decay
                val wave = sin(2.0 * PI * seg.freqHz * t) + 0.15 * sin(4.0 * PI * seg.freqHz * t)
                val sample = (wave * env * seg.amplitude * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[offset + i] = sample.toShort()
            }
            offset += count
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        val sleepMs = segments.sumOf { it.durationMs }.toLong() + 80L
        Thread.sleep(sleepMs)
        track.stop()
        track.release()
    }
}
