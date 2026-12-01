package com.cuteghost.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Background music for the small games, composed and played from code (no sound files):
 * a warm marimba / music-box melody over a soft pad and a gentle bass, in three moods.
 * It is quiet, fades in and out, follows the grown-ups' sound setting, and stops whenever the screen is left.
 */
object Music {
    const val NONE = -1
    const val SUNNY = 0
    const val CALM = 1
    const val PLAYFUL = 2

    private const val RATE = 22050
    private const val STEPS = 64 // 8 bars of 8 eighth-notes

    private val handler = Handler(Looper.getMainLooper())
    private val cache = HashMap<Int, ShortArray>()
    private var winPcm: ShortArray? = null
    private var track: AudioTrack? = null
    private var style = NONE
    private var token = 0
    private var wanted = false
    private var winAt = 0L

    // One token = one eighth-note; "_" holds the previous note, "." is a rest. Each line is 8 bars.
    private val MELODY = arrayOf(
        // SUNNY (chords C G Am F C G F C)
        "E4 _ G4 _ C5 _ G4 _  B4 _ G4 _ D5 _ B4 _  C5 _ E5 _ C5 _ A4 _  A4 _ C5 _ A4 _ F4 _  " +
            "E4 _ G4 _ C5 _ E5 _  D5 _ B4 _ G4 _ B4 _  A4 _ C5 _ A4 _ G4 _  E4 _ G4 _ C5 _ . .",
        // CALM (chords C Am F G C Am F G)
        "G4 _ _ _ E5 _ _ _  D5 _ _ _ C5 _ A4 _  A4 _ _ _ C5 _ _ _  B4 _ _ _ G4 _ . .  " +
            "G4 _ _ _ E5 _ _ _  G5 _ _ _ E5 _ D5 _  C5 _ A4 _ C5 _ D5 _  C5 _ _ _ _ _ . .",
        // PLAYFUL (chords C G C F C G F C)
        "C5 . G4 C5 . G4 C5 .  D5 . B4 D5 . B4 D5 .  E5 . C5 E5 . C5 G5 .  A4 . C5 A4 . F4 A4 .  " +
            "C5 . G4 C5 . G4 C5 .  D5 . B4 D5 . B4 G5 .  A4 _ C5 _ A4 _ F4 _  E4 _ G4 _ C5 _ . ."
    )
    private val CHORDS = arrayOf("C G Am F C G F C", "C Am F G C Am F G", "C G C F C G F C")
    private val PAD = mapOf(
        "C" to floatArrayOf(130.81f, 164.81f, 196.00f),
        "G" to floatArrayOf(123.47f, 146.83f, 196.00f),
        "Am" to floatArrayOf(110.00f, 130.81f, 164.81f),
        "F" to floatArrayOf(174.61f, 220.00f, 261.63f)
    )
    private val BASS = mapOf("C" to 130.81f, "G" to 98.00f, "Am" to 110.00f, "F" to 87.31f)

    // ---- the grown-ups' sound setting ----

    private fun musicVolume(context: Context): Float =
        if (Sounds.level(context) == Sounds.LEVEL_VERY_QUIET) 0.07f else 0.15f

    // ---- playing ----

    /** Starts (or switches to) the music of [mood]. Safe to call again and again. */
    fun start(context: Context, mood: Int) {
        if (mood == NONE || !Sounds.enabled(context)) return
        wanted = true
        if (track != null && style == mood) return
        releaseNow()
        style = mood
        val my = ++token
        val app = context.applicationContext
        val ready = cache[mood]
        if (ready != null) {
            begin(app, ready, my)
        } else {
            Thread {
                val pcm = compose(mood)
                handler.post {
                    cache[mood] = pcm
                    begin(app, pcm, my)
                }
            }.start()
        }
    }

