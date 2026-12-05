package com.cuteghost.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * The ghost's own voice (a recorded clip in res/raw: ghost_hungry). At each meal time the hungry ghost asks
 * for food ONCE: the request is remembered per ghost and per meal, so the retries of the same meal stay quiet
 * (the ghost still shows its bubble), and the next meal gets its own request. Babies speak a little higher.
 * It follows the grown-ups' sound setting.
 */
object GhostVoice {
    private const val PREFS = "ghost_voice"

    private var pool: SoundPool? = null
    private var sample = 0
    private var ready = false

    private fun prepare(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, _, status -> if (status == 0) ready = true }
        sample = p.load(context.applicationContext, R.raw.ghost_hungry, 1)
        pool = p
    }

    /** Loads the clip ahead of time so the first request is not lost. */
    fun warmUp(context: Context) {
        if (Sounds.enabled(context)) prepare(context)
    }

    /**
     * The ghost [ghostId] asks for food. [mealKey] is the moment this meal became due (it changes with every
     * meal), so the same meal is never asked for twice, even after the app is restarted.
     */
    fun askForFood(context: Context, ghostId: String, mealKey: Long, baby: Boolean) {
        if (!Sounds.enabled(context)) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong("food_$ghostId", -1L) == mealKey) return
        prepare(context)
        val p = pool ?: return
        if (!ready) return // not loaded yet: stay silent now and try again at the next retry of this meal
        prefs.edit().putLong("food_$ghostId", mealKey).apply()
        val v = if (Sounds.level(context) == Sounds.LEVEL_VERY_QUIET) 0.5f else 0.95f
        p.play(sample, v, v, 1, 0, if (baby) 1.3f else 1f)
    }
}
