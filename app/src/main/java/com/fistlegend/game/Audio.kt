package com.fistlegend.game

import android.media.AudioAttributes
import android.media.SoundPool
import android.media.ToneGenerator
import android.media.AudioManager
import kotlin.concurrent.thread

class Sfx {
    private val tone = try { ToneGenerator(AudioManager.STREAM_MUSIC, 70) } catch (_: Exception) { null }

    fun hit() { beep(ToneGenerator.TONE_PROP_BEEP, 60) }
    fun punch() { beep(ToneGenerator.TONE_PROP_ACK, 50) }
    fun ko() { beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 300) }
    fun select() { beep(ToneGenerator.TONE_PROP_BEEP2, 60) }

    private fun beep(t: Int, ms: Int) {
        thread(start = true) { try { tone?.startTone(t, ms) } catch (_: Exception) {} }
    }
    fun release() { try { tone?.release() } catch (_: Exception) {} }
}