    private fun begin(context: Context, pcm: ShortArray, my: Int) {
        if (!wanted || my != token || track != null) return
        val t = newTrack(pcm, AudioAttributes.CONTENT_TYPE_MUSIC) ?: return
        try {
            t.setLoopPoints(0, pcm.size, -1)
            t.setVolume(0f)
            t.play()
            track = t
            fade(t, 0f, musicVolume(context), 8, null)
        } catch (e: Exception) {
            t.release()
        }
    }

    /** Fades out and stops the music (when a game is left or paused). */
    fun stop() {
        wanted = false
        token++
        val t = track ?: return
        track = null
        style = NONE
        fade(t, 0.12f, 0f, 6) {
            try {
                t.stop()
            } catch (e: Exception) {
                // already stopped
            }
            t.release()
        }
    }

    private fun releaseNow() {
        val t = track ?: return
        track = null
        try {
            t.stop()
        } catch (e: Exception) {
            // already stopped
        }
        t.release()
    }

    private fun fade(t: AudioTrack, from: Float, to: Float, steps: Int, done: (() -> Unit)?) {
        var i = 0
        val r = object : Runnable {
            override fun run() {
                i++
                try {
                    t.setVolume(from + (to - from) * i / steps)
                } catch (e: Exception) {
                    // released
                }
                if (i < steps) handler.postDelayed(this, 80L) else done?.invoke()
            }
        }
        handler.post(r)
    }

    /** A small happy jingle when a round is finished. Never more than once every 1.5 seconds. */
    fun win(context: Context) {
        if (!Sounds.enabled(context)) return
        val now = System.currentTimeMillis()
        if (now - winAt < 1_500L) return
        winAt = now
        val pcm = winPcm ?: makeWin().also { winPcm = it }
        val t = newTrack(pcm, AudioAttributes.CONTENT_TYPE_SONIFICATION) ?: return
        try {
            t.setVolume(if (Sounds.level(context) == Sounds.LEVEL_VERY_QUIET) 0.12f else 0.26f)
            t.play()
            handler.postDelayed({
                try {
                    t.stop()
                } catch (e: Exception) {
                    // already stopped
                }
                t.release()
            }, pcm.size * 1000L / RATE + 250L)
        } catch (e: Exception) {
            t.release()
        }
    }

