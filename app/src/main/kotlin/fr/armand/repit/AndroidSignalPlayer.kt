// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val SAMPLE_RATE = 48_000
private const val MILLIS_PER_SECOND = 1_000
private const val AMPLITUDE = 0.8
private const val FADE_SAMPLES = SAMPLE_RATE / 200
private const val VIBRATION_MILLIS = 400L

// Leaves the output buffer the time to empty before the music comes back.
private const val FOCUS_RELEASE_MARGIN_MILLIS = 100L

class AndroidSignalPlayer(
    context: Context,
) : SignalPlayer {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val audioAttributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    private val focusRequest =
        AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(audioAttributes)
            .build()
    private val releaseFocus = Runnable { audioManager.abandonAudioFocusRequest(focusRequest) }
    private val tracks = Signal.entries.associateWith { createTrack(it.toSamples()) }

    override fun play(signal: Signal) {
        handler.removeCallbacks(releaseFocus)
        audioManager.requestAudioFocus(focusRequest)
        tracks.getValue(signal).run {
            stop()
            reloadStaticData()
            play()
        }
        handler.postDelayed(releaseFocus, signal.durationMillis + FOCUS_RELEASE_MARGIN_MILLIS)
        if (signal != Signal.COUNTDOWN) vibrate()
    }

    fun release() {
        handler.removeCallbacks(releaseFocus)
        releaseFocus.run()
        tracks.values.forEach(AudioTrack::release)
    }

    private fun vibrate() {
        val effect = VibrationEffect.createOneShot(VIBRATION_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Battery saver mutes the vibrations of most other usages.
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            vibrator.vibrate(effect)
        }
    }

    private fun createTrack(samples: ByteArray): AudioTrack =
        AudioTrack
            .Builder()
            .setAudioAttributes(audioAttributes)
            .setAudioFormat(
                AudioFormat
                    .Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            ).setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size)
            .build()
            .apply { write(samples, 0, samples.size) }
}

private fun Signal.toSamples(): ByteArray {
    val samples = tones.flatMap { it.toSamples() }
    return ByteBuffer
        .allocate(samples.size * Short.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
        .apply { samples.forEach(::putShort) }
        .array()
}

private fun Tone.toSamples(): List<Short> {
    val sampleCount = SAMPLE_RATE * durationMillis / MILLIS_PER_SECOND
    return List(sampleCount) { i ->
        // The fade avoids an audible click at both ends of the tone.
        val fade = min(1.0, min(i, sampleCount - i).toDouble() / FADE_SAMPLES)
        val wave = sin(2 * PI * frequencyHertz * i / SAMPLE_RATE)
        (wave * fade * AMPLITUDE * Short.MAX_VALUE).toInt().toShort()
    }
}
