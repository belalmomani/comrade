package com.cuteghost.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * The spoken numbers 1 to 10 (recorded clips in res/raw: num_1 ... num_10).
 * Used by the number games when the child counts or taps a number. It follows the grown-ups' sound setting.
 */
object NumberVoice {
    private var pool: SoundPool? = null
    private val ids = IntArray(11)
    private val ready = BooleanArray(11)
    private var lastStream = 0

    private fun prepare(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) for (n in 1..10) if (ids[n] == sampleId) ready[n] = true
        }
        val app = context.applicationContext
        val res = intArrayOf(
            0, R.raw.num_1, R.raw.num_2, R.raw.num_3, R.raw.num_4, R.raw.num_5,
            R.raw.num_6, R.raw.num_7, R.raw.num_8, R.raw.num_9, R.raw.num_10
        )
        for (n in 1..10) ids[n] = p.load(app, res[n], 1)
        pool = p
    }

    /** Loads the clips ahead of time so the first number is not late. */
    fun warmUp(context: Context) {
        if (Sounds.enabled(context)) prepare(context)
    }

    /** Says the number [n] (1 to 10); a new number cuts the previous one short. */
    fun say(context: Context, n: Int) {
        if (n !in 1..10 || !Sounds.enabled(context)) return
        prepare(context)
        val p = pool ?: return
        if (!ready[n]) return
        if (lastStream != 0) p.stop(lastStream)
        val v = if (Sounds.level(context) == Sounds.LEVEL_VERY_QUIET) 0.5f else 0.9f
        lastStream = p.play(ids[n], v, v, 1, 0, 1f)
    }
}
