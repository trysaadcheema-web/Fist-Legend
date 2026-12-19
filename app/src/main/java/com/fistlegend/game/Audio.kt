package com.fistlegend.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlin.math.PI
import kotlin.math.sin

/** Small procedural audio layer; assets are synthesized locally and never streamed. */
class Sfx(sfxVolume: Int = 80, musicVolume: Int = 45) {
    private val tone = try { ToneGenerator(AudioManager.STREAM_MUSIC, sfxVolume.coerceIn(0, 100)) } catch (_: Exception) { null }
    private val musicTrack: AudioTrack? = createMusic(musicVolume)

    init { try { musicTrack?.play() } catch (_: Exception) {} }

    fun pauseMusic() { try { musicTrack?.pause() } catch (_: Exception) {} }
    fun resumeMusic() { try { if (musicTrack?.playState != AudioTrack.PLAYSTATE_PLAYING) musicTrack?.play() } catch (_: Exception) {} }

    fun hit() = beep(ToneGenerator.TONE_PROP_BEEP, 55)
    fun punch() = beep(ToneGenerator.TONE_PROP_ACK, 48)
    fun block() = beep(ToneGenerator.TONE_PROP_NACK, 45)
    fun ko() = beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260)
    fun coin() = beep(ToneGenerator.TONE_PROP_BEEP2, 75)
    fun levelUp() { beep(ToneGenerator.TONE_PROP_ACK, 110) }
    fun select() = beep(ToneGenerator.TONE_PROP_BEEP2, 48)

    private fun beep(t: Int, ms: Int) { try { tone?.startTone(t, ms) } catch (_: Exception) {} }

    fun release() {
        try { musicTrack?.pause(); musicTrack?.flush(); musicTrack?.release() } catch (_: Exception) {}
        try { tone?.release() } catch (_: Exception) {}
    }

    private fun createMusic(volume: Int): AudioTrack? {
        if (volume <= 0) return null
        return try {
            val rate = 22_050
            val frames = rate * 4
            val samples = ShortArray(frames)
            for (i in samples.indices) {
                val t = i.toDouble() / rate
                val envelope = (0.5 - 0.5 * kotlin.math.cos(2.0 * PI * t / 4.0))
                val low = sin(2.0 * PI * 110.0 * t) * 0.11
                val fifth = sin(2.0 * PI * 164.81 * t) * 0.07
                val high = sin(2.0 * PI * 220.0 * t) * 0.035
                samples[i] = ((low + fifth + high) * envelope * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(frames * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
            track.setLoopPoints(0, frames, -1)
            track.setVolume((volume / 100f * .22f).coerceIn(0f, .22f))
            track
        } catch (_: Exception) { null }
    }
}
