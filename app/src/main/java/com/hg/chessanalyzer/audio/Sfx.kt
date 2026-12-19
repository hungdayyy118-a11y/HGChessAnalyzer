package com.hg.chessanalyzer.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Move sounds synthesised at runtime (no audio assets needed). */
class Sfx {
    var enabled = true
    private val move = make(520.0, 70, 0.25)
    private val capture = make(330.0, 110, 0.55)
    private val check = make(880.0, 160, 0.05)

    private fun make(freq: Double, ms: Int, noise: Double): AudioTrack? = try {
        val sr = 22050
        val n = sr * ms / 1000
        val rnd = Random(7)
        val data = ShortArray(n) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 38.0)
            val s = (sin(2 * PI * freq * t) * (1 - noise) + (rnd.nextDouble() * 2 - 1) * noise) * env
            (s * 0.7 * Short.MAX_VALUE).toInt().toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            )
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
            )
            .setBufferSizeInBytes(n * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
        track.write(data, 0, n)
        track
    } catch (e: Exception) {
        null
    }

    fun play(isCapture: Boolean, isCheck: Boolean) {
        if (!enabled) return
        val t = when { isCheck -> check; isCapture -> capture; else -> move } ?: return
        runCatching { t.stop(); t.reloadStaticData(); t.play() }
    }

    fun release() {
        listOf(move, capture, check).forEach { runCatching { it?.release() } }
    }
}
