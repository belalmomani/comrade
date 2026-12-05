package com.cuteghost.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlin.random.Random

/**
 * The happy reward for a right answer: applause plus a spoken "bravo" (recorded clips in res/raw).
 * A single right answer gets a short applause and one of the short praise words; finishing a round gets
 * the long applause and one of the longer praise words. It follows the grown-ups' sound setting.
 */
object Cheer {
    // Which of the four recorded praise clips (praise_1 ... praise_4) are used for what.
    private val SHORT_PRAISE = intArrayOf(1, 2)
    private val LONG_PRAISE = intArrayOf(3, 4)

    private const val APPLAUSE_SHORT = 0
    private const val APPLAUSE_LONG = 5

    private var pool: SoundPool? = null
    private val ids = IntArray(6) // 0 short applause, 1..4 praise, 5 long applause
    private val ready = BooleanArray(6)
    private var lastAt = 0L

    private fun prepare(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) for (i in ids.indices) if (ids[i] == sampleId) ready[i] = true
        }
        val app = context.applicationContext
        ids[0] = p.load(app, R.raw.applause_short, 1)
        ids[1] = p.load(app, R.raw.praise_1, 1)
        ids[2] = p.load(app, R.raw.praise_2, 1)
        ids[3] = p.load(app, R.raw.praise_3, 1)
        ids[4] = p.load(app, R.raw.praise_4, 1)
        ids[5] = p.load(app, R.raw.applause_long, 1)
        pool = p
    }

    /** Loads the clips ahead of time so the first cheer is not late. */
    fun warmUp(context: Context) {
        if (Sounds.enabled(context)) prepare(context)
    }

    private fun play(context: Context, slot: Int, volume: Float) {
        val p = pool ?: return
        if (!ready[slot]) return
        val v = if (Sounds.level(context) == Sounds.LEVEL_VERY_QUIET) volume * 0.5f else volume
        p.play(ids[slot], v, v, 1, 0, 1f)
    }

    /** One right answer. */
    fun correct(context: Context) {
        if (!Sounds.enabled(context)) return
        val now = System.currentTimeMillis()
        if (now - lastAt < 700L) return
        lastAt = now
        prepare(context)
        play(context, APPLAUSE_SHORT, 0.45f)
        play(context, SHORT_PRAISE[Random.nextInt(SHORT_PRAISE.size)], 0.95f)
    }

    /** A whole round finished. */
    fun roundDone(context: Context) {
        if (!Sounds.enabled(context)) return
        lastAt = System.currentTimeMillis()
        prepare(context)
        play(context, APPLAUSE_LONG, 0.55f)
        play(context, LONG_PRAISE[Random.nextInt(LONG_PRAISE.size)], 0.95f)
    }
}