    private fun newTrack(pcm: ShortArray, contentType: Int): AudioTrack? {
        return try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(contentType)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val t = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(pcm, 0, pcm.size)
            t
        } catch (e: Exception) {
            null
        }
    }

    // ---- composing ----

    private fun freq(name: String): Float {
        val semis = when (name[0]) {
            'C' -> 0; 'D' -> 2; 'E' -> 4; 'F' -> 5; 'G' -> 7; 'A' -> 9; else -> 11
        }
        val midi = 12 * (name[1].digitToInt() + 1) + semis
        return (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()
    }

    /** Adds to the buffer; what runs past the end wraps to the start, so the loop has no seam. */
    private fun add(b: FloatArray, idx: Int, v: Float) {
        b[idx % b.size] += v
    }

    private fun marimba(b: FloatArray, start: Int, f: Float, durS: Float, vol: Float) {
        val n = (minOf(durS, 1.3f) * RATE).toInt()
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            val env = exp(-t * 4.5f) * minOf(1f, i / (0.005f * RATE))
            val s = sin(2.0 * PI * f * t) + 0.22 * sin(8.0 * PI * f * t) * exp(-t * 12f)
            add(b, start + i, (s * vol * env).toFloat())
        }
    }

    private fun bell(b: FloatArray, start: Int, f: Float, durS: Float, vol: Float) {
        val n = (minOf(durS, 2.6f) * RATE).toInt()
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            val env = exp(-t * 1.8f) * minOf(1f, i / (0.008f * RATE))
            val s = sin(2.0 * PI * f * t) + 0.3 * sin(4.0 * PI * f * t) + 0.12 * sin(6.0 * PI * f * t)
            add(b, start + i, (s * vol * env).toFloat())
        }
    }

    private fun pad(b: FloatArray, start: Int, durS: Float, f: Float, vol: Float) {
        val n = (durS * RATE).toInt()
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            val env = minOf(1f, t / 0.3f, (durS - t) / 0.4f).coerceAtLeast(0f)
            val s = sin(2.0 * PI * f * t) + sin(2.0 * PI * f * 1.004 * t) + 0.25 * sin(4.0 * PI * f * t)
            add(b, start + i, (s * vol * env * 0.5).toFloat())
        }
    }

    private fun bass(b: FloatArray, start: Int, f: Float, durS: Float, vol: Float) {
        val n = (durS * RATE).toInt()
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            val env = exp(-t * 1.6f) * minOf(1f, i / (0.01f * RATE))
            val s = sin(2.0 * PI * f * t) + 0.6 * sin(4.0 * PI * f * t)
            add(b, start + i, (s * vol * env).toFloat())
        }
    }

    private fun shaker(b: FloatArray, start: Int, vol: Float) {
        val n = (0.05f * RATE).toInt()
        var prev = 0f
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            val x = Random.nextFloat() * 2f - 1f
            add(b, start + i, (x - prev) * vol * exp(-t * 70f))
            prev = x
        }
    }

    private fun wood(b: FloatArray, start: Int, vol: Float) {
        val n = (0.08f * RATE).toInt()
        for (i in 0 until n) {
            val t = i / RATE.toFloat()
            add(b, start + i, (sin(2.0 * PI * 1000.0 * t) * vol * exp(-t * 55f)).toFloat())
        }
    }

    private fun toPcm(b: FloatArray, peakTarget: Float): ShortArray {
        var peak = 0.0001f
        for (v in b) peak = maxOf(peak, abs(v))
        val k = peakTarget / peak
        return ShortArray(b.size) { (b[it] * k * 32767f).toInt().coerceIn(-32768, 32767).toShort() }
    }

    private fun compose(mood: Int): ShortArray {
        val bpm = when (mood) { SUNNY -> 108; CALM -> 76; else -> 120 }
        val stepN = (RATE * 60.0 / bpm / 2.0).toInt()
        val b = FloatArray(stepN * STEPS)
        val chords = CHORDS[mood].split(" ")
        val barS = 8f * stepN / RATE

        for (bar in 0 until 8) {
            val c = chords[bar]
            val start = bar * 8 * stepN
            for (f in PAD.getValue(c)) pad(b, start, barS + 0.35f, f, 0.16f)
            val bf = BASS.getValue(c)
            when (mood) {
                SUNNY -> {
                    bass(b, start, bf, 1.6f, 0.45f)
                    bass(b, start + 4 * stepN, bf, 1.6f, 0.38f)
                }
                CALM -> bass(b, start, bf, 3.0f, 0.42f)
                else -> for (s in intArrayOf(0, 3, 4, 7)) bass(b, start + s * stepN, bf, 0.9f, 0.4f)
            }
            if (mood == PLAYFUL) for (s in intArrayOf(2, 6)) wood(b, start + s * stepN, 0.16f)
        }
        if (mood == SUNNY) for (s in 1 until STEPS step 2) shaker(b, s * stepN, 0.05f)

        val tokens = MELODY[mood].trim().split(Regex("\\s+"))
        var i = 0
        while (i < tokens.size) {
            val tk = tokens[i]
            if (tk == "." || tk == "_") {
                i++
                continue
            }
            var len = 1
            while (i + len < tokens.size && tokens[i + len] == "_") len++
            val f = freq(tk)
            val durS = len * stepN / RATE.toFloat()
            if (mood == CALM) bell(b, i * stepN, f, durS + 0.6f, 0.5f) else marimba(b, i * stepN, f, durS + 0.25f, 0.55f)
            i += len
        }
        return toPcm(b, 0.8f)
    }

    private fun makeWin(): ShortArray {
        val b = FloatArray((RATE * 1.6f).toInt())
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f)
        for ((k, f) in notes.withIndex()) bell(b, (RATE * 0.11f * k).toInt(), f, 1.2f, 0.4f)
        return toPcm(b, 0.8f)
    }
}
