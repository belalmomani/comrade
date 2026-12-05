package com.cuteghost.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Small games for the little ones, with no words: popping bubbles, matching shapes, sorting colours. */
object MiniGames {

    /** Each finished round gives a star, up to this many stars a day. */
    const val DAILY_STAR_CAP = 6

    const val GAME_BUBBLES = 0
    const val GAME_SHAPES = 1
    const val GAME_COLORS = 2
    const val GAME_COUNTING = 3
    const val GAME_DOCTOR = 4
    const val GAME_CLASS = 5
    const val GAME_GHOST_BUBBLES = 6
    const val GAME_BUTTERFLY = 7
    const val GAME_BALL = 8
    const val GAME_WHICH = 9
    const val GAME_TWINS = 10
    const val GAME_BAND = 11
    const val GAME_ANIMALS = 12
    const val GAME_PEEKABOO = 13

    // The learning section: number games for ages 1 to 5 (the hub is only the menu tile that opens them).
    const val GAME_LEARN_COUNT = 14
    const val GAME_LEARN_MORE = 15
    const val GAME_LEARN_PICK = 16
    const val GAME_LEARN_ORDER = 17
    const val GAME_LEARN_ADD = 18
    const val GAME_LEARN_SUB = 19
    const val GAME_LEARN_HUB = 20
    const val GAME_BALLPIT = 21
    const val GAME_CARS = 22
    val LEARN_GAMES = intArrayOf(
        GAME_LEARN_COUNT, GAME_LEARN_MORE, GAME_LEARN_PICK, GAME_LEARN_ORDER, GAME_LEARN_ADD, GAME_LEARN_SUB
    )

    /** How many stages each number game has. Counting is the longest: 1-2, 1-3 ... 1-10, then shuffled, then shuffled more. */
    fun learnStageCount(game: Int): Int = when (game) {
        GAME_LEARN_COUNT -> 12
        GAME_LEARN_MORE -> 4
        GAME_LEARN_PICK -> 5
        GAME_LEARN_ORDER -> 6
        GAME_CARS -> 5
        else -> 5
    }

    private const val ROUNDS_PER_STAGE = 2

    fun learnStage(context: Context, game: Int): Int = stageOf(context, "learn_stage_$game", learnStageCount(game))

    /**
     * A round of a number game is finished. A child moves up only after two finished rounds of a stage,
     * and at most one stage a day, so the stages last and the game does not get boring.
     */
    fun learnRoundDone(context: Context, game: Int) {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stage = learnStage(context, game)
        val rounds = sp.getInt("learn_rounds_$game", 0) + 1
        val today = (System.currentTimeMillis() / 86_400_000L).toInt()
        if (rounds >= ROUNDS_PER_STAGE && sp.getInt("learn_up_day_$game", -1) != today && stage < learnStageCount(game) - 1) {
            sp.edit().putInt("learn_stage_$game", stage + 1).putInt("learn_rounds_$game", 0).putInt("learn_up_day_$game", today).apply()
        } else {
            sp.edit().putInt("learn_rounds_$game", minOf(rounds, ROUNDS_PER_STAGE)).apply()
        }
    }

    fun learnTitle(game: Int): String = when (game) {
        GAME_LEARN_COUNT -> "نعدّ معًا"
        GAME_LEARN_MORE -> "أيهما أكثر؟"
        GAME_LEARN_PICK -> "كم عددها؟"
        GAME_LEARN_ORDER -> "رتّب الأرقام"
        GAME_LEARN_ADD -> "جمع سهل"
        else -> "طرح سهل"
    }

    fun learnAges(game: Int): String = when (game) {
        GAME_LEARN_COUNT -> "من سنة إلى 3 سنوات"
        GAME_LEARN_MORE -> "من 2 إلى 4 سنوات"
        GAME_LEARN_PICK -> "من 3 إلى 5 سنوات"
        GAME_LEARN_ORDER, GAME_LEARN_ADD -> "من 4 إلى 5 سنوات"
        else -> "5 سنوات"
    }

    private const val PREFS = "ghost_goals"
    private const val KEY_DAY = "mg_day"
    private const val KEY_COUNT = "mg_count"
    private const val KEY_SHAPES_STAGE = "shapes_stage"

    /** The shape game has six stages, from one big shape up to four. */
    const val STAGES = 6

    /** The stage the child reached in the shape game (kept between visits). */
    fun shapesStage(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_SHAPES_STAGE, 0).coerceIn(0, STAGES - 1)

    /** The colour game has five stages (one bin and one ball, up to three bins with two balls each). */
    const val COLOR_STAGES = 5

    /** The bubble game has three stages: a few big slow bubbles, then more and smaller. */
    const val BUBBLE_STAGES = 3

    fun colorsStage(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("colors_stage", 0).coerceIn(0, COLOR_STAGES - 1)

    fun setColorsStage(context: Context, stage: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt("colors_stage", stage.coerceIn(0, COLOR_STAGES - 1)).apply()
    }

    fun bubblesStage(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("bubbles_stage", 0).coerceIn(0, BUBBLE_STAGES - 1)

    fun setBubblesStage(context: Context, stage: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt("bubbles_stage", stage.coerceIn(0, BUBBLE_STAGES - 1)).apply()
    }

    /** The butterfly game has two stages (two butterflies, then three); the twins game has four. */
    const val BUTTERFLY_STAGES = 2
    const val TWINS_STAGES = 4

    private fun stageOf(context: Context, key: String, max: Int): Int =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(key, 0).coerceIn(0, max - 1)

    private fun setStageOf(context: Context, key: String, value: Int, max: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(key, value.coerceIn(0, max - 1)).apply()
    }

    /** The animal game has two stages: three animals (cat, duck, cow), then five. */
    const val ANIMAL_STAGES = 2

    fun animalStage(context: Context): Int = stageOf(context, "animal_stage", ANIMAL_STAGES)
    fun setAnimalStage(context: Context, stage: Int) = setStageOf(context, "animal_stage", stage, ANIMAL_STAGES)

    /** The peekaboo game has three stages: one cloud, then two, then three. */
    const val PEEK_STAGES = 3

    fun peekabooStage(context: Context): Int = stageOf(context, "peekaboo_stage", PEEK_STAGES)
    fun setPeekabooStage(context: Context, stage: Int) = setStageOf(context, "peekaboo_stage", stage, PEEK_STAGES)

    fun butterflyStage(context: Context): Int = stageOf(context, "butterfly_stage", BUTTERFLY_STAGES)
    fun setButterflyStage(context: Context, stage: Int) = setStageOf(context, "butterfly_stage", stage, BUTTERFLY_STAGES)
    fun twinsStage(context: Context): Int = stageOf(context, "twins_stage", TWINS_STAGES)
    fun setTwinsStage(context: Context, stage: Int) = setStageOf(context, "twins_stage", stage, TWINS_STAGES)

    /**
     * A round of [game] was finished: the round's star as before, the game's daily challenge (the first round of
     * each game each day), and the game's sticker the first time ever.
     */
    fun roundDone(context: Context, game: Int) {
        reward(context)
        Challenges.completeDaily(context, "daily_game_" + game, 1)
        Album.unlock(context, Album.gameStickerId(game))
    }

    /** At most this many golden-bubble stars a day. */
    const val DAILY_GOLD_CAP = 5

    /** A golden bubble was popped: one star, which counts like any star for the village and wardrobe purchases. */
    fun goldenStar(context: Context): Boolean {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = DailyGoals.dayNumber()
        val n = if (p.getInt("gold_day", -1) == today) p.getInt("gold_count", 0) else 0
        if (n >= DAILY_GOLD_CAP) return false
        p.edit().putInt("gold_day", today).putInt("gold_count", n + 1).apply()
        Wardrobe.addStars(context, 1)
        return true
    }

    /** The classroom has three stages: two pupils, then three, then four. */
    const val CLASS_STAGES = 3

    fun classStage(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("class_stage", 0).coerceIn(0, CLASS_STAGES - 1)

    fun setClassStage(context: Context, stage: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt("class_stage", stage.coerceIn(0, CLASS_STAGES - 1)).apply()
    }

    fun setShapesStage(context: Context, stage: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_SHAPES_STAGE, stage.coerceIn(0, STAGES - 1)).apply()
    }

    /** A round was finished. Returns true when it gave a star (the day's limit stops the stars, not the fun). */
    fun reward(context: Context): Boolean = grantStar(context)

    /**
     * One star from the games, inside the daily limit shared by the rounds and the daily challenges.
     * Returns false (and gives nothing) once the limit of the day was reached.
     */
    fun grantStar(context: Context): Boolean {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = DailyGoals.dayNumber()
        val n = if (p.getInt(KEY_DAY, -1) == today) p.getInt(KEY_COUNT, 0) else 0
        if (n >= DAILY_STAR_CAP) return false
        p.edit().putInt(KEY_DAY, today).putInt(KEY_COUNT, n + 1).apply()
        Wardrobe.addStars(context, 1)
        return true
    }
}

// ============================================================ drawing helpers

internal val PALETTE = intArrayOf(
    Color.parseColor("#FF6B6B"), Color.parseColor("#4DA3FF"),
    Color.parseColor("#FFC93C"), Color.parseColor("#4CC38A")
)
/** How many shapes each stage of the shape game has; the last two stages have grey holes (no colour hint). */
private val STAGE_COUNTS = intArrayOf(1, 2, 3, 4, 3, 4)
private val HOLE_GREY = Color.parseColor("#9A93B8")

/** The colour game: how many bins, and how many balls for each bin, at every stage. */
private val COLOR_BINS = intArrayOf(1, 2, 3, 2, 3)
private val COLOR_PER = intArrayOf(1, 1, 1, 2, 2)

/** The bubble game: bubbles to pop, bubbles on screen at once, their size and their speed, at every stage. */
private val BUBBLE_GOALS = intArrayOf(4, 6, 8)
private val BUBBLE_MAX = intArrayOf(4, 5, 7)
private val BUBBLE_SIZE = floatArrayOf(1.3f, 1.15f, 1f)
private val BUBBLE_SPEED = floatArrayOf(0.75f, 0.9f, 1f)
/** The hospital's patients: the colour of the sick ghost and the order of the three cares (0 thermometer, 1 medicine, 2 heart). */
private val PATIENT_COLORS = intArrayOf(Color.parseColor("#D3EBCB"), Color.parseColor("#CFE3F7"), Color.parseColor("#F7D9D9"))
private val PATIENT_ORDERS = arrayOf(intArrayOf(0, 1, 2), intArrayOf(1, 0, 2), intArrayOf(0, 2, 1))
private val helperPath = Path()
private val helperRect = RectF()

internal fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

private fun starPath(cx: Float, cy: Float, r: Float): Path {
    helperPath.reset()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = (-90f + i * 36f) * (PI.toFloat() / 180f)
        val x = cx + cos(a) * rad
        val y = cy + sin(a) * rad
        if (i == 0) helperPath.moveTo(x, y) else helperPath.lineTo(x, y)
    }
    helperPath.close()
    return helperPath
}

/** Shape 0 circle, 1 square, 2 triangle, 3 star. A hole is faint with an outline; otherwise it is solid. */
internal fun drawShape(c: Canvas, p: Paint, type: Int, cx: Float, cy: Float, r: Float, color: Int, hole: Boolean, d: Float) {
    val steps = if (hole) 2 else 1
    for (pass in 0 until steps) {
        val stroke = hole && pass == 1
        if (stroke) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f * d
            p.strokeJoin = Paint.Join.ROUND
            p.color = color
        } else {
            p.style = Paint.Style.FILL
            p.color = if (hole) withAlpha(color, 70) else color
        }
        when (type) {
            0 -> c.drawCircle(cx, cy, r, p)
            1 -> {
                helperRect.set(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f)
                c.drawRoundRect(helperRect, r * 0.18f, r * 0.18f, p)
            }
            2 -> {
                helperPath.reset()
                helperPath.moveTo(cx, cy - r)
                helperPath.lineTo(cx + r * 1.0f, cy + r * 0.8f)
                helperPath.lineTo(cx - r * 1.0f, cy + r * 0.8f)
                helperPath.close()
                c.drawPath(helperPath, p)
            }
            else -> c.drawPath(starPath(cx, cy, r * 1.05f), p)
        }
    }
    p.style = Paint.Style.FILL
    if (!hole) {
        p.color = Color.argb(110, 255, 255, 255)
        c.drawCircle(cx - r * 0.35f, cy - r * 0.35f, r * 0.14f, p)
    }
}

/** The things in the counting book: 0 apple, 1 duck, 2 flower, 3 balloon. A different one each day. */
internal fun drawBookItem(c: Canvas, p: Paint, kind: Int, cx: Float, cy: Float, r: Float) {
    p.style = Paint.Style.FILL
    when (kind) {
        0 -> {
            p.color = Color.parseColor("#E5484D")
            c.drawCircle(cx - r * 0.25f, cy + r * 0.1f, r * 0.7f, p)
            c.drawCircle(cx + r * 0.25f, cy + r * 0.1f, r * 0.7f, p)
            p.color = Color.parseColor("#7A4B2A")
            helperRect.set(cx - r * 0.06f, cy - r * 0.95f, cx + r * 0.06f, cy - r * 0.45f)
            c.drawRoundRect(helperRect, r * 0.06f, r * 0.06f, p)
            p.color = Color.parseColor("#4CC38A")
            helperRect.set(cx + r * 0.06f, cy - r * 1.0f, cx + r * 0.6f, cy - r * 0.55f)
            c.drawOval(helperRect, p)
            p.color = Color.argb(120, 255, 255, 255)
            c.drawCircle(cx - r * 0.5f, cy - r * 0.1f, r * 0.12f, p)
        }
        1 -> {
            p.color = Color.parseColor("#FFD43B")
            c.drawCircle(cx - r * 0.1f, cy + r * 0.25f, r * 0.8f, p)
            c.drawCircle(cx + r * 0.45f, cy - r * 0.4f, r * 0.45f, p)
            p.color = Color.parseColor("#FF8A2B")
            helperPath.reset()
            helperPath.moveTo(cx + r * 0.85f, cy - r * 0.5f)
            helperPath.lineTo(cx + r * 1.2f, cy - r * 0.38f)
            helperPath.lineTo(cx + r * 0.85f, cy - r * 0.26f)
            helperPath.close()
            c.drawPath(helperPath, p)
            p.color = Color.parseColor("#2B2540")
            c.drawCircle(cx + r * 0.58f, cy - r * 0.5f, r * 0.07f, p)
        }
        2 -> {
            p.color = Color.parseColor("#FF8FB8")
            for (k in 0 until 5) {
                val a = k * 1.2566f
                c.drawCircle(cx + cos(a) * r * 0.5f, cy + sin(a) * r * 0.5f, r * 0.38f, p)
            }
            p.color = Color.parseColor("#FFD43B")
            c.drawCircle(cx, cy, r * 0.3f, p)
        }
        else -> {
            p.color = Color.parseColor("#4DA3FF")
            helperRect.set(cx - r * 0.62f, cy - r * 0.95f, cx + r * 0.62f, cy + r * 0.55f)
            c.drawOval(helperRect, p)
            helperPath.reset()
            helperPath.moveTo(cx, cy + r * 0.5f)
            helperPath.lineTo(cx - r * 0.12f, cy + r * 0.72f)
            helperPath.lineTo(cx + r * 0.12f, cy + r * 0.72f)
            helperPath.close()
            c.drawPath(helperPath, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = r * 0.05f
            p.color = Color.parseColor("#8A93A0")
            c.drawLine(cx, cy + r * 0.72f, cx + r * 0.1f, cy + r * 1.05f, p)
            p.style = Paint.Style.FILL
            p.color = Color.argb(120, 255, 255, 255)
            c.drawCircle(cx - r * 0.25f, cy - r * 0.45f, r * 0.14f, p)
        }
    }
}

/** The ghost friend: it floats, and jumps for joy when [joy] is 1. */
internal fun drawCuteGhost(
    c: Canvas, p: Paint, cx: Float, baseY: Float, r: Float, t: Float, joy: Float,
    body: Int = Color.parseColor("#F7F4FF"), sad: Boolean = false
) {
    val cy = baseY + sin(t * 2.2f) * r * 0.05f - joy * abs(sin(t * 7f)) * r * 0.5f
    val bottom = cy + r * 1.1f
    p.style = Paint.Style.FILL
    p.color = Color.argb(34, 0, 0, 0)
    helperRect.set(cx - r * 0.9f, baseY + r * 1.1f, cx + r * 0.9f, baseY + r * 1.35f)
    c.drawOval(helperRect, p)

    helperPath.reset()
    helperPath.moveTo(cx - r, cy)
    helperRect.set(cx - r, cy - r, cx + r, cy + r)
    helperPath.arcTo(helperRect, 180f, 180f)
    helperPath.lineTo(cx + r, bottom)
    for (i in 0 until 3) {
        val x1 = cx + r - (2f * i + 1f) * r / 3f
        val x2 = cx + r - (2f * i + 2f) * r / 3f
        val wave = if (i % 2 == 0) r * 0.28f else -r * 0.28f
        helperPath.quadTo(x1, bottom + wave, x2, bottom)
    }
    helperPath.close()
    p.color = body
    c.drawPath(helperPath, p)

    p.color = Color.parseColor("#2B2540")
    c.drawCircle(cx - r * 0.35f, cy - r * 0.05f, r * 0.1f, p)
    c.drawCircle(cx + r * 0.35f, cy - r * 0.05f, r * 0.1f, p)
    p.color = Color.parseColor("#FFB6D5")
    c.drawCircle(cx - r * 0.58f, cy + r * 0.28f, r * 0.12f, p)
    c.drawCircle(cx + r * 0.58f, cy + r * 0.28f, r * 0.12f, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = r * 0.07f
    p.strokeCap = Paint.Cap.ROUND
    p.color = Color.parseColor("#2B2540")
    if (sad) {
        helperRect.set(cx - r * 0.22f, cy + r * 0.3f, cx + r * 0.22f, cy + r * 0.6f)
        c.drawArc(helperRect, 200f, 140f, false, p)
    } else {
        helperRect.set(cx - r * 0.25f, cy + r * 0.05f, cx + r * 0.25f, cy + r * 0.45f)
        c.drawArc(helperRect, 20f, 140f, false, p)
    }
    p.style = Paint.Style.FILL
}

/** Gold stars circling around the ghost while a round is celebrated. */
private fun drawCelebration(c: Canvas, p: Paint, cx: Float, cy: Float, t: Float, d: Float) {
    for (k in 0 until 8) {
        val a = t * 2f + k * 0.785f
        val x = cx + cos(a) * 92f * d
        val y = cy + sin(a) * 58f * d
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#FFC93C")
        c.drawPath(starPath(x, y, (9f + 4f * sin(t * 6f + k)) * d), p)
    }
}

// ============================================================ game base

private abstract class GameView(context: Context) : View(context) {

    protected val d = resources.displayMetrics.density
    protected val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    protected var clock = 0f
    var onRound: (() -> Unit)? = null
    var onStar: (() -> Unit)? = null
    var onProgress: ((Int) -> Unit)? = null // a game-specific event: for the animal game, the animal that was found

    private var last = 0L
    private var running = false
    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            val now = SystemClock.uptimeMillis()
            val dt = ((now - last) / 1000f).coerceIn(0f, 0.05f)
            last = now
            clock += dt
            step(dt)
            invalidate()
            postOnAnimation(this)
        }
    }

    protected abstract fun step(dt: Float)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        last = SystemClock.uptimeMillis()
        postOnAnimation(ticker)
    }

    override fun onDetachedFromWindow() {
        running = false
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    protected fun paintBackground(canvas: Canvas, shader: Shader?) {
        paint.style = Paint.Style.FILL
        paint.shader = shader
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    protected fun sky(h: Int): Shader =
        LinearGradient(0f, 0f, 0f, h.toFloat(), Color.parseColor("#BDE6FF"), Color.parseColor("#F5F3FF"), Shader.TileMode.CLAMP)
}

// ============================================================ game 1: bubbles

private class BubblesView(context: Context) : GameView(context) {

    private class Bubble(var x: Float, var y: Float, val r: Float, val speed: Float, val color: Int, val phase: Float)
    private class Burst(val x: Float, val y: Float, val color: Int) {
        var t = 0f
    }

    private val bubbles = ArrayList<Bubble>()
    private val bursts = ArrayList<Burst>()
    private var spawnT = 0f
    private var popped = 0
    private var celebrate = 0f
    private var stage = MiniGames.bubblesStage(context)
    private val goal: Int get() = BUBBLE_GOALS[stage]
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
    }

    private fun sway(b: Bubble): Float = b.x + sin(clock * 1.5f + b.phase) * 10f * d

    override fun step(dt: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                popped = 0
                stage = MiniGames.bubblesStage(context)
            }
        } else {
            spawnT -= dt
            if (spawnT <= 0f && bubbles.size < BUBBLE_MAX[stage]) {
                spawnT = 0.8f
                val r = (34f + Random.nextFloat() * 14f) * d * BUBBLE_SIZE[stage]
                val color = PALETTE[Random.nextInt(PALETTE.size)]
                bubbles.add(
                    Bubble(
                        r + Random.nextFloat() * (w - 2f * r), h + r, r,
                        (40f + Random.nextFloat() * 30f) * d * BUBBLE_SPEED[stage], color, Random.nextFloat() * 6.28f
                    )
                )
            }
        }
        for (b in bubbles) b.y -= b.speed * dt
        bubbles.removeAll { it.y < -it.r }
        for (x in bursts) x.t += dt
        bursts.removeAll { it.t > 0.5f }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val a = e.actionMasked
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            val i = e.actionIndex
            popAt(e.getX(i), e.getY(i))
        }
        return true
    }

    private fun popAt(x: Float, y: Float) {
        if (celebrate > 0f) return
        var best: Bubble? = null
        var bestDist = Float.MAX_VALUE
        for (b in bubbles) {
            val dx = sway(b) - x
            val dy = b.y - y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < b.r * 1.3f && dist < bestDist) {
                best = b
                bestDist = dist
            }
        }
        val hit = best ?: return
        bubbles.remove(hit)
        bursts.add(Burst(sway(hit), hit.y, hit.color))
        Sounds.play(context, Snd.POP)
        popped++
        if (popped >= goal) {
            for (o in bubbles) bursts.add(Burst(sway(o), o.y, o.color))
            bubbles.clear()
            celebrate = 2.2f
            onRound?.invoke()
            MiniGames.setBubblesStage(context, (stage + 1) % MiniGames.BUBBLE_STAGES)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)

        // how many are popped: a row of dots that fill up
        val gap = 26f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < popped) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(x0 + i * gap, 70f * d, 9f * d, paint)
        }

        for (b in bubbles) {
            val x = sway(b)
            paint.style = Paint.Style.FILL
            paint.color = withAlpha(b.color, 110)
            canvas.drawCircle(x, b.y, b.r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * d
            paint.color = withAlpha(b.color, 235)
            canvas.drawCircle(x, b.y, b.r, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(190, 255, 255, 255)
            canvas.drawCircle(x - b.r * 0.35f, b.y - b.r * 0.35f, b.r * 0.18f, paint)
        }
        for (u in bursts) {
            val k = u.t / 0.5f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * d
            paint.color = withAlpha(u.color, ((1f - k) * 255f).toInt())
            canvas.drawCircle(u.x, u.y, 20f * d + k * 50f * d, paint)
            paint.style = Paint.Style.FILL
            for (n in 0 until 6) {
                val a = n * 1.047f
                canvas.drawCircle(u.x + cos(a) * (24f + 46f * k) * d, u.y + sin(a) * (24f + 46f * k) * d, 4f * d, paint)
            }
        }
        val gy = h - 90f * d
        drawCuteGhost(canvas, paint, w / 2f, gy, 34f * d, clock, if (celebrate > 0f) 1f else 0f)
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, gy, clock, d)
    }
}

// ============================================================ games 2 and 3: drag and match

/**
 * Shapes: drag each shape into its matching hole. Colours: drag each ball into the bin of its colour.
 * Three kinds are in play each round, picked at random.
 */
private class DragMatchView(context: Context, private val colorsMode: Boolean) : GameView(context) {

    private class Item(val type: Int, var x: Float, var y: Float, val hx: Float, val hy: Float) {
        var placed = false
        var shake = 0f
    }

    private val items = ArrayList<Item>()
    private val tx = FloatArray(4)
    private val ty = FloatArray(4)
    private val ttype = IntArray(4)
    private val placedIn = IntArray(4)
    private var count = 3
    private var stage = if (colorsMode) MiniGames.colorsStage(context) else MiniGames.shapesStage(context)
    private var perBin = 1
    private var grayHoles = false
    private var drag: Item? = null
    private var offX = 0f
    private var offY = 0f
    private var celebrate = 0f
    private var bg: Shader? = null
    private var r = 0f
    private var ir = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (w > 0 && h > 0) newRound()
    }

    private fun newRound() {
        val w = width.toFloat()
        val h = height.toFloat()
        count = if (colorsMode) COLOR_BINS[stage] else STAGE_COUNTS[stage]
        grayHoles = !colorsMode && stage >= 4
        r = when (count) {
            1 -> 66f * d
            2 -> min(w * 0.2f, 62f * d)
            3 -> min(w / 3f * 0.42f, 62f * d)
            else -> min(w * 0.17f, 52f * d)
        }
        ir = if (colorsMode) r * 0.5f else r * 0.8f
        val all = mutableListOf(0, 1, 2, 3)
        all.shuffle()
        for (i in 0 until count) {
            ttype[i] = all[i]
            if (count == 4) {
                tx[i] = w * (if (i % 2 == 0) 0.3f else 0.7f)
                ty[i] = h * (if (i < 2) 0.19f else 0.37f)
            } else {
                tx[i] = w * (2 * i + 1) / (2f * count)
                ty[i] = h * 0.27f
            }
            placedIn[i] = 0
        }
        val per = if (colorsMode) COLOR_PER[stage] else 1
        perBin = per
        val list = ArrayList<Int>()
        for (i in 0 until count) for (k in 0 until per) list.add(ttype[i])
        list.shuffle()
        val rows = if (list.size > 3) 2 else 1
        val cols = (list.size + rows - 1) / rows
        items.clear()
        for ((n, type) in list.withIndex()) {
            val row = n / cols
            val col = n % cols
            val hx = w * (2 * col + 1) / (2f * cols)
            val hy = if (rows == 1) h * 0.68f else h * ((if (colorsMode) 0.56f else 0.6f) + 0.15f * row)
            items.add(Item(type, hx, hy, hx, hy))
        }
        drag = null
        celebrate = 0f
    }

    override fun step(dt: Float) {
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                stage = if (colorsMode) MiniGames.colorsStage(context) else MiniGames.shapesStage(context)
                newRound()
            }
            return
        }
        for (item in items) {
            if (item.placed || item === drag) continue
            val k = min(1f, dt * 10f)
            item.x += (item.hx - item.x) * k
            item.y += (item.hy - item.y) * k
            if (item.shake > 0f) item.shake = max(0f, item.shake - dt)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (celebrate > 0f) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                for (i in items.indices.reversed()) {
                    val item = items[i]
                    if (item.placed) continue
                    val dx = item.x - e.x
                    val dy = item.y - e.y
                    if (sqrt(dx * dx + dy * dy) <= ir * 1.5f) {
                        drag = item
                        offX = dx
                        offY = dy
                        break
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val item = drag
                if (item != null) {
                    item.x = e.x + offX
                    item.y = e.y + offY
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val item = drag
                drag = null
                if (item != null) drop(item)
            }
        }
        return true
    }

    private fun drop(item: Item) {
        for (i in 0 until count) {
            val dx = item.x - tx[i]
            val dy = item.y - ty[i]
            if (sqrt(dx * dx + dy * dy) < r * 1.1f) {
                if (ttype[i] == item.type) {
                    item.placed = true
                    val idx = placedIn[i]
                    placedIn[i] = idx + 1
                    if (colorsMode) {
                        item.x = tx[i] + (idx - (perBin - 1) / 2f) * ir * 0.9f
                        item.y = ty[i] - r * 0.3f
                    } else {
                        item.x = tx[i]
                        item.y = ty[i]
                    }
                    Sounds.play(context, Snd.POP)
                    var all = true
                    for (o in items) if (!o.placed) all = false
                    if (all) {
                        celebrate = 2.4f
                        onRound?.invoke()
                        // the next stage is saved now, and starts when the celebration is over
                        if (colorsMode) {
                            MiniGames.setColorsStage(context, (stage + 1) % MiniGames.COLOR_STAGES)
                        } else {
                            MiniGames.setShapesStage(context, (stage + 1) % MiniGames.STAGES)
                        }
                    }
                    return
                }
                item.shake = 0.4f
                break
            }
        }
    }

    private fun drawBin(c: Canvas, i: Int) {
        val color = PALETTE[ttype[i]]
        val x = tx[i]
        val y = ty[i]
        helperPath.reset()
        helperPath.moveTo(x - r * 0.9f, y - r * 0.55f)
        helperPath.lineTo(x + r * 0.9f, y - r * 0.55f)
        helperPath.lineTo(x + r * 0.65f, y + r * 0.85f)
        helperPath.lineTo(x - r * 0.65f, y + r * 0.85f)
        helperPath.close()
        paint.style = Paint.Style.FILL
        paint.color = color
        c.drawPath(helperPath, paint)
        paint.color = Color.argb(120, 255, 255, 255)
        helperRect.set(x - r * 0.9f, y - r * 0.68f, x + r * 0.9f, y - r * 0.42f)
        c.drawOval(helperRect, paint)
    }

    private fun drawItem(c: Canvas, item: Item, scale: Float) {
        val color = PALETTE[item.type]
        val x = item.x + sin(item.shake * 40f) * 6f * d * item.shake
        if (colorsMode) {
            paint.style = Paint.Style.FILL
            paint.color = color
            c.drawCircle(x, item.y, ir * scale, paint)
            paint.color = Color.argb(120, 255, 255, 255)
            c.drawCircle(x - ir * 0.35f * scale, item.y - ir * 0.35f * scale, ir * 0.18f * scale, paint)
        } else {
            drawShape(c, paint, item.type, x, item.y, ir * scale, color, false, d)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)

        // the stages: a dot for each, gold for the ones reached
        run {
            val total = if (colorsMode) MiniGames.COLOR_STAGES else MiniGames.STAGES
            val filled = if (celebrate > 0f) stage + 1 else stage
            val gap = 22f * d
            val x0 = w / 2f - (total - 1) * gap / 2f
            for (i in 0 until total) {
                paint.style = Paint.Style.FILL
                paint.color = if (i < filled) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
                canvas.drawCircle(x0 + i * gap, 52f * d, 6.5f * d, paint)
            }
        }
        for (i in 0 until count) {
            if (colorsMode) {
                drawBin(canvas, i)
            } else {
                val filled = placedIn[i] > 0
                val color = if (filled || !grayHoles) PALETTE[ttype[i]] else HOLE_GREY
                drawShape(canvas, paint, ttype[i], tx[i], ty[i], r * 0.85f, color, !filled, d)
            }
        }
        for ((n, item) in items.withIndex()) {
            if (item === drag) continue
            val pulse = if (item.placed || celebrate > 0f) 1f else 1f + 0.04f * sin(clock * 3f + n)
            drawItem(canvas, item, pulse)
        }
        val dragged = drag
        if (dragged != null) drawItem(canvas, dragged, 1.15f)

        val gy = h - 62f * d
        drawCuteGhost(canvas, paint, w / 2f, gy, 26f * d, clock, if (celebrate > 0f) 1f else 0f)
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, h * 0.5f, clock, d)
    }
}

// ============================================================ game 4: the counting book (library)

/**
 * A picture book with five pages: one thing on the first page, two on the next, up to five.
 * The child touches every thing to count it; when all are counted the page turns.
 */
private class CountingView(context: Context) : GameView(context) {

    private val pages = 5
    private val bookKind = DailyGoals.dayNumber() % 4
    private var page = 0
    private val counted = BooleanArray(5)
    private var turn = 0f
    private var celebrate = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
    }

    private fun count(): Int = page + 1

    private fun pageLeft(): Float = width * 0.08f
    private fun pageRight(): Float = width * 0.92f
    private fun pageTop(): Float = height * 0.16f
    private fun pageBottom(): Float = height * 0.70f

    private fun firstRow(k: Int): Int = if (k <= 3) k else k / 2

    private fun colsOf(i: Int, k: Int): Int {
        val r0 = firstRow(k)
        return if (i < r0) r0 else k - r0
    }

    private fun itemX(i: Int, k: Int): Float {
        val r0 = firstRow(k)
        val col = if (i < r0) i else i - r0
        val cols = colsOf(i, k)
        return pageLeft() + (pageRight() - pageLeft()) * (2 * col + 1) / (2f * cols)
    }

    private fun itemY(i: Int, k: Int): Float {
        val mid = (pageTop() + pageBottom()) / 2f
        if (k <= 3) return mid
        val span = pageBottom() - pageTop()
        return if (i < firstRow(k)) pageTop() + span * 0.32f else pageTop() + span * 0.72f
    }

    private fun itemRadius(k: Int): Float {
        val cols = max(firstRow(k), k - firstRow(k))
        return min((pageRight() - pageLeft()) / (cols * 2.5f), 40f * d)
    }

    override fun step(dt: Float) {
        if (turn > 0f) {
            turn -= dt
            if (turn <= 0f) {
                page++
                for (i in counted.indices) counted[i] = false
            }
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                page = 0
                for (i in counted.indices) counted[i] = false
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || turn > 0f || celebrate > 0f) return true
        val k = count()
        val rad = itemRadius(k)
        for (i in 0 until k) {
            val dx = itemX(i, k) - e.x
            val dy = itemY(i, k) - e.y
            if (!counted[i] && sqrt(dx * dx + dy * dy) < rad * 1.4f) {
                counted[i] = true
                Sounds.play(context, Snd.POP)
                var all = true
                for (n in 0 until k) if (!counted[n]) all = false
                if (all) {
                    if (page == pages - 1) {
                        celebrate = 2.4f
                        onRound?.invoke()
                    } else {
                        turn = 0.9f
                        Cheer.correct(context)
                    }
                }
                break
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)
        val k = count().coerceAtMost(pages)

        // the page of the book
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(40, 0, 0, 0)
        helperRect.set(pageLeft() + 4f * d, pageTop() + 6f * d, pageRight() + 4f * d, pageBottom() + 8f * d)
        canvas.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
        paint.color = Color.parseColor("#FFFDF7")
        helperRect.set(pageLeft(), pageTop(), pageRight(), pageBottom())
        canvas.drawRoundRect(helperRect, 22f * d, 22f * d, paint)

        // one dot for each thing: gold when it has been counted
        val gap = 26f * d
        val x0 = w / 2f - (k - 1) * gap / 2f
        for (i in 0 until k) {
            paint.color = if (counted[i]) Color.parseColor("#FFC93C") else Color.parseColor("#DDD6F3")
            canvas.drawCircle(x0 + i * gap, pageTop() + 30f * d, 9f * d, paint)
        }

        val rad = itemRadius(k)
        for (i in 0 until k) {
            val bob = if (counted[i]) 0f else sin(clock * 2.4f + i) * 3f * d
            val pop = if (counted[i]) 1.15f else 1f
            drawBookItem(canvas, paint, bookKind, itemX(i, k), itemY(i, k) + bob, rad * pop)
            if (counted[i]) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.color = Color.parseColor("#FFC93C")
                canvas.drawCircle(itemX(i, k), itemY(i, k), rad * 1.4f, paint)
                paint.style = Paint.Style.FILL
            }
        }

        val gy = h - 92f * d
        val happy = celebrate > 0f || turn > 0f
        drawCuteGhost(canvas, paint, w / 2f, gy, 30f * d, clock, if (happy) 1f else 0f)
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, gy, clock, d)
    }
}

// ============================================================ game 5: the doctor (hospital)

/** A sick little ghost: the child gives it the thermometer, the medicine and a heart, in that order. */
private class DoctorView(context: Context) : GameView(context) {

    private var step = 0
    private val order = intArrayOf(0, 1, 2)
    private val used = BooleanArray(3)
    private var patient = 0
    private var anim = 0f
    private var shake = 0f
    private var celebrate = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
    }

    /** The care that is needed now (-1 once all three are done). */
    private fun current(): Int = if (step < 3) order[step] else -1

    private fun applyPatient() {
        val o = PATIENT_ORDERS[patient % PATIENT_ORDERS.size]
        for (i in 0 until 3) {
            order[i] = o[i]
            used[i] = false
        }
    }

    private fun toolX(i: Int): Float = width * (2 * i + 1) / 6f
    private fun toolY(): Float = height * 0.80f
    private fun toolR(): Float = min(width / 6f * 0.8f, 46f * d)

    override fun step(dt: Float) {
        if (shake > 0f) shake = max(0f, shake - dt)
        if (anim > 0f) {
            anim -= dt
            if (anim <= 0f) {
                used[order[step]] = true
                step++
                if (step >= 3) {
                    celebrate = 2.4f
                    onRound?.invoke()
                }
            }
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                step = 0
                patient++
                applyPatient()
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || anim > 0f || celebrate > 0f) return true
        for (i in 0 until 3) {
            val dx = toolX(i) - e.x
            val dy = toolY() - e.y
            if (sqrt(dx * dx + dy * dy) < toolR() * 1.2f) {
                if (i == current()) {
                    anim = 1.0f
                    Sounds.play(context, Snd.POP)
                } else {
                    shake = 0.4f
                }
                break
            }
        }
        return true
    }

    private fun drawTool(c: Canvas, kind: Int, cx: Float, cy: Float, s: Float) {
        when (kind) {
            0 -> { // a thermometer
                helperRect.set(cx - s * 0.09f, cy - s * 0.5f, cx + s * 0.09f, cy + s * 0.2f)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#F1F1F7")
                c.drawRoundRect(helperRect, s * 0.09f, s * 0.09f, paint)
                paint.color = Color.parseColor("#E5484D")
                c.drawCircle(cx, cy + s * 0.32f, s * 0.2f, paint)
                helperRect.set(cx - s * 0.04f, cy - s * 0.05f, cx + s * 0.04f, cy + s * 0.3f)
                c.drawRect(helperRect, paint)
            }
            1 -> { // a medicine bottle
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#4DA3FF")
                helperRect.set(cx - s * 0.25f, cy - s * 0.2f, cx + s * 0.25f, cy + s * 0.5f)
                c.drawRoundRect(helperRect, s * 0.08f, s * 0.08f, paint)
                paint.color = Color.parseColor("#B8C2CC")
                helperRect.set(cx - s * 0.14f, cy - s * 0.46f, cx + s * 0.14f, cy - s * 0.2f)
                c.drawRoundRect(helperRect, s * 0.05f, s * 0.05f, paint)
                paint.color = Color.WHITE
                helperRect.set(cx - s * 0.17f, cy + s * 0.02f, cx + s * 0.17f, cy + s * 0.3f)
                c.drawRoundRect(helperRect, s * 0.04f, s * 0.04f, paint)
            }
            else -> { // a heart
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FF5C8A")
                c.drawCircle(cx - s * 0.2f, cy - s * 0.1f, s * 0.26f, paint)
                c.drawCircle(cx + s * 0.2f, cy - s * 0.1f, s * 0.26f, paint)
                helperPath.reset()
                helperPath.moveTo(cx - s * 0.44f, cy - s * 0.02f)
                helperPath.lineTo(cx + s * 0.44f, cy - s * 0.02f)
                helperPath.lineTo(cx, cy + s * 0.5f)
                helperPath.close()
                c.drawPath(helperPath, paint)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)

        // three dots: how many cares are done
        val gap = 26f * d
        for (i in 0 until 3) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < step || celebrate > 0f) Color.parseColor("#FFC93C") else Color.parseColor("#DDD6F3")
            canvas.drawCircle(w / 2f + (i - 1) * gap, 70f * d, 9f * d, paint)
        }

        val current = current()
        // the ghost: pale and sad while it is sick (a different colour for each patient), white and smiling once cured
        val cured = celebrate > 0f
        val gx = w / 2f
        val gy = h * 0.34f
        drawCuteGhost(
            canvas, paint, gx, gy, 66f * d, clock, if (cured) 1f else 0f,
            if (cured) Color.parseColor("#F7F4FF") else PATIENT_COLORS[patient % PATIENT_COLORS.size], !cured
        )
        if (cured) drawCelebration(canvas, paint, gx, gy, clock, d)

        // the tool that is being used right now, next to the ghost
        if (anim > 0f && current >= 0) {
            val k = 1f - anim
            drawTool(canvas, current, gx + 78f * d + sin(clock * 12f) * 3f * d, gy - 10f * d - k * 14f * d, 56f * d)
        }

        // the three tools: the one that comes next breathes gently
        for (i in 0 until 3) {
            val x = toolX(i) + (if (shake > 0f && i != current) sin(shake * 60f) * 6f * d else 0f)
            val pulse = if (i == current && celebrate <= 0f) 1f + 0.07f * sin(clock * 4f) else 1f
            val r = toolR() * pulse
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(34, 0, 0, 0)
            canvas.drawCircle(x + 3f * d, toolY() + 5f * d, r, paint)
            paint.color = if (used[i]) Color.parseColor("#D9F5E3") else Color.WHITE
            canvas.drawCircle(x, toolY(), r, paint)
            if (i == current && celebrate <= 0f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.color = Color.parseColor("#FFC93C")
                canvas.drawCircle(x, toolY(), r, paint)
            }
            drawTool(canvas, i, x, toolY(), r * 1.1f)
        }
    }
}

// ============================================================ game 6: the classroom (school)

/**
 * The teacher draws a shape on the blackboard. Each pupil holds a card with a shape; the child touches the
 * pupil who holds the same shape. Five right answers finish the lesson. The class grows from two to four pupils.
 */
private class ClassroomView(context: Context) : GameView(context) {

    private class Pupil(val shape: Int, val body: Int) {
        var cheer = 0f
        var shake = 0f
    }

    private val pupils = ArrayList<Pupil>()
    private val bodies = intArrayOf(
        Color.parseColor("#FFD6E8"), Color.parseColor("#D6ECFF"), Color.parseColor("#DFF5D0"), Color.parseColor("#FFF0C2")
    )
    private var target = 0
    private var lastTarget = -1
    private var correct = 0
    private val goal = 5
    private var stage = MiniGames.classStage(context)
    private var celebrate = 0f
    private var nextIn = 0f
    private var teacherJoy = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && pupils.isEmpty()) deal()
    }

    /** New cards for the pupils and a new shape on the board. */
    private fun deal() {
        val n = 2 + stage
        val all = mutableListOf(0, 1, 2, 3)
        all.shuffle()
        pupils.clear()
        for (i in 0 until n) pupils.add(Pupil(all[i], bodies[i]))
        var t = all[Random.nextInt(n)]
        if (t == lastTarget) t = all[(all.indexOf(t) + 1) % n]
        target = t
        lastTarget = t
    }

    private fun pupilX(i: Int): Float = width * (2 * i + 1) / (2f * pupils.size)
    private fun pupilR(): Float = min(width / (pupils.size * 2.7f), 40f * d)
    private fun pupilY(): Float = height * 0.62f

    override fun step(dt: Float) {
        if (pupils.isEmpty()) return
        if (teacherJoy > 0f) teacherJoy = max(0f, teacherJoy - dt)
        for (p in pupils) {
            if (p.cheer > 0f) p.cheer = max(0f, p.cheer - dt)
            if (p.shake > 0f) p.shake = max(0f, p.shake - dt)
        }
        if (nextIn > 0f) {
            nextIn -= dt
            if (nextIn <= 0f) deal()
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                correct = 0
                stage = MiniGames.classStage(context)
                deal()
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || nextIn > 0f || celebrate > 0f || pupils.isEmpty()) return true
        for (i in pupils.indices) {
            val dx = pupilX(i) - e.x
            val dy = pupilY() - e.y
            if (sqrt(dx * dx + dy * dy) < pupilR() * 1.5f) {
                answer(i)
                break
            }
        }
        return true
    }

    private fun answer(i: Int) {
        val p = pupils[i]
        if (p.shape == target) {
            p.cheer = 1.2f
            teacherJoy = 1.2f
            correct++
            Sounds.play(context, Snd.POP)
            if (correct < goal) Cheer.correct(context)
            if (correct >= goal) {
                celebrate = 2.6f
                onRound?.invoke()
                MiniGames.setClassStage(context, (stage + 1) % MiniGames.CLASS_STAGES)
            } else {
                nextIn = 1.3f
            }
        } else {
            p.shake = 0.5f
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (pupils.isEmpty()) return
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#FFF3D6")
        canvas.drawRect(0f, 0f, w, h * 0.74f, paint)
        paint.color = Color.parseColor("#D9A86C")
        canvas.drawRect(0f, h * 0.74f, w, h, paint)
        paint.color = Color.parseColor("#C48F55")
        canvas.drawRect(0f, h * 0.74f, w, h * 0.74f + 5f * d, paint)

        // the blackboard, with the shape the teacher drew
        rrect(canvas, w * 0.28f, h * 0.05f, w * 0.94f, h * 0.29f, 10f * d, Color.parseColor("#9A6B3F"))
        rrect(canvas, w * 0.28f + 6f * d, h * 0.05f + 6f * d, w * 0.94f - 6f * d, h * 0.29f - 6f * d, 6f * d, Color.parseColor("#2F6B55"))
        rrect(canvas, w * 0.3f, h * 0.29f - 2f * d, w * 0.92f, h * 0.29f + 4f * d, 2f * d, Color.parseColor("#B5803F"))
        val bx = w * 0.61f
        val by = h * 0.17f
        drawShape(canvas, paint, target, bx, by, min(h * 0.07f, 44f * d), PALETTE[target], false, d)

        // the lesson's progress: a dot for each right answer
        val gap = 24f * d
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < correct) Color.parseColor("#FFC93C") else Color.parseColor("#D9CBA8")
            canvas.drawCircle(w / 2f + (i - (goal - 1) / 2f) * gap, h * 0.345f, 8f * d, paint)
        }

        // the teacher, beside the board, pointing at it
        val tr = 32f * d
        val tx = w * 0.13f
        val tBase = h * 0.19f
        val joy = if (teacherJoy > 0f || celebrate > 0f) 1f else 0f
        drawCuteGhost(canvas, paint, tx, tBase, tr, clock, joy)
        val tcy = tBase + sin(clock * 2.2f) * tr * 0.05f - joy * abs(sin(clock * 7f)) * tr * 0.5f
        val dark = Color.parseColor("#2B2540")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = tr * 0.06f
        paint.color = dark
        canvas.drawCircle(tx - tr * 0.35f, tcy - tr * 0.05f, tr * 0.2f, paint)
        canvas.drawCircle(tx + tr * 0.35f, tcy - tr * 0.05f, tr * 0.2f, paint)
        canvas.drawLine(tx - tr * 0.15f, tcy - tr * 0.05f, tx + tr * 0.15f, tcy - tr * 0.05f, paint)
        paint.color = Color.parseColor("#8A5A2B")
        paint.strokeWidth = 3f * d
        canvas.drawLine(tx + tr * 0.9f, tcy + tr * 0.3f, tx + tr * 2.2f + sin(clock * 5f) * 3f * d, tcy - tr * 0.6f, paint)
        paint.style = Paint.Style.FILL
        helperPath.reset()
        helperPath.moveTo(tx - tr * 0.95f, tcy - tr * 0.9f)
        helperPath.lineTo(tx, tcy - tr * 1.2f)
        helperPath.lineTo(tx + tr * 0.95f, tcy - tr * 0.9f)
        helperPath.lineTo(tx, tcy - tr * 0.65f)
        helperPath.close()
        paint.color = dark
        canvas.drawPath(helperPath, paint)
        paint.color = Color.parseColor("#FFC93C")
        canvas.drawCircle(tx + tr * 0.95f, tcy - tr * 0.55f, tr * 0.07f, paint)

        // the pupils, each at a desk holding a card with a shape
        val r = pupilR()
        for ((i, p) in pupils.withIndex()) {
            val x = pupilX(i) + sin(p.shake * 50f) * 5f * d * (if (p.shake > 0f) 1f else 0f)
            val y = pupilY()
            val happy = p.cheer > 0f || celebrate > 0f
            drawCuteGhost(canvas, paint, x, y, r, clock + i * 1.3f, if (happy) 1f else 0f, p.body, p.shake > 0f)
            rrect(canvas, x - r * 0.5f, y + r * 0.5f, x + r * 0.5f, y + r * 1.05f, r * 0.08f, Color.WHITE)
            drawShape(canvas, paint, p.shape, x, y + r * 0.78f, r * 0.2f, PALETTE[p.shape], false, d)
            rrect(canvas, x - r * 1.05f, y + r * 1.12f, x + r * 1.05f, y + r * 1.85f, r * 0.12f, Color.parseColor("#B5703A"))
            rrect(canvas, x - r * 1.05f, y + r * 1.12f, x + r * 1.05f, y + r * 1.25f, r * 0.08f, Color.parseColor("#D88C4A"))
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, h * 0.45f, clock, d)
    }

    private fun rrect(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        helperRect.set(l, t, r, b)
        c.drawRoundRect(helperRect, rad, rad, paint)
    }
}

// ============================================================ more drawings

private val ballClip = Path()

internal fun drawButterfly(c: Canvas, p: Paint, x: Float, y: Float, s: Float, color: Int, flap: Float) {
    val w = abs(sin(flap)) * s * 0.9f + s * 0.12f
    p.style = Paint.Style.FILL
    p.color = color
    helperRect.set(x - w, y - s * 0.8f, x - 0.05f * s, y + s * 0.1f)
    c.drawOval(helperRect, p)
    helperRect.set(x + 0.05f * s, y - s * 0.8f, x + w, y + s * 0.1f)
    c.drawOval(helperRect, p)
    helperRect.set(x - w * 0.8f, y - s * 0.05f, x - 0.05f * s, y + s * 0.7f)
    c.drawOval(helperRect, p)
    helperRect.set(x + 0.05f * s, y - s * 0.05f, x + w * 0.8f, y + s * 0.7f)
    c.drawOval(helperRect, p)
    p.color = Color.argb(150, 255, 255, 255)
    c.drawCircle(x - w * 0.5f, y - s * 0.35f, s * 0.12f, p)
    c.drawCircle(x + w * 0.5f, y - s * 0.35f, s * 0.12f, p)
    p.color = Color.parseColor("#2B2540")
    helperRect.set(x - s * 0.06f, y - s * 0.55f, x + s * 0.06f, y + s * 0.55f)
    c.drawRoundRect(helperRect, s * 0.06f, s * 0.06f, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = s * 0.04f
    p.strokeCap = Paint.Cap.ROUND
    c.drawLine(x, y - s * 0.55f, x - s * 0.2f, y - s * 0.82f, p)
    c.drawLine(x, y - s * 0.55f, x + s * 0.2f, y - s * 0.82f, p)
    p.style = Paint.Style.FILL
}

/** Four kinds of ball: 0 spotted, 1 beach ball, 2 football, 3 striped. */
internal fun drawBall(c: Canvas, p: Paint, type: Int, cx: Float, cy: Float, r: Float, colorIndex: Int, angle: Float) {
    p.style = Paint.Style.FILL
    when (type) {
        0 -> {
            p.color = PALETTE[colorIndex % 4]
            c.drawCircle(cx, cy, r, p)
            p.color = Color.WHITE
            for (k in 0 until 4) {
                val a = (angle + k * 90f + 45f) * (PI.toFloat() / 180f)
                c.drawCircle(cx + cos(a) * r * 0.55f, cy + sin(a) * r * 0.55f, r * 0.16f, p)
            }
        }
        1 -> {
            helperRect.set(cx - r, cy - r, cx + r, cy + r)
            for (k in 0 until 4) {
                p.color = PALETTE[(k + colorIndex) % 4]
                c.drawArc(helperRect, angle + k * 90f, 90f, true, p)
            }
            p.color = Color.WHITE
            c.drawCircle(cx, cy, r * 0.16f, p)
        }
        2 -> {
            p.color = Color.WHITE
            c.drawCircle(cx, cy, r, p)
            p.color = Color.parseColor("#2B2540")
            helperPath.reset()
            for (k in 0 until 5) {
                val a = (angle - 90f + k * 72f) * (PI.toFloat() / 180f)
                val x = cx + cos(a) * r * 0.38f
                val y = cy + sin(a) * r * 0.38f
                if (k == 0) helperPath.moveTo(x, y) else helperPath.lineTo(x, y)
            }
            helperPath.close()
            c.drawPath(helperPath, p)
            for (k in 0 until 5) {
                val a = (angle - 90f + k * 72f) * (PI.toFloat() / 180f)
                c.drawCircle(cx + cos(a) * r * 0.82f, cy + sin(a) * r * 0.82f, r * 0.1f, p)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = r * 0.06f
            p.color = Color.parseColor("#B8B0D8")
            c.drawCircle(cx, cy, r, p)
            p.style = Paint.Style.FILL
        }
        else -> {
            p.color = PALETTE[colorIndex % 4]
            c.drawCircle(cx, cy, r, p)
            ballClip.reset()
            ballClip.addCircle(cx, cy, r, Path.Direction.CW)
            c.save()
            c.clipPath(ballClip)
            c.rotate(angle, cx, cy)
            p.color = Color.WHITE
            helperRect.set(cx - r, cy - r * 0.45f, cx + r, cy - r * 0.15f)
            c.drawRect(helperRect, p)
            helperRect.set(cx - r, cy + r * 0.15f, cx + r, cy + r * 0.45f)
            c.drawRect(helperRect, p)
            c.restore()
        }
    }
    p.color = Color.argb(120, 255, 255, 255)
    c.drawCircle(cx - r * 0.4f, cy - r * 0.4f, r * 0.14f, p)
}

/** A picture for the twins game: 0 to 3 are the book things, 4 to 7 are the shapes. */
private fun drawPicture(c: Canvas, p: Paint, kind: Int, x: Float, y: Float, r: Float, d: Float) {
    if (kind < 4) drawBookItem(c, p, kind, x, y, r) else drawShape(c, p, kind - 4, x, y, r, PALETTE[kind - 4], false, d)
}

// ============================================================ game 7: the ghost's bubbles

/** The ghost blows bubbles into the air and the child pops them. Now and then a golden one with a star comes. */
private class GhostBubblesView(context: Context) : GameView(context) {

    private class GBubble(
        var x: Float, var y: Float, val r: Float, val vx: Float, val vy: Float,
        val color: Int, val golden: Boolean, val phase: Float
    )

    private class GBurst(val x: Float, val y: Float, val color: Int) {
        var t = 0f
    }

    private val bubbles = ArrayList<GBubble>()
    private val bursts = ArrayList<GBurst>()
    private var spawnT = 0.6f
    private var blow = 0f
    private var popped = 0
    private val goal = 8
    private var celebrate = 0f
    private var sinceGolden = 0
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
    }

    private fun gx(): Float = width / 2f
    private fun gy(): Float = height * 0.80f
    private fun gr(): Float = 38f * d
    private fun shownX(b: GBubble): Float = b.x + sin(clock * 1.6f + b.phase) * 8f * d

    override fun step(dt: Float) {
        val w = width.toFloat()
        if (w <= 0f) return
        if (blow > 0f) blow = max(0f, blow - dt)
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) popped = 0
        } else {
            spawnT -= dt
            if (spawnT <= 0f && bubbles.size < 6) {
                spawnT = 1.0f + Random.nextFloat() * 0.5f
                blow = 0.45f
                sinceGolden++
                val golden = sinceGolden >= 5 && Random.nextFloat() < 0.5f
                if (golden) sinceGolden = 0
                val radius = if (golden) 38f * d else (30f + Random.nextFloat() * 14f) * d
                val color = if (golden) Color.parseColor("#FFC93C") else PALETTE[Random.nextInt(PALETTE.size)]
                bubbles.add(
                    GBubble(
                        gx() + (Random.nextFloat() - 0.5f) * 20f * d, gy() - gr() * 0.5f, radius,
                        (Random.nextFloat() - 0.5f) * 70f * d, -(55f + Random.nextFloat() * 35f) * d,
                        color, golden, Random.nextFloat() * 6.28f
                    )
                )
            }
        }
        for (b in bubbles) {
            b.x += b.vx * dt
            b.y += b.vy * dt
        }
        bubbles.removeAll { it.y < -it.r || it.x < -it.r || it.x > w + it.r }
        for (u in bursts) u.t += dt
        bursts.removeAll { it.t > 0.5f }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val a = e.actionMasked
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            val i = e.actionIndex
            popAt(e.getX(i), e.getY(i))
        }
        return true
    }

    private fun popAt(x: Float, y: Float) {
        if (celebrate > 0f) return
        var best: GBubble? = null
        var bestDist = Float.MAX_VALUE
        for (b in bubbles) {
            val dx = shownX(b) - x
            val dy = b.y - y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < b.r * 1.3f && dist < bestDist) {
                best = b
                bestDist = dist
            }
        }
        val hit = best ?: return
        bubbles.remove(hit)
        bursts.add(GBurst(shownX(hit), hit.y, hit.color))
        Sounds.play(context, Snd.POP)
        if (hit.golden) {
            Sounds.play(context, Snd.SPARKLE, true)
            onStar?.invoke()
        }
        popped++
        if (popped >= goal) {
            for (o in bubbles) bursts.add(GBurst(shownX(o), o.y, o.color))
            bubbles.clear()
            celebrate = 2.2f
            onRound?.invoke()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        paintBackground(canvas, bg)
        val gap = 26f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < popped) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(x0 + i * gap, 70f * d, 9f * d, paint)
        }
        for (b in bubbles) {
            val x = shownX(b)
            paint.style = Paint.Style.FILL
            paint.color = withAlpha(b.color, if (b.golden) 150 else 110)
            canvas.drawCircle(x, b.y, b.r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * d
            paint.color = withAlpha(b.color, 235)
            canvas.drawCircle(x, b.y, b.r, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(190, 255, 255, 255)
            canvas.drawCircle(x - b.r * 0.35f, b.y - b.r * 0.35f, b.r * 0.18f, paint)
            if (b.golden) drawShape(canvas, paint, 3, x, b.y, b.r * 0.5f, Color.parseColor("#FF8A2B"), false, d)
        }
        for (u in bursts) {
            val k = u.t / 0.5f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * d
            paint.color = withAlpha(u.color, ((1f - k) * 255f).toInt())
            canvas.drawCircle(u.x, u.y, 20f * d + k * 50f * d, paint)
            paint.style = Paint.Style.FILL
            for (n in 0 until 6) {
                val a = n * 1.047f
                canvas.drawCircle(u.x + cos(a) * (24f + 46f * k) * d, u.y + sin(a) * (24f + 46f * k) * d, 4f * d, paint)
            }
        }
        drawCuteGhost(canvas, paint, gx(), gy(), gr(), clock, if (celebrate > 0f) 1f else 0f)
        if (blow > 0f) {
            // the mouth is a round "o" while the ghost blows
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#F7F4FF")
            canvas.drawCircle(gx(), gy() + gr() * 0.27f, gr() * 0.3f, paint)
            paint.color = Color.parseColor("#2B2540")
            canvas.drawCircle(gx(), gy() + gr() * 0.3f, gr() * 0.13f, paint)
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, gx(), gy(), clock, d)
    }
}

// ============================================================ game 8: catch the butterfly

/** Butterflies fly around the ghost. The child touches one: the ghost jumps for joy, holds it a moment, then lets it go. */
private class ButterflyView(context: Context) : GameView(context) {

    private class Fly(val radius: Float, val speed: Float, var angle: Float, val color: Int, val phase: Float, val ky: Float) {
        var held = 0f
        var rel = 1f
    }

    private val flies = ArrayList<Fly>()
    private var stage = MiniGames.butterflyStage(context)
    private var caught = 0
    private val goal = 5
    private var celebrate = 0f
    private var joy = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (flies.isEmpty() && w > 0) setup()
    }

    private fun setup() {
        flies.clear()
        val n = 2 + stage
        for (i in 0 until n) {
            val dir = if (i % 2 == 0) 1f else -1f
            flies.add(
                Fly(
                    min((90f + 34f * i) * d, width * 0.42f), (0.5f + 0.18f * stage + 0.08f * i) * dir,
                    i * 2.1f, PALETTE[i % 4], i * 1.7f, 0.7f + 0.1f * i
                )
            )
        }
    }

    private fun cx(): Float = width / 2f
    private fun cy(): Float = height * 0.46f
    private fun gr(): Float = 36f * d

    private fun handX(): Float = cx() + gr() * 1.05f
    private fun handY(): Float = cy() - gr() * 0.2f

    private fun posX(f: Fly): Float {
        val ox = cx() + cos(f.angle) * f.radius
        if (f.held > 0f) return handX() + sin(clock * 12f + f.phase) * 4f * d
        val k = f.rel.coerceIn(0f, 1f)
        return handX() + (ox - handX()) * k
    }

    private fun posY(f: Fly): Float {
        val oy = cy() + sin(f.angle * 1.3f + f.phase) * f.radius * f.ky + sin(clock * 3f + f.phase) * 8f * d
        if (f.held > 0f) return handY() + sin(clock * 9f + f.phase) * 3f * d
        val k = f.rel.coerceIn(0f, 1f)
        return handY() + (oy - handY()) * k
    }

    override fun step(dt: Float) {
        if (flies.isEmpty()) return
        if (joy > 0f) joy = max(0f, joy - dt)
        for (f in flies) {
            if (f.held > 0f) {
                f.held -= dt
                if (f.held <= 0f) f.rel = 0f
            } else {
                f.angle += f.speed * dt
                if (f.rel < 1f) f.rel = min(1f, f.rel + dt / 0.9f)
            }
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                caught = 0
                stage = MiniGames.butterflyStage(context)
                setup()
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || celebrate > 0f) return true
        for (f in flies) {
            if (f.held > 0f || f.rel < 1f) continue
            val dx = posX(f) - e.x
            val dy = posY(f) - e.y
            if (sqrt(dx * dx + dy * dy) < 48f * d) {
                f.held = 1.0f
                joy = 1.2f
                caught++
                Sounds.play(context, Snd.POP)
                if (caught >= goal) {
                    celebrate = 2.4f
                    onRound?.invoke()
                    MiniGames.setButterflyStage(context, (stage + 1) % MiniGames.BUTTERFLY_STAGES)
                }
                break
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        paintBackground(canvas, bg)
        val gap = 26f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < caught) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(x0 + i * gap, 70f * d, 9f * d, paint)
        }
        drawCuteGhost(canvas, paint, cx(), cy(), gr(), clock, if (joy > 0f || celebrate > 0f) 1f else 0f)
        for (f in flies) {
            drawButterfly(canvas, paint, posX(f), posY(f), 24f * d, f.color, clock * 14f + f.phase)
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, cx(), cy(), clock, d)
    }
}

// ============================================================ game 9: pass the ball

/** The ghost rolls a ball to the child, who drags it back up to the ghost. The ball changes every round. */
private class BallView(context: Context) : GameView(context) {

    private var phase = 0 // 0 rolling to the child, 1 waiting, 2 dragged, 3 flying back, 4 the ghost has it
    private var t = 0f
    private var bx = 0f
    private var by = 0f
    private var offX = 0f
    private var offY = 0f
    private var angle = 0f
    private var type = 0
    private var colorIndex = 0
    private var returns = 0
    private val goal = 5
    private var celebrate = 0f
    private var joy = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (w > 0 && h > 0 && t == 0f && phase == 0) startRoll()
    }

    private fun gx(): Float = width / 2f
    private fun gy(): Float = height * 0.20f
    private fun gr(): Float = 38f * d
    private fun ballR(): Float = 40f * d
    private fun restX(): Float = width / 2f
    private fun restY(): Float = height * 0.70f

    private fun startRoll() {
        phase = 0
        t = 0.0001f
        bx = gx()
        by = gy() + gr()
    }

    private fun nextBall() {
        type = (type + 1) % 4
        colorIndex = Random.nextInt(4)
    }

    override fun step(dt: Float) {
        if (width <= 0) return
        if (joy > 0f) joy = max(0f, joy - dt)
        when (phase) {
            0 -> {
                t += dt / 1.8f
                val k = 1f - (1f - min(t, 1f)) * (1f - min(t, 1f))
                bx = gx()
                by = gy() + gr() + (restY() - gy() - gr()) * k
                angle = k * 720f
                if (t >= 1f) {
                    phase = 1
                    t = 0f
                }
            }
            1 -> {
                bx += (restX() - bx) * min(1f, dt * 8f)
                by += (restY() - by) * min(1f, dt * 8f)
            }
            3 -> {
                t += dt / 0.35f
                val k = min(t, 1f)
                bx += (gx() - bx) * min(1f, dt * 10f)
                by += (gy() + gr() * 0.4f - by) * min(1f, dt * 10f)
                angle += 900f * dt
                if (k >= 1f) {
                    phase = 4
                    t = 0f
                    joy = 1.1f
                    returns++
                    Sounds.play(context, Snd.POP)
                    if (returns >= goal) {
                        celebrate = 2.4f
                        onRound?.invoke()
                    }
                }
            }
            4 -> {
                t += dt
                if (celebrate > 0f) {
                    celebrate -= dt
                    if (celebrate <= 0f) {
                        returns = 0
                        nextBall()
                        startRoll()
                    }
                } else if (t > 1.0f) {
                    nextBall()
                    startRoll()
                }
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (phase == 1) {
                    val dx = bx - e.x
                    val dy = by - e.y
                    if (sqrt(dx * dx + dy * dy) < ballR() * 1.7f) {
                        phase = 2
                        offX = dx
                        offY = dy
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (phase == 2) {
                    bx = e.x + offX
                    by = e.y + offY
                    angle += 6f
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (phase == 2) {
                    val dx = bx - gx()
                    val dy = by - gy()
                    if (sqrt(dx * dx + dy * dy) < gr() + ballR() * 1.6f || by < height * 0.36f) {
                        phase = 3
                        t = 0f
                    } else {
                        phase = 1
                    }
                }
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        paintBackground(canvas, bg)
        val gap = 26f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < returns) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(x0 + i * gap, 70f * d + gr() * 2.6f, 9f * d, paint)
        }
        drawCuteGhost(canvas, paint, gx(), gy(), gr(), clock, if (joy > 0f || celebrate > 0f) 1f else 0f)

        // little arrows that rise toward the ghost while the ball waits for the child
        if (phase == 1) {
            for (k in 0 until 3) {
                val ph = (clock * 1.2f + k * 0.33f) % 1f
                val y = restY() - ballR() * 1.5f - ph * 90f * d
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = withAlpha(Color.parseColor("#7C5CFF"), ((1f - ph) * 200f).toInt())
                canvas.drawLine(restX() - 14f * d, y + 8f * d, restX(), y - 4f * d, paint)
                canvas.drawLine(restX() + 14f * d, y + 8f * d, restX(), y - 4f * d, paint)
            }
        }
        val pulse = if (phase == 1) 1f + 0.05f * sin(clock * 4f) else if (phase == 2) 1.12f else 1f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(34, 0, 0, 0)
        helperRect.set(bx - ballR() * 0.9f, by + ballR() * 0.85f, bx + ballR() * 0.9f, by + ballR() * 1.1f)
        canvas.drawOval(helperRect, paint)
        drawBall(canvas, paint, type, bx, by, ballR() * pulse, colorIndex, angle)
        if (celebrate > 0f) drawCelebration(canvas, paint, gx(), gy(), clock, d)
    }
}

// ============================================================ game 10: where is the right shape?

/** The ghost thinks of a shape (the first one is a circle); the child picks it among three. */
private class WhichShapeView(context: Context) : GameView(context) {

    private val options = IntArray(3)
    private val shake = FloatArray(3)
    private var target = 0
    private var correct = 0
    private val goal = 5
    private var nextIn = 0f
    private var joy = 0f
    private var sadT = 0f
    private var celebrate = 0f
    private var first = true
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (w > 0 && first) {
            first = false
            deal(0)
        }
    }

    /** A new question; [wanted] is the shape asked for, or -1 for a random one different from the last. */
    private fun deal(wanted: Int) {
        val all = mutableListOf(0, 1, 2, 3)
        all.shuffle()
        var t = if (wanted >= 0) wanted else all[0]
        if (wanted < 0 && t == target) t = all[1]
        target = t
        val others = ArrayList<Int>()
        for (s in 0 until 4) if (s != t) others.add(s)
        others.shuffle()
        val list = mutableListOf(t, others[0], others[1])
        list.shuffle()
        for (i in 0 until 3) {
            options[i] = list[i]
            shake[i] = 0f
        }
    }

    private fun cardSize(): Float = min(width * 0.27f, 104f * d)
    private fun cardX(i: Int): Float = width * (2 * i + 1) / 6f
    private fun cardY(): Float = height * 0.64f

    override fun step(dt: Float) {
        if (joy > 0f) joy = max(0f, joy - dt)
        if (sadT > 0f) sadT = max(0f, sadT - dt)
        for (i in 0 until 3) if (shake[i] > 0f) shake[i] = max(0f, shake[i] - dt)
        if (nextIn > 0f) {
            nextIn -= dt
            if (nextIn <= 0f) deal(-1)
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                correct = 0
                deal(0)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || nextIn > 0f || celebrate > 0f) return true
        val half = cardSize() / 2f
        for (i in 0 until 3) {
            if (abs(e.x - cardX(i)) < half && abs(e.y - cardY()) < half) {
                if (options[i] == target) {
                    joy = 1.3f
                    correct++
                    Sounds.play(context, Snd.POP)
                    if (correct < goal) Cheer.correct(context)
                    if (correct >= goal) {
                        celebrate = 2.4f
                        onRound?.invoke()
                    } else {
                        nextIn = 1.4f
                    }
                } else {
                    shake[i] = 0.5f
                    sadT = 0.6f
                }
                break
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)
        val gap = 24f * d
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < correct) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(w / 2f + (i - (goal - 1) / 2f) * gap, 64f * d, 8f * d, paint)
        }

        // the ghost and its thought: the shape it wants
        val happy = joy > 0f || celebrate > 0f
        drawCuteGhost(canvas, paint, w * 0.27f, h * 0.27f, 40f * d, clock, if (happy) 1f else 0f, Color.parseColor("#F7F4FF"), sadT > 0f)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(w * 0.46f, h * 0.30f, 6f * d, paint)
        canvas.drawCircle(w * 0.52f, h * 0.27f, 9f * d, paint)
        canvas.drawCircle(w * 0.70f, h * 0.21f, 58f * d, paint)
        drawShape(canvas, paint, target, w * 0.70f, h * 0.21f, 32f * d, PALETTE[target], false, d)

        // three cards to choose from
        for (i in 0 until 3) {
            val x = cardX(i) + sin(shake[i] * 50f) * 6f * d * (if (shake[i] > 0f) 1f else 0f)
            val s = cardSize()
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(34, 0, 0, 0)
            helperRect.set(x - s / 2f + 3f * d, cardY() - s / 2f + 6f * d, x + s / 2f + 3f * d, cardY() + s / 2f + 6f * d)
            canvas.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
            paint.color = Color.WHITE
            helperRect.set(x - s / 2f, cardY() - s / 2f, x + s / 2f, cardY() + s / 2f)
            canvas.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
            drawShape(canvas, paint, options[i], x, cardY(), s * 0.32f, PALETTE[options[i]], false, d)
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, h * 0.45f, clock, d)
    }
}

// ============================================================ game 11: find the twin

/**
 * A few pictures lie on the table and the child looks for the identical ones: touch one, then its twin.
 * It begins with one pair among three pictures and grows to three pairs.
 */
private class TwinsView(context: Context) : GameView(context) {

    private class Card(val kind: Int) {
        var matched = false
        var sel = false
        var shake = 0f
    }

    private val cards = ArrayList<Card>()
    private var stage = MiniGames.twinsStage(context)
    private var first = -1
    private var second = -1
    private var checkT = 0f
    private var pairsLeft = 0
    private var celebrate = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (cards.isEmpty() && w > 0) deal()
    }

    private fun deal() {
        val pairs = intArrayOf(1, 2, 2, 3)[stage]
        val odds = intArrayOf(1, 0, 1, 0)[stage]
        val kinds = mutableListOf(0, 1, 2, 3, 4, 5, 6, 7)
        kinds.shuffle()
        cards.clear()
        var n = 0
        for (i in 0 until pairs) {
            cards.add(Card(kinds[n]))
            cards.add(Card(kinds[n]))
            n++
        }
        for (i in 0 until odds) {
            cards.add(Card(kinds[n]))
            n++
        }
        cards.shuffle()
        pairsLeft = pairs
        first = -1
        second = -1
        checkT = 0f
    }

    private fun cols(): Int = if (cards.size <= 3) cards.size else 3
    private fun rowsCount(): Int = (cards.size + cols() - 1) / cols()
    private fun cardSize(): Float = min(min(width / (cols() * 1.3f), 104f * d), height * 0.5f / (rowsCount() * 1.3f))

    private fun cardX(i: Int): Float {
        val row = i / cols()
        val rowItems = if (row < rowsCount() - 1) cols() else cards.size - cols() * (rowsCount() - 1)
        return width * (2 * (i % cols()) + 1) / (2f * rowItems)
    }

    private fun cardY(i: Int): Float = height * 0.20f + cardSize() * 0.65f + (i / cols()) * cardSize() * 1.3f

    override fun step(dt: Float) {
        for (c in cards) if (c.shake > 0f) c.shake = max(0f, c.shake - dt)
        if (checkT > 0f) {
            checkT -= dt
            if (checkT <= 0f) {
                if (first >= 0) cards[first].sel = false
                if (second >= 0) cards[second].sel = false
                first = -1
                second = -1
            }
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                stage = MiniGames.twinsStage(context)
                deal()
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || checkT > 0f || celebrate > 0f) return true
        val half = cardSize() / 2f
        for (i in cards.indices) {
            val c = cards[i]
            if (c.matched || c.sel) continue
            if (abs(e.x - cardX(i)) < half && abs(e.y - cardY(i)) < half) {
                if (first < 0) {
                    first = i
                    c.sel = true
                } else {
                    val f = cards[first]
                    if (f.kind == c.kind) {
                        f.matched = true
                        c.matched = true
                        f.sel = false
                        first = -1
                        pairsLeft--
                        Sounds.play(context, Snd.POP)
                        if (pairsLeft > 0) Cheer.correct(context)
                        if (pairsLeft <= 0) {
                            celebrate = 2.4f
                            onRound?.invoke()
                            MiniGames.setTwinsStage(context, (stage + 1) % MiniGames.TWINS_STAGES)
                        }
                    } else {
                        c.sel = true
                        second = i
                        f.shake = 0.5f
                        c.shake = 0.5f
                        checkT = 0.7f
                    }
                }
                break
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)
        val gap = 22f * d
        for (i in 0 until MiniGames.TWINS_STAGES) {
            paint.style = Paint.Style.FILL
            val filled = if (celebrate > 0f) stage + 1 else stage
            paint.color = if (i < filled) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(w / 2f + (i - (MiniGames.TWINS_STAGES - 1) / 2f) * gap, 52f * d, 6.5f * d, paint)
        }
        val s = cardSize()
        for (i in cards.indices) {
            val c = cards[i]
            val x = cardX(i) + sin(c.shake * 50f) * 6f * d * (if (c.shake > 0f) 1f else 0f)
            val y = cardY(i) - (if (c.sel) 8f * d else 0f)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(34, 0, 0, 0)
            helperRect.set(x - s / 2f + 3f * d, y - s / 2f + 6f * d, x + s / 2f + 3f * d, y + s / 2f + 6f * d)
            canvas.drawRoundRect(helperRect, 20f * d, 20f * d, paint)
            paint.color = if (c.matched) Color.parseColor("#E3F8EA") else Color.WHITE
            helperRect.set(x - s / 2f, y - s / 2f, x + s / 2f, y + s / 2f)
            canvas.drawRoundRect(helperRect, 20f * d, 20f * d, paint)
            if (c.sel || c.matched) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.color = if (c.matched) Color.parseColor("#4CC38A") else Color.parseColor("#FFC93C")
                canvas.drawRoundRect(helperRect, 20f * d, 20f * d, paint)
                paint.style = Paint.Style.FILL
            }
            val bob = if (c.matched) sin(clock * 4f + i) * 3f * d else 0f
            drawPicture(canvas, paint, c.kind, x, y + bob, s * 0.3f, d)
        }
        val happy = celebrate > 0f
        drawCuteGhost(canvas, paint, w / 2f, h - 78f * d, 32f * d, clock, if (happy) 1f else 0f)
        if (happy) drawCelebration(canvas, paint, w / 2f, h - 78f * d, clock, d)
    }
}

// ============================================================ animals (for the animal sounds game)

/** Faces of 0 cat, 1 duck, 2 cow, 3 dog, 4 sheep, drawn in a circle of radius [r]. */
internal fun drawAnimal(c: Canvas, p: Paint, kind: Int, cx: Float, cy: Float, r: Float) {
    val dark = Color.parseColor("#2B2540")
    p.style = Paint.Style.FILL
    when (kind) {
        0 -> { // cat
            p.color = Color.parseColor("#F4A261")
            helperPath.reset()
            helperPath.moveTo(cx - r * 0.9f, cy - r * 0.1f)
            helperPath.lineTo(cx - r * 0.65f, cy - r * 1.1f)
            helperPath.lineTo(cx - r * 0.1f, cy - r * 0.7f)
            helperPath.close()
            c.drawPath(helperPath, p)
            helperPath.reset()
            helperPath.moveTo(cx + r * 0.9f, cy - r * 0.1f)
            helperPath.lineTo(cx + r * 0.65f, cy - r * 1.1f)
            helperPath.lineTo(cx + r * 0.1f, cy - r * 0.7f)
            helperPath.close()
            c.drawPath(helperPath, p)
            c.drawCircle(cx, cy, r * 0.9f, p)
            p.color = Color.WHITE
            c.drawCircle(cx - r * 0.35f, cy - r * 0.1f, r * 0.17f, p)
            c.drawCircle(cx + r * 0.35f, cy - r * 0.1f, r * 0.17f, p)
            p.color = dark
            c.drawCircle(cx - r * 0.35f, cy - r * 0.1f, r * 0.08f, p)
            c.drawCircle(cx + r * 0.35f, cy - r * 0.1f, r * 0.08f, p)
            p.color = Color.parseColor("#FF8FB8")
            helperPath.reset()
            helperPath.moveTo(cx - r * 0.1f, cy + r * 0.12f)
            helperPath.lineTo(cx + r * 0.1f, cy + r * 0.12f)
            helperPath.lineTo(cx, cy + r * 0.26f)
            helperPath.close()
            c.drawPath(helperPath, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = r * 0.04f
            p.strokeCap = Paint.Cap.ROUND
            p.color = dark
            for (k in 0 until 3) {
                val y = cy + r * (0.22f + 0.1f * k)
                c.drawLine(cx - r * 0.3f, y, cx - r * 0.95f, y + (k - 1) * r * 0.1f, p)
                c.drawLine(cx + r * 0.3f, y, cx + r * 0.95f, y + (k - 1) * r * 0.1f, p)
            }
        }
        1 -> { // duck
            p.color = Color.parseColor("#FFD43B")
            c.drawCircle(cx - r * 0.1f, cy + r * 0.25f, r * 0.8f, p)
            c.drawCircle(cx + r * 0.35f, cy - r * 0.5f, r * 0.5f, p)
            p.color = Color.parseColor("#F5B800")
            helperRect.set(cx - r * 0.6f, cy + r * 0.05f, cx + r * 0.1f, cy + r * 0.55f)
            c.drawOval(helperRect, p)
            p.color = Color.parseColor("#FF8A2B")
            helperRect.set(cx + r * 0.7f, cy - r * 0.52f, cx + r * 1.2f, cy - r * 0.28f)
            c.drawOval(helperRect, p)
            p.color = dark
            c.drawCircle(cx + r * 0.5f, cy - r * 0.62f, r * 0.07f, p)
        }
        2 -> { // cow
            p.color = Color.parseColor("#F1E4C8")
            helperPath.reset()
            helperPath.moveTo(cx - r * 0.5f, cy - r * 0.75f)
            helperPath.lineTo(cx - r * 0.35f, cy - r * 1.1f)
            helperPath.lineTo(cx - r * 0.2f, cy - r * 0.8f)
            helperPath.close()
            c.drawPath(helperPath, p)
            helperPath.reset()
            helperPath.moveTo(cx + r * 0.5f, cy - r * 0.75f)
            helperPath.lineTo(cx + r * 0.35f, cy - r * 1.1f)
            helperPath.lineTo(cx + r * 0.2f, cy - r * 0.8f)
            helperPath.close()
            c.drawPath(helperPath, p)
            p.color = Color.parseColor("#C98E78")
            helperRect.set(cx - r * 1.15f, cy - r * 0.6f, cx - r * 0.6f, cy - r * 0.2f)
            c.drawOval(helperRect, p)
            helperRect.set(cx + r * 0.6f, cy - r * 0.6f, cx + r * 1.15f, cy - r * 0.2f)
            c.drawOval(helperRect, p)
            p.color = Color.WHITE
            helperRect.set(cx - r * 0.85f, cy - r * 0.9f, cx + r * 0.85f, cy + r * 0.9f)
            c.drawOval(helperRect, p)
            p.color = dark
            helperRect.set(cx - r * 0.75f, cy - r * 0.8f, cx - r * 0.1f, cy - r * 0.25f)
            c.drawOval(helperRect, p)
            helperRect.set(cx + r * 0.15f, cy - r * 0.35f, cx + r * 0.7f, cy + r * 0.05f)
            c.drawOval(helperRect, p)
            p.color = Color.parseColor("#FFB6C8")
            helperRect.set(cx - r * 0.55f, cy + r * 0.15f, cx + r * 0.55f, cy + r * 0.8f)
            c.drawOval(helperRect, p)
            p.color = dark
            c.drawCircle(cx - r * 0.2f, cy + r * 0.45f, r * 0.07f, p)
            c.drawCircle(cx + r * 0.2f, cy + r * 0.45f, r * 0.07f, p)
            c.drawCircle(cx - r * 0.38f, cy - r * 0.05f, r * 0.09f, p)
            c.drawCircle(cx + r * 0.38f, cy - r * 0.05f, r * 0.09f, p)
        }
        3 -> { // dog
            p.color = Color.parseColor("#8A5A3A")
            helperRect.set(cx - r * 1.05f, cy - r * 0.7f, cx - r * 0.55f, cy + r * 0.35f)
            c.drawOval(helperRect, p)
            helperRect.set(cx + r * 0.55f, cy - r * 0.7f, cx + r * 1.05f, cy + r * 0.35f)
            c.drawOval(helperRect, p)
            p.color = Color.parseColor("#C68B59")
            c.drawCircle(cx, cy, r * 0.85f, p)
            p.color = Color.parseColor("#F1D3B0")
            helperRect.set(cx - r * 0.45f, cy + r * 0.05f, cx + r * 0.45f, cy + r * 0.75f)
            c.drawOval(helperRect, p)
            p.color = Color.parseColor("#FF8FB8")
            helperRect.set(cx - r * 0.12f, cy + r * 0.55f, cx + r * 0.12f, cy + r * 0.95f)
            c.drawRoundRect(helperRect, r * 0.1f, r * 0.1f, p)
            p.color = dark
            c.drawCircle(cx, cy + r * 0.2f, r * 0.14f, p)
            c.drawCircle(cx - r * 0.33f, cy - r * 0.15f, r * 0.09f, p)
            c.drawCircle(cx + r * 0.33f, cy - r * 0.15f, r * 0.09f, p)
        }
        else -> { // sheep
            p.color = Color.parseColor("#F4F4F8")
            for (k in 0 until 8) {
                val a = k * 0.785f
                c.drawCircle(cx + cos(a) * r * 0.62f, cy + sin(a) * r * 0.58f, r * 0.42f, p)
            }
            c.drawCircle(cx, cy, r * 0.62f, p)
            p.color = Color.parseColor("#4B4A58")
            helperRect.set(cx - r * 0.42f, cy - r * 0.3f, cx + r * 0.42f, cy + r * 0.85f)
            c.drawOval(helperRect, p)
            helperRect.set(cx - r * 0.8f, cy - r * 0.05f, cx - r * 0.38f, cy + r * 0.2f)
            c.drawOval(helperRect, p)
            helperRect.set(cx + r * 0.38f, cy - r * 0.05f, cx + r * 0.8f, cy + r * 0.2f)
            c.drawOval(helperRect, p)
            p.color = Color.WHITE
            c.drawCircle(cx - r * 0.17f, cy + r * 0.1f, r * 0.07f, p)
            c.drawCircle(cx + r * 0.17f, cy + r * 0.1f, r * 0.07f, p)
            p.color = Color.parseColor("#FFB6C8")
            c.drawCircle(cx, cy + r * 0.5f, r * 0.08f, p)
        }
    }
    p.style = Paint.Style.FILL
}

// ============================================================ game 13: whose voice is it?

/**
 * The child hears the voice of an animal (a cat, a duck, a cow, and later a dog and a sheep) and picks the
 * right animal among three pictures. The voices are made in code: no microphone, no internet.
 */
private class AnimalSoundView(context: Context) : GameView(context) {

    private val options = IntArray(3)
    private val shake = FloatArray(3)
    private val bounce = FloatArray(3)
    private var target = 0
    private var lastTarget = -1
    private var correct = 0
    private val goal = 5
    private var stage = MiniGames.animalStage(context)
    private var nextIn = 0f
    private var playIn = 0f
    private var wave = 0f
    private var joy = 0f
    private var sadT = 0f
    private var celebrate = 0f
    private var first = true
    private var muted = false
    private var muteT = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (w > 0 && first) {
            first = false
            deal()
        }
    }

    private fun deal() {
        val pool = if (stage == 0) 3 else 5
        val all = (0 until pool).toMutableList()
        all.shuffle()
        var t = all[0]
        if (t == lastTarget) t = all[1]
        target = t
        lastTarget = t
        val others = all.filter { it != t }.take(2)
        val list = mutableListOf(t, others[0], others[1])
        list.shuffle()
        for (i in 0 until 3) {
            options[i] = list[i]
            shake[i] = 0f
            bounce[i] = 0f
        }
        playIn = 0.6f
    }

    private fun speak() {
        Sounds.playAnimal(context, target)
        wave = 1.2f
    }

    private fun cardSize(): Float = min(width * 0.27f, 104f * d)
    private fun cardX(i: Int): Float = width * (2 * i + 1) / 6f
    private fun cardY(): Float = height * 0.64f
    private fun speakerX(): Float = width * 0.66f
    private fun speakerY(): Float = height * 0.24f

    override fun step(dt: Float) {
        muteT -= dt
        if (muteT <= 0f) {
            muteT = 0.5f
            muted = !Sounds.enabled(context)
        }
        if (wave > 0f) wave = max(0f, wave - dt)
        if (joy > 0f) joy = max(0f, joy - dt)
        if (sadT > 0f) sadT = max(0f, sadT - dt)
        for (i in 0 until 3) {
            if (shake[i] > 0f) shake[i] = max(0f, shake[i] - dt)
            if (bounce[i] > 0f) bounce[i] = max(0f, bounce[i] - dt)
        }
        if (playIn > 0f) {
            playIn -= dt
            if (playIn <= 0f) speak()
        }
        if (nextIn > 0f) {
            nextIn -= dt
            if (nextIn <= 0f) deal()
        }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                correct = 0
                stage = MiniGames.animalStage(context)
                deal()
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || celebrate > 0f || nextIn > 0f) return true
        val sx = speakerX() - e.x
        val sy = speakerY() - e.y
        if (sqrt(sx * sx + sy * sy) < 62f * d) {
            speak()
            return true
        }
        val half = cardSize() / 2f
        for (i in 0 until 3) {
            if (abs(e.x - cardX(i)) < half && abs(e.y - cardY()) < half) {
                if (options[i] == target) {
                    joy = 1.3f
                    bounce[i] = 0.6f
                    correct++
                    Sounds.playAnimal(context, target)
                    onProgress?.invoke(target)
                    if (correct >= goal) {
                        celebrate = 2.6f
                        onRound?.invoke()
                        MiniGames.setAnimalStage(context, (stage + 1) % MiniGames.ANIMAL_STAGES)
                    } else {
                        nextIn = 1.8f
                    }
                } else {
                    shake[i] = 0.5f
                    sadT = 0.6f
                }
                break
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)
        val gap = 24f * d
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < correct) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(w / 2f + (i - (goal - 1) / 2f) * gap, 64f * d, 8f * d, paint)
        }

        // the ghost listens; next to it the speaker that plays the voice (touch it to hear it again)
        val happy = joy > 0f || celebrate > 0f
        canvas.save()
        canvas.rotate(if (wave > 0f) 8f else 0f, w * 0.24f, h * 0.27f)
        drawCuteGhost(canvas, paint, w * 0.24f, h * 0.27f, 40f * d, clock, if (happy) 1f else 0f, Color.parseColor("#F7F4FF"), sadT > 0f)
        canvas.restore()
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(speakerX(), speakerY(), 56f * d, paint)
        paint.color = Color.parseColor("#7C5CFF")
        val r = 56f * d
        helperRect.set(speakerX() - r * 0.45f, speakerY() - r * 0.18f, speakerX() - r * 0.1f, speakerY() + r * 0.18f)
        canvas.drawRect(helperRect, paint)
        helperPath.reset()
        helperPath.moveTo(speakerX() - r * 0.1f, speakerY() - r * 0.18f)
        helperPath.lineTo(speakerX() + r * 0.28f, speakerY() - r * 0.45f)
        helperPath.lineTo(speakerX() + r * 0.28f, speakerY() + r * 0.45f)
        helperPath.lineTo(speakerX() - r * 0.1f, speakerY() + r * 0.18f)
        helperPath.close()
        canvas.drawPath(helperPath, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f * d
        paint.strokeCap = Paint.Cap.ROUND
        val k = if (wave > 0f) 1f - wave / 1.2f else 1f
        for (n in 0 until 2) {
            val grow = if (wave > 0f) (k + n * 0.25f).coerceAtMost(1f) else 0f
            paint.color = withAlpha(Color.parseColor("#7C5CFF"), (if (wave > 0f) 255 * (1f - grow * 0.6f) else 90f).toInt())
            helperRect.set(
                speakerX() + r * (0.2f + 0.2f * n), speakerY() - r * (0.2f + 0.14f * n),
                speakerX() + r * (0.6f + 0.2f * n + grow * 0.15f), speakerY() + r * (0.2f + 0.14f * n)
            )
            canvas.drawArc(helperRect, -50f, 100f, false, paint)
        }
        if (muted) {
            paint.color = Color.parseColor("#E5484D")
            paint.strokeWidth = 6f * d
            canvas.drawLine(speakerX() - r * 0.7f, speakerY() + r * 0.7f, speakerX() + r * 0.7f, speakerY() - r * 0.7f, paint)
        }
        paint.style = Paint.Style.FILL

        // three animals to choose from
        for (i in 0 until 3) {
            val bob = sin(bounce[i] * 18f) * 10f * d * (bounce[i] / 0.6f)
            val x = cardX(i) + sin(shake[i] * 50f) * 6f * d * (if (shake[i] > 0f) 1f else 0f)
            val y = cardY() - abs(bob)
            val s = cardSize()
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(34, 0, 0, 0)
            helperRect.set(x - s / 2f + 3f * d, y - s / 2f + 6f * d, x + s / 2f + 3f * d, y + s / 2f + 6f * d)
            canvas.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
            paint.color = if (bounce[i] > 0f) Color.parseColor("#E3F8EA") else Color.WHITE
            helperRect.set(x - s / 2f, y - s / 2f, x + s / 2f, y + s / 2f)
            canvas.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
            drawAnimal(canvas, paint, options[i], x, y + s * 0.03f, s * 0.3f)
        }
        if (muted) {
            // a small note for the parents: the voices need the sound
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#6B6590")
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13f * d
            canvas.drawText("الصوت مغلق من لوحة الأهل", w / 2f, h - 24f * d, paint)
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, h * 0.45f, clock, d)
    }
}

// ============================================================ game 12: the ghost band

/**
 * A little recording studio: two drums, a bell, a tambourine, a trumpet, a toy piano and a xylophone. Every one makes its own sound when
 * touched, and the ghost dances to each: it stomps on the big drum, hops on the small one, sways with the bell,
 * shakes with the tambourine, puffs up with the trumpet, and jumps higher or lower with the note of the bar. Sixteen touches make a song and give a star.
 */
private class BandView(context: Context) : GameView(context) {

    private class Note(var x: Float, var y: Float, val color: Int) {
        var t = 0f
    }

    private val notes = ArrayList<Note>()
    private val barPress = FloatArray(4)
    private var bigPress = 0f
    private var smallPress = 0f
    private var bellT = 0f
    private var tambT = 0f
    private var trumpT = 0f
    private var moveType = -1
    private var moveParam = 0
    private var moveT = 0f
    private val moveDur = 0.5f
    private var taps = 0
    private val goal = 16
    private var celebrate = 0f
    private val keyPress = FloatArray(7)
    private var onAir = 0f
    private var bg: Bitmap? = null
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rainbow = intArrayOf(
        Color.parseColor("#FF6B6B"), Color.parseColor("#FFA94D"), Color.parseColor("#FFD43B"),
        Color.parseColor("#69DB7C"), Color.parseColor("#4DABF7"), Color.parseColor("#9775FA"),
        Color.parseColor("#F783AC")
    )

    // The stage is a small recording studio: foam-panelled wall, a shelf with the hand instruments,
    // the xylophone on its frame, a toy piano on a stand, and the drums on a rug.
    private fun gx(): Float = width / 2f
    private fun gy(): Float = height * 0.25f
    private fun gr(): Float = min(width * 0.15f, 54f * d)
    private fun shelfY(): Float = height * 0.455f
    private fun bellS(): Float = 25f * d
    private fun bellX(): Float = width * 0.5f
    private fun bellY(): Float = shelfY() - bellS()
    private fun tambR(): Float = 27f * d
    private fun tambX(): Float = width * 0.19f
    private fun tambY(): Float = shelfY() - tambR() * 1.1f
    private fun trumpS(): Float = 27f * d
    private fun trumpX(): Float = width * 0.77f
    private fun trumpY(): Float = shelfY() - trumpS() * 0.5f
    private fun barX(i: Int): Float = width * (0.2f + 0.2f * i)
    private fun barW(): Float = width * 0.16f
    private fun barTop(): Float = height * 0.505f
    private fun barH(i: Int): Float = height * (0.145f - 0.012f * i)
    private fun kbLeft(): Float = width * 0.09f
    private fun kbGap(): Float = 3f * d
    private fun kbKeyW(): Float = (width * 0.82f - 6f * kbGap()) / 7f
    private fun kbTop(): Float = height * 0.675f
    private fun kbH(): Float = height * 0.095f
    private fun floorY(): Float = height * 0.8f
    private fun bigR(): Float = min(width * 0.2f, 52f * d)
    private fun bigX(): Float = width * 0.3f
    private fun bigY(): Float = height * 0.93f - bigR() * 0.9f
    private fun smallR(): Float = min(width * 0.14f, 38f * d)
    private fun smallX(): Float = width * 0.7f
    private fun smallY(): Float = height * 0.93f - smallR() * 0.9f

    override fun step(dt: Float) {
        if (moveT > 0f) {
            moveT += dt
            if (moveT > moveDur) moveT = 0f
        }
        for (i in 0 until 4) if (barPress[i] > 0f) barPress[i] = max(0f, barPress[i] - dt)
        if (bigPress > 0f) bigPress = max(0f, bigPress - dt)
        if (smallPress > 0f) smallPress = max(0f, smallPress - dt)
        if (bellT > 0f) bellT = max(0f, bellT - dt)
        if (tambT > 0f) tambT = max(0f, tambT - dt)
        if (trumpT > 0f) trumpT = max(0f, trumpT - dt)
        if (onAir > 0f) onAir = max(0f, onAir - dt)
        for (i in 0 until 7) if (keyPress[i] > 0f) keyPress[i] = max(0f, keyPress[i] - dt)
        for (n in notes) {
            n.t += dt
            n.y -= 70f * d * dt
        }
        notes.removeAll { it.t > 1.3f }
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) taps = 0
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val a = e.actionMasked
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            val i = e.actionIndex
            hitAt(e.getX(i), e.getY(i))
        }
        return true
    }

    private fun played(kind: Int, param: Int, x: Float, y: Float, color: Int) {
        moveType = kind
        moveParam = param
        moveT = 0.0001f
        onAir = 1.6f
        notes.add(Note(x, y - 10f * d, color))
        taps++
        if (taps >= goal && celebrate <= 0f) {
            celebrate = 2.4f
            onRound?.invoke()
        }
    }

    private fun hitAt(x: Float, y: Float) {
        if (y >= kbTop() && y <= kbTop() + kbH() && x >= kbLeft() && x <= kbLeft() + 7f * kbKeyW() + 6f * kbGap()) {
            val k = ((x - kbLeft()) / (kbKeyW() + kbGap())).toInt().coerceIn(0, 6)
            keyPress[k] = 0.25f
            Sounds.playInstrument(context, Sounds.INSTR_PIANO, k)
            played(6, k, kbLeft() + k * (kbKeyW() + kbGap()) + kbKeyW() / 2f, kbTop(), rainbow[k])
            return
        }
        if (abs(x - trumpX()) < trumpS() * 1.15f && abs(y - trumpY()) < trumpS() * 0.8f) {
            trumpT = 0.5f
            Sounds.playInstrument(context, Sounds.INSTR_TRUMPET)
            played(5, 0, trumpX() + trumpS() * 0.6f, trumpY() - trumpS() * 0.3f, PALETTE[1])
            return
        }
        val tdx = x - tambX()
        val tdy = y - tambY()
        if (sqrt(tdx * tdx + tdy * tdy) < tambR() * 1.35f) {
            tambT = 0.6f
            Sounds.playInstrument(context, Sounds.INSTR_TAMBOURINE)
            played(4, 0, tambX(), tambY(), PALETTE[3])
            return
        }
        val bdx = x - bellX()
        val bdy = y - bellY()
        if (sqrt(bdx * bdx + bdy * bdy) < bellS() * 1.3f) {
            bellT = 1.2f
            Sounds.playInstrument(context, Sounds.INSTR_BELL)
            played(2, 0, bellX(), bellY(), PALETTE[2])
            return
        }
        for (i in 0 until 4) {
            if (abs(x - barX(i)) < barW() / 2f && y >= barTop() && y <= barTop() + barH(i)) {
                barPress[i] = 0.25f
                Sounds.playInstrument(context, Sounds.INSTR_XYLO, i)
                played(3, i, barX(i), barTop(), PALETTE[i])
                return
            }
        }
        if (abs(x - smallX()) < smallR() && y >= smallY() - smallR() * 0.4f && y <= smallY() + smallR()) {
            smallPress = 0.2f
            Sounds.playInstrument(context, Sounds.INSTR_SMALL_DRUM)
            played(1, 0, smallX(), smallY() - smallR() * 0.4f, PALETTE[1])
            return
        }
        if (abs(x - bigX()) < bigR() && y >= bigY() - bigR() * 0.4f && y <= bigY() + bigR()) {
            bigPress = 0.25f
            Sounds.playInstrument(context, Sounds.INSTR_BIG_DRUM)
            played(0, 0, bigX(), bigY() - bigR() * 0.4f, PALETTE[0])
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        buildBackground(w, h)
    }

    /** The still part of the studio is drawn once into a bitmap, so the animation stays light. */
    private fun buildBackground(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        val p = bgPaint
        val wf = w.toFloat()
        val hf = h.toFloat()
        val floor = floorY()
        p.style = Paint.Style.FILL
        p.shader = null

        // the wall: acoustic foam panels, each a little pyramid
        p.color = Color.parseColor("#2A1F55")
        c.drawRect(0f, 0f, wf, floor + 6f * d, p)
        val cs = 44f * d
        val tones = intArrayOf(Color.parseColor("#5A44A0"), Color.parseColor("#36276F"), Color.parseColor("#2A1F55"), Color.parseColor("#46338A"))
        var y = 0f
        while (y < floor) {
            var x = 0f
            while (x < wf) {
                val cx = x + cs / 2f
                val cy = y + cs / 2f
                val corners = floatArrayOf(x, y, x + cs, y, x + cs, y + cs, x, y + cs)
                for (k in 0 until 4) {
                    helperPath.reset()
                    helperPath.moveTo(corners[k * 2], corners[k * 2 + 1])
                    helperPath.lineTo(corners[((k + 1) % 4) * 2], corners[((k + 1) % 4) * 2 + 1])
                    helperPath.lineTo(cx, cy)
                    helperPath.close()
                    p.color = tones[k]
                    c.drawPath(helperPath, p)
                }
                x += cs
            }
            y += cs
        }

        // a warm spotlight on the ghost
        val lightBottom = gy() + gr() * 1.5f
        p.shader = LinearGradient(wf / 2f, 0f, wf / 2f, lightBottom, Color.argb(95, 255, 243, 196), Color.argb(0, 255, 243, 196), Shader.TileMode.CLAMP)
        helperPath.reset()
        helperPath.moveTo(wf / 2f - 14f * d, 0f)
        helperPath.lineTo(wf / 2f + 14f * d, 0f)
        helperPath.lineTo(wf / 2f + wf * 0.42f, lightBottom)
        helperPath.lineTo(wf / 2f - wf * 0.42f, lightBottom)
        helperPath.close()
        c.drawPath(helperPath, p)
        p.shader = null

        // the shelf with its brackets
        val sy = shelfY()
        p.color = Color.parseColor("#7A4B2A")
        helperRect.set(wf * 0.06f, sy + 7f * d, wf * 0.94f, sy + 12f * d)
        c.drawRoundRect(helperRect, 3f * d, 3f * d, p)
        p.color = Color.parseColor("#A66E3F")
        helperRect.set(wf * 0.06f, sy, wf * 0.94f, sy + 9f * d)
        c.drawRoundRect(helperRect, 3f * d, 3f * d, p)
        p.color = Color.parseColor("#5C3A22")
        for (bx in floatArrayOf(wf * 0.14f, wf * 0.86f)) {
            helperPath.reset()
            helperPath.moveTo(bx - 7f * d, sy + 12f * d)
            helperPath.lineTo(bx + 7f * d, sy + 12f * d)
            helperPath.lineTo(bx, sy + 32f * d)
            helperPath.close()
            c.drawPath(helperPath, p)
        }

        // the xylophone frame, behind its bars
        p.color = Color.parseColor("#8A5A3C")
        helperRect.set(wf * 0.07f, barTop() + hf * 0.028f, wf * 0.93f, barTop() + hf * 0.028f + 6f * d)
        c.drawRoundRect(helperRect, 3f * d, 3f * d, p)
        helperRect.set(wf * 0.07f, barTop() + hf * 0.092f, wf * 0.93f, barTop() + hf * 0.092f + 6f * d)
        c.drawRoundRect(helperRect, 3f * d, 3f * d, p)

        // the toy piano stand
        p.color = Color.parseColor("#1F1640")
        val legBottom = hf * 0.9f
        helperRect.set(kbLeft() - 2f * d, kbTop() + kbH(), kbLeft() + 5f * d, legBottom)
        c.drawRoundRect(helperRect, 3f * d, 3f * d, p)
        val kbRight = kbLeft() + 7f * kbKeyW() + 6f * kbGap()
        helperRect.set(kbRight - 5f * d, kbTop() + kbH(), kbRight + 2f * d, legBottom)
        c.drawRoundRect(helperRect, 3f * d, 3f * d, p)

        // the floor and a rug under the drums
        p.color = Color.parseColor("#B07A47")
        c.drawRect(0f, floor, wf, hf, p)
        p.color = Color.parseColor("#9A6838")
        var fy = floor + 22f * d
        while (fy < hf) {
            c.drawRect(0f, fy, wf, fy + 2f * d, p)
            fy += 22f * d
        }
        p.color = Color.parseColor("#8A5A3C")
        c.drawRect(0f, floor, wf, floor + 5f * d, p)
        p.color = Color.parseColor("#5B3FA0")
        helperRect.set(wf * 0.04f, hf * 0.875f, wf * 0.96f, hf * 0.985f)
        c.drawOval(helperRect, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f * d
        p.color = Color.parseColor("#FFC93C")
        helperRect.set(wf * 0.07f, hf * 0.887f, wf * 0.93f, hf * 0.973f)
        c.drawOval(helperRect, p)
        p.style = Paint.Style.FILL
        bg = bm
    }

    /** The toy piano: seven wide keys with a coloured top, that go down when touched. */
    private fun drawKeyboard(c: Canvas) {
        val kw = kbKeyW()
        val gap = kbGap()
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#2B1F55")
        helperRect.set(kbLeft() - 8f * d, kbTop() - 10f * d, kbLeft() + 7f * kw + 6f * gap + 8f * d, kbTop() + kbH() + 8f * d)
        c.drawRoundRect(helperRect, 12f * d, 12f * d, paint)
        for (i in 0 until 7) {
            val press = keyPress[i] / 0.25f
            val x0 = kbLeft() + i * (kw + gap)
            val top = kbTop() + press * 4f * d
            paint.color = Color.parseColor("#FFFBF0")
            helperRect.set(x0, top, x0 + kw, kbTop() + kbH())
            c.drawRoundRect(helperRect, 6f * d, 6f * d, paint)
            paint.color = rainbow[i]
            helperRect.set(x0, top, x0 + kw, top + kbH() * 0.28f)
            c.drawRoundRect(helperRect, 6f * d, 6f * d, paint)
            if (press > 0f) {
                paint.color = withAlpha(rainbow[i], (110f * press).toInt())
                helperRect.set(x0, top, x0 + kw, kbTop() + kbH())
                c.drawRoundRect(helperRect, 6f * d, 6f * d, paint)
            }
        }
    }

    /** The "ON AIR" sign above the stage: it lights up red while the band is playing. */
    private fun drawOnAir(c: Canvas) {
        val on = (onAir / 1.6f).coerceIn(0f, 1f)
        val cx = width / 2f
        val cy = 22f * d
        val bw = 46f * d
        val bh = 13f * d
        paint.style = Paint.Style.FILL
        if (on > 0f) {
            paint.color = Color.argb((80f * on).toInt(), 255, 59, 59)
            helperRect.set(cx - bw - 8f * d, cy - bh - 8f * d, cx + bw + 8f * d, cy + bh + 8f * d)
            c.drawRoundRect(helperRect, bh + 8f * d, bh + 8f * d, paint)
        }
        paint.color = if (on > 0f) Color.parseColor("#FF3B3B") else Color.parseColor("#5A1E24")
        helperRect.set(cx - bw, cy - bh, cx + bw, cy + bh)
        c.drawRoundRect(helperRect, bh, bh, paint)
        paint.color = if (on > 0f) Color.WHITE else Color.parseColor("#A0646B")
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f * d
        paint.isFakeBoldText = true
        c.drawText("ON AIR", cx, cy + 4.3f * d, paint)
        paint.isFakeBoldText = false
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawDrum(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, press: Float) {
        paint.style = Paint.Style.FILL
        paint.color = color
        helperRect.set(cx - r, cy, cx + r, cy + r * 0.9f)
        c.drawRoundRect(helperRect, r * 0.12f, r * 0.12f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.07f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.argb(200, 255, 255, 255)
        for (k in 0 until 3) {
            val x = cx - r * 0.6f + k * r * 0.6f
            c.drawLine(x, cy + r * 0.15f, x + r * 0.3f, cy + r * 0.8f, paint)
            c.drawLine(x + r * 0.3f, cy + r * 0.15f, x, cy + r * 0.8f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#FFF3D6")
        val squash = 1f - 0.35f * (press / 0.25f).coerceIn(0f, 1f)
        helperRect.set(cx - r, cy - r * 0.3f * squash, cx + r, cy + r * 0.3f * squash)
        c.drawOval(helperRect, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.09f
        paint.color = color
        c.drawOval(helperRect, paint)
        paint.style = Paint.Style.FILL
    }

    /** A little golden trumpet pointing right: a tube, a flared bell and three valves that go down when it toots. */
    private fun drawTrumpet(c: Canvas, cx: Float, cy: Float, s: Float, press: Float) {
        val pulse = (press / 0.5f).coerceIn(0f, 1f)
        c.save()
        c.scale(1f + 0.1f * pulse, 1f + 0.1f * pulse, cx, cy)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(50, 0, 0, 0)
        helperRect.set(cx - s * 0.8f + 2f * d, cy - s * 0.08f + 4f * d, cx + s * 0.2f + 2f * d, cy + s * 0.08f + 4f * d)
        c.drawRoundRect(helperRect, s * 0.08f, s * 0.08f, paint)
        // the tube
        paint.color = Color.parseColor("#FFC93C")
        helperRect.set(cx - s * 0.8f, cy - s * 0.08f, cx + s * 0.25f, cy + s * 0.08f)
        c.drawRoundRect(helperRect, s * 0.08f, s * 0.08f, paint)
        // the flared bell
        helperPath.reset()
        helperPath.moveTo(cx + s * 0.15f, cy - s * 0.1f)
        helperPath.lineTo(cx + s * 0.78f, cy - s * 0.46f)
        helperPath.lineTo(cx + s * 0.78f, cy + s * 0.46f)
        helperPath.lineTo(cx + s * 0.15f, cy + s * 0.1f)
        helperPath.close()
        c.drawPath(helperPath, paint)
        paint.color = Color.parseColor("#E5A91E")
        helperRect.set(cx + s * 0.68f, cy - s * 0.46f, cx + s * 0.88f, cy + s * 0.46f)
        c.drawOval(helperRect, paint)
        paint.color = Color.parseColor("#7A4B2A")
        helperRect.set(cx + s * 0.74f, cy - s * 0.3f, cx + s * 0.86f, cy + s * 0.3f)
        c.drawOval(helperRect, paint)
        // the mouthpiece
        paint.color = Color.parseColor("#E5A91E")
        c.drawCircle(cx - s * 0.84f, cy, s * 0.11f, paint)
        // three valves
        for (k in 0 until 3) {
            val vx = cx - s * 0.45f + k * s * 0.22f
            val down = if (press > 0f && (k + (press * 10f).toInt()) % 2 == 0) s * 0.07f else 0f
            paint.color = Color.parseColor("#E5A91E")
            helperRect.set(vx - s * 0.05f, cy - s * 0.34f + down, vx + s * 0.05f, cy - s * 0.06f)
            c.drawRoundRect(helperRect, s * 0.04f, s * 0.04f, paint)
            paint.color = PALETTE[0]
            c.drawCircle(vx, cy - s * 0.36f + down, s * 0.08f, paint)
        }
        paint.color = Color.argb(150, 255, 255, 255)
        c.drawCircle(cx + s * 0.38f, cy - s * 0.18f, s * 0.05f, paint)
        c.restore()
    }

    /** A tambourine: a wooden ring, a cream skin with coloured dots and little gold jingles that jiggle when shaken. */
    private fun drawTambourine(c: Canvas, cx: Float, cy: Float, r: Float, shake: Float) {
        c.save()
        c.rotate(shake, cx, cy)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(50, 0, 0, 0)
        c.drawCircle(cx + 2f * d, cy + 4f * d, r * 1.05f, paint)
        paint.color = Color.parseColor("#FFF3D6")
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.28f
        paint.color = Color.parseColor("#C98A4B")
        c.drawCircle(cx, cy, r * 0.88f, paint)
        paint.style = Paint.Style.FILL
        for (k in 0 until 3) {
            paint.color = PALETTE[k]
            val a = k * 2.094f - 1.57f
            c.drawCircle(cx + cos(a) * r * 0.36f, cy + sin(a) * r * 0.36f, r * 0.13f, paint)
        }
        for (k in 0 until 4) {
            val a = k * 1.5708f + 0.785f
            val jig = sin(clock * 40f + k * 1.7f) * r * 0.05f * (shake / 12f).coerceIn(0f, 1f)
            val jx = cx + cos(a) * r * 0.88f + jig
            val jy = cy + sin(a) * r * 0.88f
            paint.color = Color.parseColor("#E5A91E")
            c.drawCircle(jx - r * 0.1f, jy, r * 0.13f, paint)
            c.drawCircle(jx + r * 0.1f, jy, r * 0.13f, paint)
            paint.color = Color.argb(160, 255, 255, 255)
            c.drawCircle(jx - r * 0.13f, jy - r * 0.04f, r * 0.04f, paint)
        }
        c.restore()
    }

    private fun drawBell(c: Canvas, cx: Float, cy: Float, s: Float, swing: Float) {
        c.save()
        c.rotate(swing, cx, cy - s * 0.4f)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#FFC93C")
        c.drawCircle(cx, cy - s * 0.1f, s * 0.55f, paint)
        helperPath.reset()
        helperPath.moveTo(cx - s * 0.55f, cy - s * 0.1f)
        helperPath.lineTo(cx + s * 0.55f, cy - s * 0.1f)
        helperPath.lineTo(cx + s * 0.85f, cy + s * 0.6f)
        helperPath.lineTo(cx - s * 0.85f, cy + s * 0.6f)
        helperPath.close()
        c.drawPath(helperPath, paint)
        paint.color = Color.parseColor("#E5A91E")
        helperRect.set(cx - s * 0.9f, cy + s * 0.5f, cx + s * 0.9f, cy + s * 0.72f)
        c.drawRoundRect(helperRect, s * 0.1f, s * 0.1f, paint)
        paint.color = Color.parseColor("#7A4B2A")
        c.drawCircle(cx, cy + s * 0.8f, s * 0.17f, paint)
        paint.color = Color.argb(150, 255, 255, 255)
        c.drawCircle(cx - s * 0.25f, cy - s * 0.25f, s * 0.12f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s * 0.1f
        paint.color = Color.parseColor("#7A4B2A")
        c.drawCircle(cx, cy - s * 0.78f, s * 0.2f, paint)
        paint.style = Paint.Style.FILL
        c.restore()
    }

    private fun drawNote(c: Canvas, n: Note) {
        val alpha = (255f * (1f - n.t / 1.3f)).toInt().coerceIn(0, 255)
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(n.color, alpha)
        c.drawCircle(n.x, n.y, 6f * d, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.4f * d
        paint.strokeCap = Paint.Cap.ROUND
        c.drawLine(n.x + 5.5f * d, n.y, n.x + 5.5f * d, n.y - 20f * d, paint)
        c.drawLine(n.x + 5.5f * d, n.y - 20f * d, n.x + 13f * d, n.y - 12f * d, paint)
        paint.style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val back = bg
        if (back != null) {
            canvas.drawBitmap(back, 0f, 0f, null)
        } else {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#2A1F55")
            canvas.drawRect(0f, 0f, w, h, paint)
        }
        drawOnAir(canvas)

        // a dot for every two touches: the song grows
        val gap = 24f * d
        for (i in 0 until goal / 2) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < taps / 2) Color.parseColor("#FFC93C") else Color.argb(90, 255, 255, 255)
            canvas.drawCircle(w / 2f + (i - (goal / 2 - 1) / 2f) * gap, 52f * d, 6.5f * d, paint)
        }

        drawBell(canvas, bellX(), bellY(), bellS(), sin(clock * 14f) * 20f * (bellT / 1.2f))
        drawTambourine(canvas, tambX(), tambY(), tambR(), sin(clock * 36f) * 12f * (tambT / 0.6f))
        drawTrumpet(canvas, trumpX(), trumpY(), trumpS(), trumpT)

        // the xylophone
        for (i in 0 until 4) {
            val press = barPress[i] / 0.25f
            val top = barTop() + press * 5f * d
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(60, 0, 0, 0)
            helperRect.set(barX(i) - barW() / 2f + 2f * d, top + 5f * d, barX(i) + barW() / 2f + 2f * d, top + barH(i) + 5f * d)
            canvas.drawRoundRect(helperRect, 10f * d, 10f * d, paint)
            paint.color = PALETTE[i]
            helperRect.set(barX(i) - barW() / 2f, top, barX(i) + barW() / 2f, top + barH(i))
            canvas.drawRoundRect(helperRect, 10f * d, 10f * d, paint)
            paint.color = Color.argb(110, 255, 255, 255)
            canvas.drawCircle(barX(i), top + 12f * d, 4f * d, paint)
            canvas.drawCircle(barX(i), top + barH(i) - 12f * d, 4f * d, paint)
        }

        drawKeyboard(canvas)

        drawDrum(canvas, bigX(), bigY(), bigR(), Color.parseColor("#E5484D"), bigPress)
        drawDrum(canvas, smallX(), smallY(), smallR(), Color.parseColor("#4DA3FF"), smallPress)

        // the ghost dances with what was just played
        val u = if (moveT > 0f) moveT / moveDur else 0f
        var dy = 0f
        var sx = 1f
        var sy = 1f
        var rot = sin(clock * 2f) * 2f
        when (moveType) {
            0 -> {
                val e = sin(PI.toFloat() * u)
                sx = 1f + 0.16f * e
                sy = 1f - 0.16f * e
                dy = gr() * 0.1f * e
            }
            1 -> dy = -abs(sin(PI.toFloat() * u)) * gr() * 0.5f
            2 -> rot = sin(u * 12.566f) * 14f * (1f - u)
            6 -> {
                dy = -sin(PI.toFloat() * u) * gr() * (0.25f + 0.07f * moveParam)
                rot = (moveParam - 3f) * 4f * sin(PI.toFloat() * u)
            }
            5 -> {
                val e = sin(PI.toFloat() * u)
                sx = 1f + 0.12f * e
                sy = 1f + 0.12f * e
                dy = -gr() * 0.12f * e
            }
            4 -> {
                dy = -abs(sin(PI.toFloat() * u * 2f)) * gr() * 0.14f
                rot = sin(u * 25f) * 10f * (1f - u)
            }
            3 -> {
                dy = -sin(PI.toFloat() * u) * gr() * (0.3f + 0.1f * moveParam)
                rot = (moveParam - 1.5f) * 5f * sin(PI.toFloat() * u)
            }
        }
        if (moveT <= 0f) {
            sx = 1f
            sy = 1f
        }
        if (celebrate > 0f) dy = -abs(sin(clock * 7f)) * gr() * 0.5f
        canvas.save()
        canvas.translate(gx(), gy() + dy)
        canvas.rotate(rot)
        canvas.scale(sx, sy)
        drawCuteGhost(canvas, paint, 0f, 0f, gr(), clock, 0f)
        canvas.restore()
        for (n in notes) drawNote(canvas, n)
        if (celebrate > 0f) drawCelebration(canvas, paint, gx(), gy(), clock, d)
    }
}

// ============================================================ screens

// ============================================================ game 13: where is the ghost?

/** A soft cloud made of a few round puffs on a rounded base; the ghost hides behind it. */
internal fun drawCloud(c: Canvas, p: Paint, cx: Float, cy: Float, w: Float, color: Int = Color.WHITE) {
    p.style = Paint.Style.FILL
    p.color = Color.argb(40, 90, 70, 150)
    helperRect.set(cx - 0.4f * w, cy - 0.02f * w, cx + 0.4f * w, cy + 0.24f * w)
    c.drawRoundRect(helperRect, 0.12f * w, 0.12f * w, p)
    p.color = color
    helperRect.set(cx - 0.4f * w, cy - 0.06f * w, cx + 0.4f * w, cy + 0.2f * w)
    c.drawRoundRect(helperRect, 0.12f * w, 0.12f * w, p)
    c.drawCircle(cx - 0.2f * w, cy - 0.04f * w, 0.16f * w, p)
    c.drawCircle(cx + 0.02f * w, cy - 0.14f * w, 0.22f * w, p)
    c.drawCircle(cx + 0.24f * w, cy - 0.03f * w, 0.15f * w, p)
}

/**
 * Peekaboo for the youngest: the ghost hides behind a cloud and the child taps to find it. With one cloud any
 * touch finds the ghost; with two and three clouds the child chooses. A wrong cloud only bounces and shows a
 * little star (never a sad sound). Four finds make a round.
 */
private class PeekabooView(context: Context) : GameView(context) {

    private val goal = 4
    private var stage = MiniGames.peekabooStage(context)
    private var n = stage + 1
    private var ghostAt = 0
    private var phase = 0 // 0 hidden, 1 found (the ghost is out), 2 going back behind the cloud
    private var rise = 0f
    private var phaseTime = 0f
    private var idle = 0f
    private val wob = FloatArray(3)
    private val bump = FloatArray(3)
    private var found = 0
    private var celebrate = 0f
    private var bg: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        setup()
    }

    private fun setup() {
        n = stage + 1
        ghostAt = Random.nextInt(n)
        phase = 0
        rise = 0f
        phaseTime = 0f
        idle = 0f
        wob.fill(0f)
        bump.fill(0f)
    }

    private fun cw(): Float = min(150f * d, width / (n + 0.5f))
    private fun cloudX(i: Int): Float = width * (i + 1f) / (n + 1f)
    private fun cloudY(i: Int): Float = height * 0.56f + (if (i % 2 == 1) 0.14f * cw() else 0f)

    override fun step(dt: Float) {
        for (i in 0 until 3) {
            if (wob[i] > 0f) wob[i] = max(0f, wob[i] - dt)
            if (bump[i] > 0f) bump[i] = max(0f, bump[i] - dt)
        }
        if (celebrate > 0f) {
            rise = min(1f, rise + dt / 0.35f)
            celebrate -= dt
            if (celebrate <= 0f) {
                found = 0
                stage = MiniGames.peekabooStage(context)
                setup()
            }
            return
        }
        when (phase) {
            0 -> {
                idle += dt
                val after = 2.5f + 2f * stage
                if (idle > after) {
                    wob[ghostAt] = 0.7f // a little wiggle: the ghost is here
                    idle = after - 3.5f
                }
            }
            1 -> {
                rise = min(1f, rise + dt / 0.35f)
                phaseTime += dt
                if (phaseTime > 1.6f) phase = 2
            }
            else -> {
                rise = max(0f, rise - dt / 0.35f)
                if (rise <= 0f) {
                    phase = 0
                    idle = 0f
                    ghostAt = if (n > 1) (ghostAt + 1 + Random.nextInt(n - 1)) % n else 0
                }
            }
        }
    }

    private fun findGhost() {
        phase = 1
        phaseTime = 0f
        found++
        Sounds.play(context, Snd.GIGGLE)
        if (found >= goal) {
            celebrate = 2.4f
            onRound?.invoke()
            MiniGames.setPeekabooStage(context, (stage + 1) % MiniGames.PEEK_STAGES)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || celebrate > 0f || phase != 0) return true
        if (n == 1) {
            findGhost()
            return true
        }
        val w = cw()
        for (i in 0 until n) {
            if (abs(e.x - cloudX(i)) < w * 0.55f && abs(e.y - cloudY(i)) < w * 0.42f) {
                if (i == ghostAt) {
                    findGhost()
                } else {
                    bump[i] = 0.5f
                    Sounds.play(context, Snd.BOING)
                }
                break
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        paintBackground(canvas, bg)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#CFF0C9")
        helperRect.set(-w * 0.2f, height * 0.8f, w * 1.2f, height * 1.4f)
        canvas.drawOval(helperRect, paint)

        val gap = 26f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.color = if (i < found) Color.parseColor("#FFC93C") else Color.parseColor("#D8D2F0")
            canvas.drawCircle(x0 + i * gap, 70f * d, 9f * d, paint)
        }

        val cwid = cw()
        for (i in 0 until n) {
            val isGhost = i == ghostAt
            val ease = if (isGhost) rise * rise * (3f - 2f * rise) else 0f
            val x = cloudX(i) + sin(clock * 24f) * 4f * d * (wob[i] / 0.7f)
            val bounce = if (bump[i] > 0f) sin((0.5f - bump[i]) / 0.5f * PI.toFloat()) * 12f * d else 0f
            val cy = cloudY(i) - bounce
            if (isGhost && rise > 0f) {
                val r = 0.18f * cwid * (1f + 0.25f * ease)
                drawCuteGhost(canvas, paint, x, cy - 0.06f * cwid - ease * 0.5f * cwid, r, clock, if (ease > 0.6f) 1f else 0f)
            }
            drawCloud(canvas, paint, x, cy + ease * 0.08f * cwid, cwid)
            if (bump[i] > 0f) {
                val k = 1f - bump[i] / 0.5f
                paint.style = Paint.Style.FILL
                paint.color = withAlpha(Color.parseColor("#FFC93C"), (255 * (1f - k)).toInt())
                canvas.drawPath(starPath(x, cy - 0.34f * cwid - k * 0.3f * cwid, 9f * d), paint)
            }
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, cloudX(ghostAt), cloudY(ghostAt) - 0.5f * cwid, clock, d)
    }
}

// ============================================================ the learning section: numbers from 1 to 5 years

/**
 * Six number games in one class, each with three stages that grow with the child:
 * counting with numbers (1-3 years), more or fewer (2-4), how many (3-5), numbers in order (4-5),
 * easy adding (4-5) and easy taking away (5). A wrong answer only wobbles; after two wrong tries the
 * right answer glows. Five right answers make a round (two sets for the order game) and give the usual star.
 */
private class LearnView(context: Context, private val game: Int) : GameView(context) {

    private var perRound = 5
    private var seq = IntArray(0)
    private val jx = FloatArray(10)
    private val jy = FloatArray(10)
    private var stage = MiniGames.learnStage(context, game)
    private var done = 0
    private var celebrate = 0f
    private var holdT = 0f
    private var pop = 0f
    private var bg: Shader? = null

    private var kind = 0
    private var a = 0
    private var b = 0
    private var answer = 0
    private var fewer = false
    private var lastA = -1
    private var wrong = 0
    private var solved = false
    private val choices = IntArray(3)
    private val wob = FloatArray(10)

    private val counted = BooleanArray(10)
    private val countOrder = IntArray(10)
    private var countedN = 0

    private var orderN = 3
    private var orderNext = 1
    private val placed = BooleanArray(10)
    private val ox = FloatArray(10)
    private val oy = FloatArray(10)

    private var px = 0f
    private var py = 0f
    private var pr = 0f

    init {
        NumberVoice.warmUp(context)
        startRound()
        newQuestion()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
    }

    // ---- questions

    /** What one round asks. Counting grows 1-2, 1-3 ... 1-10, then the numbers get shuffled, then shuffled more. */
    private fun startRound() {
        done = 0
        when (game) {
            MiniGames.GAME_LEARN_COUNT -> {
                seq = when {
                    stage <= 8 -> IntArray(stage + 2) { it + 1 }
                    stage == 9 -> (1..10).shuffled().toIntArray()
                    else -> {
                        val lo = if (stage == 10) 1 else 4
                        val list = ArrayList<Int>()
                        var prev = -1
                        while (list.size < 10) {
                            val v = lo + Random.nextInt(11 - lo)
                            if (v != prev) {
                                list.add(v)
                                prev = v
                            }
                        }
                        list.toIntArray()
                    }
                }
                perRound = seq.size
            }
            MiniGames.GAME_LEARN_ORDER -> perRound = 2
            else -> perRound = 5
        }
    }

    private fun pickDifferent(lo: Int, hi: Int, last: Int): Int {
        if (hi <= lo) return lo
        var v: Int
        do {
            v = lo + Random.nextInt(hi - lo + 1)
        } while (v == last)
        return v
    }

    private fun makeChoices(correct: Int, lo: Int, hi: Int) {
        val set = LinkedHashSet<Int>()
        set.add(correct)
        val near = listOf(correct - 1, correct + 1, correct - 2, correct + 2, correct + 3).filter { it in lo..hi && it != correct }.shuffled()
        for (v in near) if (set.size < 3) set.add(v)
        var fill = lo
        while (set.size < 3) {
            set.add(fill)
            fill++
        }
        val list = set.toList().shuffled()
        for (i in 0 until 3) choices[i] = list[i]
    }

    private fun newQuestion() {
        solved = false
        wrong = 0
        holdT = 0f
        pop = 0f
        wob.fill(0f)
        counted.fill(false)
        countedN = 0
        placed.fill(false)
        orderNext = 1
        kind = Random.nextInt(4)
        when (game) {
            MiniGames.GAME_LEARN_COUNT -> {
                a = seq[done.coerceIn(0, seq.size - 1)]
                answer = a
                for (i in 0 until 10) {
                    jx[i] = if (stage >= 10) Random.nextFloat() - 0.5f else 0f
                    jy[i] = if (stage >= 10) Random.nextFloat() - 0.5f else 0f
                }
            }
            MiniGames.GAME_LEARN_MORE -> {
                fewer = stage >= 2 && Random.nextBoolean()
                val diff = intArrayOf(3, 2, 1, 1)[stage]
                val maxN = intArrayOf(5, 5, 6, 8)[stage]
                val big = diff + 1 + Random.nextInt(maxN - diff)
                val small = big - diff
                if (Random.nextBoolean()) {
                    a = big
                    b = small
                } else {
                    a = small
                    b = big
                }
                answer = if ((a > b) != fewer) 0 else 1
            }
            MiniGames.GAME_LEARN_PICK -> {
                val maxN = intArrayOf(3, 5, 7, 9, 10)[stage]
                a = pickDifferent(1, maxN, lastA)
                lastA = a
                answer = a
                makeChoices(answer, 1, maxOf(maxN, 3))
            }
            MiniGames.GAME_LEARN_ORDER -> {
                orderN = intArrayOf(3, 4, 5, 6, 8, 10)[stage]
                val cells = (0 until 12).shuffled()
                for (i in 0 until orderN) {
                    ox[i] = 0.2f + 0.3f * (cells[i] % 3) + (Random.nextFloat() - 0.5f) * 0.05f
                    oy[i] = 0.27f + 0.1f * (cells[i] / 3) + (Random.nextFloat() - 0.5f) * 0.015f
                }
            }
            MiniGames.GAME_LEARN_ADD -> {
                val sumMax = intArrayOf(3, 4, 5, 7, 10)[stage]
                val sum = 2 + Random.nextInt(sumMax - 1)
                val lo = maxOf(1, sum - 5)
                val hi = minOf(5, sum - 1)
                a = lo + Random.nextInt(hi - lo + 1)
                b = sum - a
                answer = sum
                makeChoices(answer, 1, 10)
            }
            else -> {
                val maxA = intArrayOf(3, 4, 5, 7, 10)[stage]
                a = 2 + Random.nextInt(maxA - 1)
                b = 1 + Random.nextInt(minOf(a - 1, 5))
                answer = a - b
                makeChoices(answer, 1, 9)
            }
        }
    }

    private fun markSolved() {
        solved = true
        pop = 0.6f
        Sounds.play(context, Snd.POP)
        done++
        if (done >= perRound) {
            celebrate = 2.4f
            MiniGames.learnRoundDone(context, game)
            onRound?.invoke()
        } else {
            holdT = 1.3f
            Cheer.correct(context)
        }
    }

    override fun step(dt: Float) {
        for (i in wob.indices) if (wob[i] > 0f) wob[i] = max(0f, wob[i] - dt)
        if (pop > 0f) pop = max(0f, pop - dt)
        if (celebrate > 0f) {
            celebrate -= dt
            if (celebrate <= 0f) {
                stage = MiniGames.learnStage(context, game)
                startRound()
                newQuestion()
            }
            return
        }
        if (holdT > 0f) {
            holdT -= dt
            if (holdT <= 0f) newQuestion()
        }
    }

    // ---- layout

    private fun cols(n: Int): Int = when {
        n <= 3 -> maxOf(n, 1)
        n == 4 -> 2
        n <= 6 -> 3
        n <= 8 -> 4
        n == 9 -> 3
        else -> 5
    }

    /** Where thing [i] of [n] goes inside a box: sets px, py and pr. */
    private fun place(i: Int, n: Int, l: Float, t: Float, r: Float, bt: Float) {
        val c = cols(n)
        val rows = (n + c - 1) / c
        val row = i / c
        val inRow = min(c, n - row * c)
        val col = i % c
        val cell = (r - l) / c
        val rowH = (bt - t) / rows
        px = (l + r) / 2f + (col - (inRow - 1) / 2f) * cell
        py = t + (row + 0.5f) * rowH
        pr = min(min(cell, rowH) * 0.36f, 34f * d)
        if (game == MiniGames.GAME_LEARN_COUNT && i < 10) {
            px += jx[i] * cell * 0.5f
            py += jy[i] * rowH * 0.4f
            if (stage == 11) {
                px += sin(clock * 0.9f + i * 1.7f) * 10f * d
                py += cos(clock * 0.7f + i * 1.3f) * 8f * d
            }
        }
    }

    private fun cardL() = width * 0.1f
    private fun cardR() = width * 0.9f
    private fun cardT() = height * 0.17f
    private fun cardB() = height * 0.5f
    private fun chX(i: Int) = width * (0.2f + 0.3f * i)
    private fun chY() = height * 0.66f
    private fun chR() = min(width * 0.12f, 46f * d)
    private fun numR() = min(width * 0.1f, 34f * d)

    // ---- touch

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN || celebrate > 0f || holdT > 0f || solved) return true
        val x = e.x
        val y = e.y
        when (game) {
            MiniGames.GAME_LEARN_COUNT -> {
                for (i in 0 until a) {
                    place(i, a, cardL(), cardT(), cardR(), cardB())
                    val dx = px - x
                    val dy = py - y
                    if (!counted[i] && sqrt(dx * dx + dy * dy) < pr * 1.5f) {
                        counted[i] = true
                        countedN++
                        countOrder[i] = countedN
                        wob[i] = 0.4f
                        NumberVoice.say(context, countedN)
                        if (countedN == a) markSolved()
                        break
                    }
                }
            }
            MiniGames.GAME_LEARN_MORE -> {
                if (y > height * 0.16f && y < height * 0.56f) {
                    val side = if (x < width / 2f) 0 else 1
                    if (side == answer) {
                        markSolved()
                    } else {
                        wob[side] = 0.5f
                        wrong++
                    }
                }
            }
            MiniGames.GAME_LEARN_ORDER -> {
                for (i in 0 until orderN) {
                    if (placed[i]) continue
                    val dx = ox[i] * width - x
                    val dy = oy[i] * height - y
                    if (sqrt(dx * dx + dy * dy) < numR() * 1.3f) {
                        NumberVoice.say(context, i + 1)
                        if (i + 1 == orderNext) {
                            placed[i] = true
                            orderNext++
                            if (orderNext > orderN) markSolved()
                        } else {
                            wob[i] = 0.5f
                            wrong++
                        }
                        break
                    }
                }
            }
            else -> {
                for (i in 0 until 3) {
                    val dx = chX(i) - x
                    val dy = chY() - y
                    if (sqrt(dx * dx + dy * dy) < chR() * 1.25f) {
                        NumberVoice.say(context, choices[i])
                        if (choices[i] == answer) {
                            markSolved()
                        } else {
                            wob[i] = 0.5f
                            wrong++
                        }
                        break
                    }
                }
            }
        }
        return true
    }

    // ---- drawing

    private fun drawNum(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = size
        paint.isFakeBoldText = true
        c.drawText(text, x, y + size * 0.35f, paint)
        paint.isFakeBoldText = false
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawBox(c: Canvas, l: Float, t: Float, r: Float, bt: Float, glow: Boolean) {
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(40, 0, 0, 0)
        helperRect.set(l + 4f * d, t + 6f * d, r + 4f * d, bt + 8f * d)
        c.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
        paint.color = Color.parseColor("#FFFDF7")
        helperRect.set(l, t, r, bt)
        c.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
        if (glow) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5f * d
            paint.color = Color.parseColor("#FFC93C")
            c.drawRoundRect(helperRect, 22f * d, 22f * d, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawItems(c: Canvas, n: Int, l: Float, t: Float, r: Float, bt: Float, crossed: Int) {
        for (i in 0 until n) {
            place(i, n, l, t, r, bt)
            val x = px
            val y = py + sin(clock * 2.4f + i) * 2f * d
            val rad = pr
            val gone = i >= n - crossed
            if (gone && solved) continue
            drawBookItem(c, paint, kind, x, y, rad)
            if (gone) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f * d
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#E5484D")
                c.drawLine(x - rad * 1.1f, y - rad * 1.1f, x + rad * 1.1f, y + rad * 1.1f, paint)
                c.drawLine(x + rad * 1.1f, y - rad * 1.1f, x - rad * 1.1f, y + rad * 1.1f, paint)
                paint.style = Paint.Style.FILL
            }
        }
    }

    private fun prompt(c: Canvas, text: String, size: Float) {
        drawNum(c, text, width / 2f, height * 0.095f, size, Color.parseColor("#2B2540"))
    }

    private fun drawEquation(c: Canvas, op: String) {
        val cell = min(width * 0.15f, 54f * d)
        val y = height * 0.095f
        val x0 = width / 2f - 2f * cell
        val dark = Color.parseColor("#2B2540")
        drawNum(c, a.toString(), x0, y, 40f * d, dark)
        drawNum(c, op, x0 + cell, y, 40f * d, PALETTE[2])
        drawNum(c, b.toString(), x0 + 2f * cell, y, 40f * d, dark)
        drawNum(c, "=", x0 + 3f * cell, y, 40f * d, PALETTE[2])
        if (solved) {
            drawNum(c, answer.toString(), x0 + 4f * cell, y, 40f * d * (1f + 0.25f * pop), Color.parseColor("#E5A91E"))
        } else {
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#E6E0FA")
            helperRect.set(x0 + 4f * cell - cell * 0.38f, y - cell * 0.45f, x0 + 4f * cell + cell * 0.38f, y + cell * 0.45f)
            c.drawRoundRect(helperRect, 12f * d, 12f * d, paint)
            drawNum(c, "?", x0 + 4f * cell, y, 34f * d, Color.parseColor("#7C5CFF"))
        }
    }

    private fun drawChoices(c: Canvas) {
        for (i in 0 until 3) {
            val off = if (wob[i] > 0f) sin(clock * 45f) * 7f * d * (wob[i] / 0.5f) else 0f
            val x = chX(i) + off
            val correct = choices[i] == answer
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(40, 0, 0, 0)
            c.drawCircle(x + 2f * d, chY() + 4f * d, chR(), paint)
            paint.color = if (solved && correct) Color.parseColor("#FFC93C") else PALETTE[i]
            c.drawCircle(x, chY(), chR() * (if (solved && correct) 1.12f else 1f), paint)
            drawNum(c, choices[i].toString(), x, chY(), chR() * 1.1f, Color.WHITE)
            if (wrong >= 2 && correct && !solved) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.color = Color.parseColor("#FFC93C")
                c.drawCircle(x, chY(), chR() * (1.2f + 0.08f * sin(clock * 6f)), paint)
                paint.style = Paint.Style.FILL
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)

        // a dot for every right answer of the round
        val gap = 24f * d
        val x0 = w / 2f - (perRound - 1) * gap / 2f
        for (i in 0 until perRound) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < done) Color.parseColor("#FFC93C") else Color.argb(110, 154, 143, 192)
            canvas.drawCircle(x0 + i * gap, 28f * d, 7f * d, paint)
        }

        when (game) {
            MiniGames.GAME_LEARN_COUNT -> {
                val shown = if (solved) a.toString() else if (countedN > 0) countedN.toString() else ""
                if (shown.isNotEmpty()) {
                    drawNum(
                        canvas, shown, w / 2f, h * 0.105f, 64f * d * (1f + 0.15f * pop),
                        if (solved) Color.parseColor("#E5A91E") else Color.parseColor("#7C5CFF")
                    )
                }
                drawBox(canvas, cardL(), cardT(), cardR(), cardB(), solved)
                for (i in 0 until a) {
                    place(i, a, cardL(), cardT(), cardR(), cardB())
                    val bob = if (counted[i]) 0f else sin(clock * 2.4f + i) * 3f * d
                    val big = if (counted[i]) 1.15f else 1f
                    drawBookItem(canvas, paint, kind, px, py + bob, pr * big)
                    if (counted[i]) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 4f * d
                        paint.color = Color.parseColor("#FFC93C")
                        canvas.drawCircle(px, py, pr * 1.4f, paint)
                        drawNum(canvas, countOrder[i].toString(), px, py - pr * 1.75f, 22f * d, Color.parseColor("#7C5CFF"))
                    }
                }
            }
            MiniGames.GAME_LEARN_MORE -> {
                prompt(canvas, if (fewer) "أيهما أقل؟" else "أيهما أكثر؟", 26f * d)
                for (side in 0 until 2) {
                    val l = if (side == 0) w * 0.06f else w * 0.52f
                    val r = if (side == 0) w * 0.48f else w * 0.94f
                    val off = if (wob[side] > 0f) sin(clock * 45f) * 7f * d * (wob[side] / 0.5f) else 0f
                    val hint = wrong >= 2 && side == answer && !solved
                    drawBox(canvas, l + off, h * 0.17f, r + off, h * 0.56f, (solved && side == answer) || hint)
                    drawItems(canvas, if (side == 0) a else b, l + off, h * 0.17f, r + off, h * 0.56f, 0)
                }
            }
            MiniGames.GAME_LEARN_PICK -> {
                prompt(canvas, "كم عددها؟", 26f * d)
                drawBox(canvas, cardL(), cardT(), cardR(), cardB(), solved)
                drawItems(canvas, a, cardL(), cardT(), cardR(), cardB(), 0)
                drawChoices(canvas)
            }
            MiniGames.GAME_LEARN_ORDER -> {
                prompt(canvas, "اضغط الأرقام بالترتيب", 22f * d)
                val slot = min(w * 0.9f / orderN, 44f * d)
                val sx = w / 2f - (orderN - 1) * slot / 2f
                for (i in 0 until orderN) {
                    paint.style = Paint.Style.FILL
                    paint.color = if (placed[i]) Color.parseColor("#FFC93C") else Color.parseColor("#E6E0FA")
                    canvas.drawCircle(sx + i * slot, h * 0.17f, slot * 0.42f, paint)
                    if (placed[i]) drawNum(canvas, (i + 1).toString(), sx + i * slot, h * 0.17f, slot * 0.5f, Color.WHITE)
                }
                for (i in 0 until orderN) {
                    if (placed[i]) continue
                    val off = if (wob[i] > 0f) sin(clock * 45f) * 7f * d * (wob[i] / 0.5f) else 0f
                    val x = ox[i] * w + off
                    val y = oy[i] * h + sin(clock * 2f + i) * 3f * d
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(40, 0, 0, 0)
                    canvas.drawCircle(x + 2f * d, y + 4f * d, numR(), paint)
                    paint.color = PALETTE[i % PALETTE.size]
                    canvas.drawCircle(x, y, numR(), paint)
                    drawNum(canvas, (i + 1).toString(), x, y, numR() * 1.1f, Color.WHITE)
                    if (wrong >= 2 && i + 1 == orderNext) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 4f * d
                        paint.color = Color.parseColor("#FFC93C")
                        canvas.drawCircle(x, y, numR() * (1.2f + 0.08f * sin(clock * 6f)), paint)
                        paint.style = Paint.Style.FILL
                    }
                }
            }
            MiniGames.GAME_LEARN_ADD -> {
                drawEquation(canvas, "+")
                val t = h * 0.17f
                val bt = h * 0.46f
                drawBox(canvas, w * 0.05f, t, w * 0.45f, bt, false)
                drawBox(canvas, w * 0.55f, t, w * 0.95f, bt, false)
                drawItems(canvas, a, w * 0.05f, t, w * 0.45f, bt, 0)
                drawItems(canvas, b, w * 0.55f, t, w * 0.95f, bt, 0)
                drawNum(canvas, "+", w / 2f, (t + bt) / 2f, 36f * d, PALETTE[2])
                drawChoices(canvas)
            }
            else -> {
                drawEquation(canvas, "−")
                drawBox(canvas, cardL(), cardT(), cardR(), h * 0.46f, false)
                drawItems(canvas, a, cardL(), cardT(), cardR(), h * 0.46f, b)
                drawChoices(canvas)
            }
        }

        val gy = h - 92f * d
        val happy = celebrate > 0f || solved
        drawCuteGhost(canvas, paint, w / 2f, gy, 30f * d, clock, if (happy) 1f else 0f)
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, gy, clock, d)
    }
}

// ============================================================ ball pit and little cars (ages 1 to 5)

/**
 * A ball pit: colourful balls bounce around. Touch a ball and it jumps with a happy piano note; slide a finger
 * through them and they fly away. Ten touches give the usual star, and a new ball joins in.
 */
private class BallPitView(context: Context) : GameView(context) {

    private class Ball(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, val ci: Int) {
        var squash = 0f
        var cool = 0f
    }

    private val balls = ArrayList<Ball>()
    private var hits = 0
    private val goal = 10
    private var celebrate = 0f
    private var bg: Shader? = null
    private var lastX = 0f
    private var lastY = 0f
    private var lastT = 0L

    private fun floorY() = height - 64f * d

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bg = sky(h)
        if (balls.isEmpty()) for (i in 0 until 6) addBall(w * (0.15f + 0.14f * i), h * 0.2f)
    }

    private fun addBall(x: Float, y: Float) {
        val r = (22f + Random.nextInt(14)) * d
        balls.add(Ball(x, y, (Random.nextFloat() - 0.5f) * 200f * d, 0f, r, balls.size % PALETTE.size))
    }

    private fun collide(a: Ball, b: Ball) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val dist = sqrt(dx * dx + dy * dy)
        val minD = a.r + b.r
        if (dist <= 0.001f || dist >= minD) return
        val nx = dx / dist
        val ny = dy / dist
        val push = (minD - dist) / 2f
        a.x -= nx * push
        a.y -= ny * push
        b.x += nx * push
        b.y += ny * push
        val rel = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny
        if (rel < 0f) {
            val imp = rel * 0.9f
            a.vx += imp * nx
            a.vy += imp * ny
            b.vx -= imp * nx
            b.vy -= imp * ny
        }
    }

    override fun step(dt: Float) {
        val t = min(dt, 0.033f)
        val g = 900f * d
        val w = width.toFloat()
        for (b in balls) {
            if (b.squash > 0f) b.squash = max(0f, b.squash - t * 3f)
            if (b.cool > 0f) b.cool -= t
            b.vy += g * t
            b.vx *= 1f - 0.25f * t
            b.x += b.vx * t
            b.y += b.vy * t
            if (b.x - b.r < 0f) {
                b.x = b.r
                b.vx = abs(b.vx) * 0.85f
            }
            if (b.x + b.r > w) {
                b.x = w - b.r
                b.vx = -abs(b.vx) * 0.85f
            }
            if (b.y - b.r < 0f) {
                b.y = b.r
                b.vy = abs(b.vy) * 0.8f
            }
            if (b.y + b.r > floorY()) {
                b.y = floorY() - b.r
                if (b.vy > 160f * d) b.squash = 0.35f
                b.vy = -b.vy * 0.78f
                if (abs(b.vy) < 60f * d) b.vy = 0f
                b.vx *= 0.97f
            }
        }
        for (i in 0 until balls.size) for (j in i + 1 until balls.size) collide(balls[i], balls[j])
        if (celebrate > 0f) {
            celebrate -= t
            if (celebrate <= 0f) {
                hits = 0
                if (balls.size < 12) addBall(w / 2f, height * 0.1f)
            }
        }
    }

    private fun hit(b: Ball) {
        Sounds.playInstrument(context, Sounds.INSTR_PIANO, b.ci % 7)
        if (celebrate > 0f) return
        hits++
        if (hits >= goal) {
            celebrate = 2.4f
            onRound?.invoke()
        }
    }

    private fun touchBalls(x: Float, y: Float, fvx: Float, fvy: Float, tap: Boolean) {
        for (b in balls) {
            val dx = b.x - x
            val dy = b.y - y
            if (sqrt(dx * dx + dy * dy) < b.r * 1.25f) {
                if (tap) {
                    b.vy = -(620f + Random.nextInt(200)) * d
                    b.vx += (Random.nextFloat() - 0.5f) * 260f * d
                } else {
                    b.vx = (fvx * 0.5f).coerceIn(-900f * d, 900f * d)
                    b.vy = (fvy * 0.5f).coerceIn(-900f * d, 900f * d)
                }
                b.squash = 0.3f
                if (b.cool <= 0f) {
                    b.cool = 0.45f
                    hit(b)
                }
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x
        val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = x
                lastY = y
                lastT = e.eventTime
                touchBalls(x, y, 0f, 0f, true)
            }
            MotionEvent.ACTION_MOVE -> {
                val dtS = max(0.001f, (e.eventTime - lastT) / 1000f)
                val vx = (x - lastX) / dtS
                val vy = (y - lastY) / dtS
                lastX = x
                lastY = y
                lastT = e.eventTime
                touchBalls(x, y, vx, vy, false)
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paintBackground(canvas, bg)

        val gap = 24f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.style = Paint.Style.FILL
            paint.color = if (i < hits) Color.parseColor("#FFC93C") else Color.argb(110, 154, 143, 192)
            canvas.drawCircle(x0 + i * gap, 28f * d, 6f * d, paint)
        }

        // a soft carpet, with the ghost watching
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#C9B8FF")
        canvas.drawRect(0f, floorY(), w, h, paint)
        paint.color = Color.parseColor("#B09CF5")
        canvas.drawRect(0f, floorY(), w, floorY() + 6f * d, paint)
        drawCuteGhost(canvas, paint, w / 2f, floorY() + 36f * d, 28f * d, clock, if (celebrate > 0f) 1f else 0f)

        for (b in balls) {
            val air = ((floorY() - (b.y + b.r)) / (h * 0.5f)).coerceIn(0f, 1f)
            paint.color = Color.argb((60 * (1f - air)).toInt(), 0, 0, 0)
            helperRect.set(b.x - b.r * (1f - 0.4f * air), floorY() - 3f * d, b.x + b.r * (1f - 0.4f * air), floorY() + 6f * d)
            canvas.drawOval(helperRect, paint)
            canvas.save()
            canvas.scale(1f + 0.3f * b.squash, 1f - 0.3f * b.squash, b.x, b.y + b.r)
            paint.color = PALETTE[b.ci]
            canvas.drawCircle(b.x, b.y, b.r, paint)
            paint.color = Color.argb(70, 255, 255, 255)
            canvas.drawCircle(b.x - b.r * 0.3f, b.y - b.r * 0.35f, b.r * 0.28f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = b.r * 0.14f
            paint.color = Color.argb(90, 255, 255, 255)
            canvas.drawArc(b.x - b.r * 0.75f, b.y - b.r * 0.75f, b.x + b.r * 0.75f, b.y + b.r * 0.75f, 20f, 70f, false, paint)
            paint.style = Paint.Style.FILL
            canvas.restore()
        }
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, floorY() + 36f * d, clock, d)
    }
}

/**
 * Little cars, slow and gentle: the child's finger steers the car left and right on a road with three lanes.
 * Stars come down to collect, and other cars and trucks drive along: bumping into one costs a star, so the child
 * learns to steer away. There is always at least one free lane. Five stages: the car alone, one car at a time,
 * up to two cars at a time, cars and a small truck, and a little faster. Ten stars give the usual star.
 */
private class CarsView(context: Context) : GameView(context) {

    private class Star(var x: Float, var y: Float) {
        var got = 0f
    }

    private class Other(val x: Float, var y: Float, val truck: Boolean, val color: Int)

    private val stars = ArrayList<Star>()
    private val others = ArrayList<Other>()
    private var stage = MiniGames.learnStage(context, MiniGames.GAME_CARS)
    private var carX = 0f
    private var targetX = 0f
    private var steering = false
    private var scroll = 0f
    private var eventDist = 0f
    private var eventIdx = 0
    private var collected = 0
    private val goal = 10
    private var celebrate = 0f
    private var honk = 0f
    private var colorIdx = 0
    private var invul = 0f
    private var shake = 0f
    private var oops = 0f

    private fun roadL() = width * 0.14f
    private fun roadR() = width * 0.86f
    private fun laneW() = (roadR() - roadL()) / 3f
    private fun laneX(i: Int) = roadL() + laneW() * (i + 0.5f)
    private fun carW() = min(laneW() * 0.72f, 64f * d)
    private fun carH() = carW() * 1.55f
    private fun carY() = height * 0.74f
    private fun speed() = (if (stage >= 4) 165f else 130f) * d
    private fun rowGap() = carH() * (if (stage >= 4) 2.4f else 2.9f)
    private fun hornX() = width - 52f * d
    private fun hornY() = height - 70f * d
    private fun hornR() = 32f * d

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        carX = w / 2f
        targetX = carX
    }

    private fun spawnStars() {
        stars.add(Star(laneX(Random.nextInt(3)) + (Random.nextFloat() - 0.5f) * laneW() * 0.3f, -30f * d))
    }

    /** A row of traffic: one or two vehicles, never all three lanes, so there is always a way through. */
    private fun spawnRow() {
        if (stage == 1 && Random.nextFloat() < 0.25f) return
        val count = if (stage >= 2 && Random.nextFloat() < 0.5f) 2 else 1
        val lanes = (0 until 3).shuffled().take(count)
        for (lane in lanes) {
            val truck = stage >= 3 && Random.nextFloat() < 0.35f
            var ci = Random.nextInt(PALETTE.size)
            if (ci == colorIdx % PALETTE.size) ci = (ci + 1) % PALETTE.size
            others.add(Other(laneX(lane), -carH() * 1.4f, truck, PALETTE[ci]))
        }
    }

    private fun bump(o: Other) {
        invul = 1.6f
        shake = 0.5f
        oops = 0.9f
        collected = max(0, collected - 1)
        val dir = if (carX >= o.x) 1f else -1f
        carX += dir * carW() * 0.5f
        targetX = carX
        Sounds.playInstrument(context, Sounds.INSTR_BUMP)
    }

    override fun step(dt: Float) {
        val t = min(dt, 0.033f)
        scroll += speed() * t
        if (honk > 0f) honk = max(0f, honk - t)
        if (invul > 0f) invul = max(0f, invul - t)
        if (shake > 0f) shake = max(0f, shake - t)
        if (oops > 0f) oops = max(0f, oops - t)
        carX += (targetX - carX) * min(1f, 6f * t)
        carX = carX.coerceIn(roadL() + carW() / 2f, roadR() - carW() / 2f)

        // things arrive at a steady distance: stars in between the rows of traffic
        if (celebrate <= 0f) {
            eventDist += speed() * t
            if (eventDist >= rowGap() / 2f) {
                eventDist -= rowGap() / 2f
                eventIdx++
                if (stage > 0 && eventIdx % 2 == 0) spawnRow() else spawnStars()
            }
        }

        val oi = others.iterator()
        while (oi.hasNext()) {
            val o = oi.next()
            o.y += speed() * t
            if (o.y > height + carH() * 1.6f) {
                oi.remove()
                continue
            }
            if (invul <= 0f && celebrate <= 0f) {
                val ow = if (o.truck) carW() * 1.1f else carW()
                val oh = if (o.truck) carH() * 1.3f else carH()
                if (abs(o.x - carX) < (ow + carW()) * 0.42f && abs(o.y - carY()) < (oh + carH()) * 0.45f) bump(o)
            }
        }

        val si = stars.iterator()
        while (si.hasNext()) {
            val s = si.next()
            s.y += speed() * t
            if (s.got > 0f) {
                s.got += t * 3f
                if (s.got > 1f) si.remove()
                continue
            }
            val dx = s.x - carX
            val dy = s.y - carY()
            if (sqrt(dx * dx + dy * dy) < carW() * 0.62f) {
                s.got = 0.001f
                collected++
                Sounds.playInstrument(context, Sounds.INSTR_PIANO, (collected - 1).coerceAtLeast(0) % 7)
                if (collected >= goal && celebrate <= 0f) {
                    celebrate = 2.4f
                    MiniGames.learnRoundDone(context, MiniGames.GAME_CARS)
                    onRound?.invoke()
                }
            } else if (s.y > height + 40f * d) {
                si.remove()
            }
        }
        if (celebrate > 0f) {
            celebrate -= t
            if (celebrate <= 0f) {
                stage = MiniGames.learnStage(context, MiniGames.GAME_CARS)
                collected = 0
                colorIdx++
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x
        val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val dx = x - hornX()
                val dy = y - hornY()
                if (sqrt(dx * dx + dy * dy) < hornR() * 1.3f) {
                    honk = 0.3f
                    Sounds.playInstrument(context, Sounds.INSTR_HORN)
                } else {
                    steering = true
                    targetX = x
                }
            }
            MotionEvent.ACTION_MOVE -> if (steering) targetX = x
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> steering = false
        }
        return true
    }

    private fun drawStar(c: Canvas, cx: Float, cy: Float, r: Float, alpha: Int) {
        helperPath.reset()
        for (k in 0 until 10) {
            val ang = (-90f + k * 36f) * 0.0174533f
            val rad = if (k % 2 == 0) r else r * 0.45f
            val px = cx + cos(ang) * rad
            val py = cy + sin(ang) * rad
            if (k == 0) helperPath.moveTo(px, py) else helperPath.lineTo(px, py)
        }
        helperPath.close()
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(alpha, 255, 201, 60)
        c.drawPath(helperPath, paint)
        paint.color = Color.argb(alpha * 2 / 3, 255, 255, 255)
        c.drawCircle(cx - r * 0.2f, cy - r * 0.25f, r * 0.15f, paint)
    }

    private fun drawCar(c: Canvas, cx: Float, cy: Float, color: Int, bounce: Float) {
        val w = carW()
        val h = carH()
        val s = 1f + 0.12f * bounce
        c.save()
        c.scale(s, s, cx, cy)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(60, 0, 0, 0)
        helperRect.set(cx - w * 0.55f, cy - h * 0.45f + 6f * d, cx + w * 0.55f, cy + h * 0.5f + 8f * d)
        c.drawRoundRect(helperRect, w * 0.3f, w * 0.3f, paint)
        paint.color = Color.parseColor("#2B2540")
        for (sx in floatArrayOf(-1f, 1f)) for (sy in floatArrayOf(-0.3f, 0.3f)) {
            helperRect.set(cx + sx * w * 0.56f - w * 0.08f, cy + sy * h - h * 0.11f, cx + sx * w * 0.56f + w * 0.08f, cy + sy * h + h * 0.11f)
            c.drawRoundRect(helperRect, 4f * d, 4f * d, paint)
        }
        paint.color = color
        helperRect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        c.drawRoundRect(helperRect, w * 0.28f, w * 0.28f, paint)
        paint.color = Color.argb(60, 255, 255, 255)
        helperRect.set(cx - w * 0.4f, cy - h * 0.48f, cx + w * 0.4f, cy - h * 0.34f)
        c.drawRoundRect(helperRect, w * 0.2f, w * 0.2f, paint)
        paint.color = Color.parseColor("#9ED8FF")
        helperRect.set(cx - w * 0.36f, cy - h * 0.3f, cx + w * 0.36f, cy - h * 0.06f)
        c.drawRoundRect(helperRect, 8f * d, 8f * d, paint)
        helperRect.set(cx - w * 0.32f, cy + h * 0.16f, cx + w * 0.32f, cy + h * 0.32f)
        c.drawRoundRect(helperRect, 8f * d, 8f * d, paint)
        paint.color = Color.parseColor("#FFF3B0")
        c.drawCircle(cx - w * 0.28f, cy - h * 0.44f, w * 0.07f, paint)
        c.drawCircle(cx + w * 0.28f, cy - h * 0.44f, w * 0.07f, paint)
        drawCuteGhost(c, paint, cx, cy + h * 0.1f, w * 0.2f, clock, 1f)
        c.restore()
    }

    /** A small truck: a coloured cab in front and an open box behind it with a few toys in it. */
    private fun drawTruck(c: Canvas, cx: Float, cy: Float, color: Int) {
        val w = carW() * 1.1f
        val h = carH() * 1.3f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(60, 0, 0, 0)
        helperRect.set(cx - w * 0.55f, cy - h * 0.5f + 6f * d, cx + w * 0.55f, cy + h * 0.5f + 8f * d)
        c.drawRoundRect(helperRect, w * 0.2f, w * 0.2f, paint)
        paint.color = Color.parseColor("#2B2540")
        for (sy in floatArrayOf(-0.36f, 0.22f, 0.4f)) for (sx in floatArrayOf(-1f, 1f)) {
            helperRect.set(cx + sx * w * 0.54f - w * 0.08f, cy + sy * h - h * 0.07f, cx + sx * w * 0.54f + w * 0.08f, cy + sy * h + h * 0.07f)
            c.drawRoundRect(helperRect, 4f * d, 4f * d, paint)
        }
        paint.color = Color.parseColor("#FFF3D6")
        helperRect.set(cx - w * 0.47f, cy - h / 2f + h * 0.38f, cx + w * 0.47f, cy + h / 2f)
        c.drawRoundRect(helperRect, w * 0.12f, w * 0.12f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f * d
        paint.color = Color.parseColor("#E5A91E")
        c.drawRoundRect(helperRect, w * 0.12f, w * 0.12f, paint)
        paint.style = Paint.Style.FILL
        for (k in 0 until 3) {
            paint.color = PALETTE[k]
            c.drawCircle(cx + (k - 1) * w * 0.24f, cy + h * 0.22f + (if (k == 1) -h * 0.06f else 0f), w * 0.1f, paint)
        }
        paint.color = color
        helperRect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy - h / 2f + h * 0.36f)
        c.drawRoundRect(helperRect, w * 0.24f, w * 0.24f, paint)
        paint.color = Color.parseColor("#9ED8FF")
        helperRect.set(cx - w * 0.36f, cy - h / 2f + h * 0.1f, cx + w * 0.36f, cy - h / 2f + h * 0.24f)
        c.drawRoundRect(helperRect, 8f * d, 8f * d, paint)
        paint.color = Color.parseColor("#FFF3B0")
        c.drawCircle(cx - w * 0.3f, cy - h / 2f + h * 0.04f, w * 0.07f, paint)
        c.drawCircle(cx + w * 0.3f, cy - h / 2f + h * 0.04f, w * 0.07f, paint)
        drawCuteGhost(c, paint, cx, cy - h / 2f + h * 0.32f, w * 0.17f, clock, 1f)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        // grass and a three-lane road
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#8FDB7A")
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.color = Color.parseColor("#4A4A5C")
        canvas.drawRect(roadL(), 0f, roadR(), h, paint)
        paint.color = Color.WHITE
        canvas.drawRect(roadL(), 0f, roadL() + 4f * d, h, paint)
        canvas.drawRect(roadR() - 4f * d, 0f, roadR(), h, paint)
        val period = 80f * d
        var y = (scroll % period) - period
        while (y < h) {
            for (lane in 1..2) {
                val lx = roadL() + laneW() * lane
                canvas.drawRect(lx - 2.5f * d, y, lx + 2.5f * d, y + 42f * d, paint)
            }
            y += period
        }
        val tp = 170f * d
        var ty = (scroll * 0.9f % tp) - tp
        var k = 0
        while (ty < h + tp) {
            for (side in 0 until 2) {
                val tx = if (side == 0) roadL() * 0.5f else (w + roadR()) / 2f
                val tyy = ty + (if ((k + side) % 2 == 0) 0f else 60f * d)
                paint.color = Color.parseColor("#8A5A3C")
                canvas.drawRect(tx - 4f * d, tyy, tx + 4f * d, tyy + 22f * d, paint)
                paint.color = Color.parseColor("#3FAE5A")
                canvas.drawCircle(tx, tyy - 6f * d, 20f * d, paint)
                paint.color = Color.parseColor("#57C574")
                canvas.drawCircle(tx - 6f * d, tyy - 12f * d, 9f * d, paint)
            }
            ty += tp
            k++
        }

        val gap = 24f * d
        val x0 = w / 2f - (goal - 1) * gap / 2f
        for (i in 0 until goal) {
            paint.color = if (i < collected) Color.parseColor("#FFC93C") else Color.argb(150, 255, 255, 255)
            canvas.drawCircle(x0 + i * gap, 28f * d, 6f * d, paint)
        }

        for (st in stars) {
            if (st.got > 0f) {
                drawStar(canvas, st.x, st.y - 30f * d * st.got, 16f * d * (1f + st.got), (255 * (1f - st.got)).toInt().coerceIn(0, 255))
            } else {
                drawStar(canvas, st.x, st.y, 16f * d, 255)
            }
        }
        for (o in others) {
            if (o.truck) drawTruck(canvas, o.x, o.y, o.color) else drawCar(canvas, o.x, o.y, o.color, 0f)
        }

        // the child's car: it shakes and blinks after a bump
        val px = carX + (if (shake > 0f) sin(clock * 60f) * 4f * d * (shake / 0.5f) else 0f)
        val hidden = invul > 0f && celebrate <= 0f && ((invul * 10f).toInt() % 2 == 0)
        if (!hidden) drawCar(canvas, px, carY(), PALETTE[colorIdx % PALETTE.size], honk / 0.3f)
        if (oops > 0f) {
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            helperRect.set(px - 34f * d, carY() - carH() * 0.8f - 30f * d, px + 34f * d, carY() - carH() * 0.8f)
            canvas.drawRoundRect(helperRect, 14f * d, 14f * d, paint)
            paint.color = Color.parseColor("#E5484D")
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 20f * d
            paint.isFakeBoldText = true
            canvas.drawText("أوه!", px, carY() - carH() * 0.8f - 8f * d, paint)
            paint.isFakeBoldText = false
            paint.textAlign = Paint.Align.LEFT
        }
        if (honk > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * d
            paint.color = Color.argb((255 * honk / 0.3f).toInt(), 255, 255, 255)
            for (j in 1..2) {
                helperRect.set(carX - carW() * (0.7f + 0.25f * j), carY() - carH() * (0.7f + 0.2f * j), carX + carW() * (0.7f + 0.25f * j), carY() - carH() * 0.2f)
                canvas.drawArc(helperRect, 215f, 110f, false, paint)
            }
            paint.style = Paint.Style.FILL
        }

        // the horn button
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(60, 0, 0, 0)
        canvas.drawCircle(hornX() + 2f * d, hornY() + 4f * d, hornR(), paint)
        paint.color = if (honk > 0f) Color.parseColor("#FFE27A") else Color.parseColor("#FFC93C")
        canvas.drawCircle(hornX(), hornY(), hornR(), paint)
        paint.color = Color.parseColor("#2B2540")
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 16f * d
        paint.isFakeBoldText = true
        canvas.drawText("بيب", hornX(), hornY() + 5.5f * d, paint)
        paint.isFakeBoldText = false
        paint.textAlign = Paint.Align.LEFT
        if (celebrate > 0f) drawCelebration(canvas, paint, w / 2f, carY() - carH() * 0.6f, clock, d)
    }
}

/** The learning section: the number games, grouped by age from one year to five. */
class LearnActivity : Activity() {

    private val stageLabels = HashMap<Int, android.widget.TextView>()

    override fun onResume() {
        super.onResume()
        for ((g, label) in stageLabels) {
            label.text = "المرحلة " + (MiniGames.learnStage(this, g) + 1) + " من " + MiniGames.learnStageCount(g)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        root.background = gameBackground()

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER_HORIZONTAL
        column.setPadding(dp(16), dp(84), dp(16), dp(28))

        val title = android.widget.TextView(this)
        title.text = "القسم التعليمي"
        title.textSize = 26f
        title.setTypeface(null, android.graphics.Typeface.BOLD)
        title.setTextColor(Color.parseColor("#2B2540"))
        title.gravity = Gravity.CENTER
        column.addView(title)

        val sub = android.widget.TextView(this)
        sub.text = "ألعاب أرقام وحساب بسيطة تناسب الأعمار من سنة إلى 5 سنوات"
        sub.textSize = 15f
        sub.setTextColor(Color.parseColor("#5C5675"))
        sub.gravity = Gravity.CENTER
        sub.setPadding(dp(12), dp(6), dp(12), dp(10))
        column.addView(sub)

        val side = min((resources.displayMetrics.widthPixels - dp(64)) / 2, dp(150))
        val games = MiniGames.LEARN_GAMES
        for (r in 0 until (games.size + 1) / 2) {
            val line = LinearLayout(this)
            line.orientation = LinearLayout.HORIZONTAL
            line.gravity = Gravity.CENTER
            for (c in 0 until 2) {
                val index = r * 2 + c
                if (index >= games.size) continue
                val game = games[index]
                val cell = LinearLayout(this)
                cell.orientation = LinearLayout.VERTICAL
                cell.gravity = Gravity.CENTER_HORIZONTAL
                val openGame = View.OnClickListener {
                    startActivity(Intent(this, MiniGameActivity::class.java).putExtra(MiniGameActivity.EXTRA_GAME, game))
                }
                val tile = GameTileView(this, game)
                tile.setOnClickListener(openGame)
                cell.addView(tile, LinearLayout.LayoutParams(side, side))
                val name = android.widget.TextView(this)
                name.text = MiniGames.learnTitle(game)
                name.textSize = 16f
                name.setTypeface(null, android.graphics.Typeface.BOLD)
                name.setTextColor(Color.parseColor("#2B2540"))
                name.gravity = Gravity.CENTER
                name.setPadding(0, dp(6), 0, 0)
                cell.addView(name)
                val age = android.widget.TextView(this)
                age.text = MiniGames.learnAges(game)
                age.textSize = 13f
                age.setTypeface(null, android.graphics.Typeface.BOLD)
                age.setTextColor(Color.WHITE)
                age.gravity = Gravity.CENTER
                age.setPadding(dp(10), dp(3), dp(10), dp(3))
                val pill = GradientDrawable()
                pill.setColor(Color.parseColor("#7C5CFF"))
                pill.cornerRadius = dp(12).toFloat()
                age.background = pill
                val alp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                alp.topMargin = dp(4)
                cell.addView(age, alp)
                val stageText = android.widget.TextView(this)
                stageText.textSize = 12f
                stageText.setTextColor(Color.parseColor("#5C5675"))
                stageText.gravity = Gravity.CENTER
                cell.addView(stageText)
                stageLabels[game] = stageText
                cell.setOnClickListener(openGame)
                val clp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                clp.setMargins(dp(8), dp(8), dp(8), dp(10))
                line.addView(cell, clp)
            }
            column.addView(
                line,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            )
        }

        val scroll = android.widget.ScrollView(this)
        scroll.addView(column, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val back = IconButtonView(this, IconButtonView.BACK, Color.parseColor("#9A8FC0"))
        back.setOnClickListener { finish() }
        val blp = FrameLayout.LayoutParams(dp(56), dp(56), Gravity.TOP or Gravity.START)
        blp.setMargins(dp(12), dp(36), dp(12), dp(12))
        root.addView(back, blp)
        setContentView(root)
        Edge.apply(this)
    }
}

private class GameTileView(context: Context, private val game: Int) : View(context) {

    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var clock = 0f
    private var running = false
    private var last = 0L
    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            val now = SystemClock.uptimeMillis()
            clock += ((now - last) / 1000f).coerceIn(0f, 0.05f)
            last = now
            invalidate()
            postOnAnimation(this)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        last = SystemClock.uptimeMillis()
        postOnAnimation(ticker)
    }

    override fun onDetachedFromWindow() {
        running = false
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    private fun tileText(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = size
        paint.isFakeBoldText = true
        c.drawText(text, x, y + size * 0.35f, paint)
        paint.isFakeBoldText = false
        paint.textAlign = Paint.Align.LEFT
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val s = min(w, h)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(34, 0, 0, 0)
        rect.set(4f * d, 8f * d, w - 4f * d, h)
        canvas.drawRoundRect(rect, 28f * d, 28f * d, paint)
        paint.color = Color.WHITE
        rect.set(0f, 0f, w - 4f * d, h - 6f * d)
        canvas.drawRoundRect(rect, 28f * d, 28f * d, paint)

        val cx = (w - 4f * d) / 2f
        val cy = (h - 6f * d) / 2f
        val bob = sin(clock * 2.5f + game) * s * 0.02f
        when (game) {
            MiniGames.GAME_BUBBLES -> {
                val spots = arrayOf(
                    floatArrayOf(-0.22f, 0.12f, 0.2f), floatArrayOf(0.2f, -0.12f, 0.15f), floatArrayOf(0.22f, 0.24f, 0.1f)
                )
                for ((i, sp) in spots.withIndex()) {
                    val color = PALETTE[i]
                    val x = cx + sp[0] * s
                    val y = cy + sp[1] * s + bob * (i + 1)
                    paint.style = Paint.Style.FILL
                    paint.color = withAlpha(color, 110)
                    canvas.drawCircle(x, y, sp[2] * s, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 3f * d
                    paint.color = withAlpha(color, 235)
                    canvas.drawCircle(x, y, sp[2] * s, paint)
                }
            }
            MiniGames.GAME_SHAPES -> {
                drawShape(canvas, paint, 0, cx - 0.26f * s, cy + bob, 0.15f * s, PALETTE[0], false, d)
                drawShape(canvas, paint, 2, cx + 0.04f * s, cy - bob, 0.16f * s, PALETTE[2], false, d)
                drawShape(canvas, paint, 3, cx + 0.28f * s, cy + bob, 0.15f * s, PALETTE[3], false, d)
            }
            MiniGames.GAME_GHOST_BUBBLES -> {
                drawCuteGhost(canvas, paint, cx - 0.1f * s, cy + 0.12f * s + bob, 0.17f * s, clock, 0f)
                paint.style = Paint.Style.FILL
                paint.color = withAlpha(Color.parseColor("#FFC93C"), 150)
                canvas.drawCircle(cx + 0.22f * s, cy - 0.16f * s - bob, 0.15f * s, paint)
                drawShape(canvas, paint, 3, cx + 0.22f * s, cy - 0.16f * s - bob, 0.08f * s, Color.parseColor("#FF8A2B"), false, d)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f * d
                paint.color = withAlpha(PALETTE[1], 235)
                canvas.drawCircle(cx - 0.18f * s, cy - 0.22f * s + bob, 0.1f * s, paint)
                paint.style = Paint.Style.FILL
            }
            MiniGames.GAME_BUTTERFLY -> {
                drawButterfly(canvas, paint, cx, cy + bob, 0.26f * s, PALETTE[0], clock * 6f)
                drawButterfly(canvas, paint, cx - 0.28f * s, cy - 0.2f * s - bob, 0.14f * s, PALETTE[1], clock * 7f + 1f)
            }
            MiniGames.GAME_PEEKABOO -> {
                drawCuteGhost(canvas, paint, cx, cy - 0.04f * s + bob, 0.15f * s, clock, 0f)
                drawCloud(canvas, paint, cx, cy + 0.2f * s, 0.62f * s)
            }
            MiniGames.GAME_BALL -> drawBall(canvas, paint, 1, cx, cy + bob, 0.22f * s, 0, clock * 60f)
            MiniGames.GAME_WHICH -> {
                drawShape(canvas, paint, 0, cx - 0.26f * s, cy + bob, 0.13f * s, PALETTE[0], false, d)
                drawShape(canvas, paint, 1, cx, cy - bob, 0.12f * s, PALETTE[1], false, d)
                drawShape(canvas, paint, 2, cx + 0.26f * s, cy + bob, 0.13f * s, PALETTE[2], false, d)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.color = Color.parseColor("#FFC93C")
                canvas.drawCircle(cx - 0.26f * s, cy + bob, 0.19f * s, paint)
                paint.style = Paint.Style.FILL
            }
            MiniGames.GAME_ANIMALS -> {
                drawAnimal(canvas, paint, 2, cx - 0.12f * s, cy + 0.04f * s + bob, 0.2f * s)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.5f * d
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#7C5CFF")
                for (n in 0 until 2) {
                    helperRect.set(cx + 0.18f * s, cy - 0.26f * s - n * 0.06f * s, cx + 0.34f * s + n * 0.1f * s, cy - 0.04f * s + n * 0.06f * s)
                    canvas.drawArc(helperRect, -50f, 100f, false, paint)
                }
                paint.style = Paint.Style.FILL
            }
            MiniGames.GAME_BAND -> {
                paint.style = Paint.Style.FILL
                paint.color = PALETTE[0]
                helperRect.set(cx - 0.3f * s, cy + 0.04f * s + bob, cx + 0.1f * s, cy + 0.3f * s + bob)
                canvas.drawRoundRect(helperRect, 6f * d, 6f * d, paint)
                paint.color = Color.parseColor("#FFF3D6")
                helperRect.set(cx - 0.3f * s, cy - 0.04f * s + bob, cx + 0.1f * s, cy + 0.12f * s + bob)
                canvas.drawOval(helperRect, paint)
                paint.color = Color.parseColor("#FFC93C")
                canvas.drawCircle(cx + 0.22f * s, cy - 0.14f * s - bob, 0.1f * s, paint)
                helperPath.reset()
                helperPath.moveTo(cx + 0.1f * s, cy - 0.14f * s - bob)
                helperPath.lineTo(cx + 0.34f * s, cy - 0.14f * s - bob)
                helperPath.lineTo(cx + 0.38f * s, cy + 0.06f * s - bob)
                helperPath.lineTo(cx + 0.06f * s, cy + 0.06f * s - bob)
                helperPath.close()
                canvas.drawPath(helperPath, paint)
                paint.color = PALETTE[1]
                canvas.drawCircle(cx - 0.16f * s, cy - 0.2f * s - bob, 0.045f * s, paint)
            }
            MiniGames.GAME_TWINS -> {
                drawBookItem(canvas, paint, 0, cx - 0.27f * s, cy + bob, 0.1f * s)
                drawBookItem(canvas, paint, 1, cx, cy - bob, 0.1f * s)
                drawBookItem(canvas, paint, 0, cx + 0.27f * s, cy + bob, 0.1f * s)
            }
            MiniGames.GAME_BALLPIT -> {
                val cols = intArrayOf(0, 1, 2, 3, 4)
                for ((k, ci) in cols.withIndex()) {
                    val bx = cx + (k - 2) * 0.2f * s
                    val by = cy + 0.14f * s - (if (k % 2 == 0) 0.02f else 0.16f) * s + bob * (if (k % 2 == 0) 1 else -1)
                    paint.style = Paint.Style.FILL
                    paint.color = PALETTE[ci % PALETTE.size]
                    canvas.drawCircle(bx, by, 0.12f * s, paint)
                    paint.color = Color.argb(80, 255, 255, 255)
                    canvas.drawCircle(bx - 0.04f * s, by - 0.05f * s, 0.035f * s, paint)
                }
            }
            MiniGames.GAME_CARS -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#4A4A5C")
                helperRect.set(cx - 0.22f * s, cy - 0.38f * s, cx + 0.22f * s, cy + 0.38f * s)
                canvas.drawRoundRect(helperRect, 6f * d, 6f * d, paint)
                paint.color = Color.WHITE
                canvas.drawRect(cx - 0.012f * s, cy - 0.34f * s, cx + 0.012f * s, cy - 0.2f * s, paint)
                canvas.drawRect(cx - 0.012f * s, cy - 0.1f * s, cx + 0.012f * s, cy + 0.04f * s, paint)
                paint.color = PALETTE[1]
                helperRect.set(cx - 0.12f * s, cy + 0.02f * s + bob, cx + 0.12f * s, cy + 0.34f * s + bob)
                canvas.drawRoundRect(helperRect, 0.06f * s, 0.06f * s, paint)
                paint.color = Color.parseColor("#9ED8FF")
                helperRect.set(cx - 0.085f * s, cy + 0.07f * s + bob, cx + 0.085f * s, cy + 0.15f * s + bob)
                canvas.drawRoundRect(helperRect, 4f * d, 4f * d, paint)
            }
            MiniGames.GAME_LEARN_HUB -> {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#2E7D5B")
                helperRect.set(cx - 0.4f * s, cy - 0.3f * s + bob, cx + 0.4f * s, cy + 0.26f * s + bob)
                canvas.drawRoundRect(helperRect, 8f * d, 8f * d, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f * d
                paint.color = Color.parseColor("#B07A47")
                canvas.drawRoundRect(helperRect, 8f * d, 8f * d, paint)
                tileText(canvas, "1 2 3", cx, cy - 0.08f * s + bob, 0.22f * s, Color.WHITE)
                tileText(canvas, "+ = ?", cx, cy + 0.13f * s + bob, 0.15f * s, Color.parseColor("#FFE27A"))
            }
            MiniGames.GAME_LEARN_COUNT -> {
                for (i in 0 until 3) {
                    val x = cx + (i - 1) * 0.28f * s
                    drawBookItem(canvas, paint, 0, x, cy - 0.08f * s + bob * (i + 1), 0.085f * s)
                    tileText(canvas, (i + 1).toString(), x, cy + 0.18f * s, 0.16f * s, PALETTE[i])
                }
            }
            MiniGames.GAME_LEARN_MORE -> {
                drawBookItem(canvas, paint, 1, cx - 0.28f * s, cy + bob, 0.1f * s)
                tileText(canvas, ">", cx, cy - bob, 0.2f * s, Color.parseColor("#E5A91E"))
                drawBookItem(canvas, paint, 1, cx + 0.2f * s, cy - 0.1f * s + bob, 0.075f * s)
                drawBookItem(canvas, paint, 1, cx + 0.34f * s, cy - 0.1f * s - bob, 0.075f * s)
                drawBookItem(canvas, paint, 1, cx + 0.27f * s, cy + 0.08f * s + bob, 0.075f * s)
            }
            MiniGames.GAME_LEARN_PICK -> {
                drawBookItem(canvas, paint, 2, cx - 0.3f * s, cy - 0.04f * s + bob, 0.085f * s)
                drawBookItem(canvas, paint, 2, cx - 0.12f * s, cy - 0.04f * s - bob, 0.085f * s)
                drawBookItem(canvas, paint, 2, cx - 0.21f * s, cy + 0.15f * s + bob, 0.085f * s)
                paint.style = Paint.Style.FILL
                paint.color = PALETTE[0]
                canvas.drawCircle(cx + 0.24f * s, cy + bob, 0.17f * s, paint)
                tileText(canvas, "?", cx + 0.24f * s, cy + bob, 0.24f * s, Color.WHITE)
            }
            MiniGames.GAME_LEARN_ORDER -> {
                for (i in 0 until 3) {
                    val x = cx + (i - 1) * 0.3f * s
                    paint.style = Paint.Style.FILL
                    paint.color = PALETTE[i]
                    canvas.drawCircle(x, cy + bob * (i - 1), 0.12f * s, paint)
                    tileText(canvas, (i + 1).toString(), x, cy + bob * (i - 1), 0.17f * s, Color.WHITE)
                }
            }
            MiniGames.GAME_LEARN_ADD -> {
                tileText(canvas, "2 + 1", cx, cy - 0.05f * s + bob, 0.27f * s, PALETTE[1])
                tileText(canvas, "= 3", cx, cy + 0.2f * s - bob, 0.2f * s, PALETTE[3])
            }
            MiniGames.GAME_LEARN_SUB -> {
                tileText(canvas, "3 − 1", cx, cy - 0.05f * s + bob, 0.27f * s, PALETTE[0])
                tileText(canvas, "= 2", cx, cy + 0.2f * s - bob, 0.2f * s, PALETTE[2])
            }
            else -> {
                for (i in 0 until 3) {
                    val x = cx + (i - 1) * 0.3f * s
                    paint.style = Paint.Style.FILL
                    paint.color = PALETTE[i]
                    helperPath.reset()
                    helperPath.moveTo(x - 0.11f * s, cy + 0.02f * s)
                    helperPath.lineTo(x + 0.11f * s, cy + 0.02f * s)
                    helperPath.lineTo(x + 0.08f * s, cy + 0.24f * s)
                    helperPath.lineTo(x - 0.08f * s, cy + 0.24f * s)
                    helperPath.close()
                    canvas.drawPath(helperPath, paint)
                    canvas.drawCircle(x, cy - 0.1f * s + bob * (i + 1), 0.07f * s, paint)
                }
            }
        }
    }
}

private fun gameBackground(): GradientDrawable =
    GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(Color.parseColor("#BDE6FF"), Color.parseColor("#F5F3FF"))
    )

/** The small games as big picture cards, three in a row. */
class MiniGamesActivity : Activity() {

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        root.background = gameBackground()

        val games = intArrayOf(
            MiniGames.GAME_LEARN_HUB, MiniGames.GAME_PEEKABOO, MiniGames.GAME_BALLPIT, MiniGames.GAME_CARS, MiniGames.GAME_BUBBLES, MiniGames.GAME_GHOST_BUBBLES,
            MiniGames.GAME_SHAPES, MiniGames.GAME_WHICH,
            MiniGames.GAME_COLORS, MiniGames.GAME_TWINS,
            MiniGames.GAME_BUTTERFLY, MiniGames.GAME_BALL,
            MiniGames.GAME_BAND, MiniGames.GAME_ANIMALS
        )
        val dm = resources.displayMetrics
        val rows = (games.size + 2) / 3
        val side = max(dp(76), min(min((dm.widthPixels - dp(48)) / 3, (dm.heightPixels - dp(150)) / rows - dp(12)), dp(150)))

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER
        column.setPadding(0, dp(80), 0, dp(16))
        for (r in 0 until rows) {
            val line = LinearLayout(this)
            line.orientation = LinearLayout.HORIZONTAL
            line.gravity = Gravity.CENTER
            for (c in 0 until 3) {
                val index = r * 3 + c
                if (index >= games.size) continue
                val game = games[index]
                val tile = GameTileView(this, game)
                tile.setOnClickListener {
                    if (game == MiniGames.GAME_LEARN_HUB) {
                        startActivity(Intent(this, LearnActivity::class.java))
                    } else {
                        startActivity(Intent(this, MiniGameActivity::class.java).putExtra(MiniGameActivity.EXTRA_GAME, game))
                    }
                }
                val lp = LinearLayout.LayoutParams(side, side)
                lp.setMargins(dp(5), dp(6), dp(5), dp(6))
                line.addView(tile, lp)
            }
            column.addView(
                line,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            )
        }
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        val back = IconButtonView(this, IconButtonView.BACK, Color.parseColor("#9A8FC0"))
        back.setOnClickListener { finish() }
        val blp = FrameLayout.LayoutParams(dp(56), dp(56), Gravity.TOP or Gravity.START)
        blp.setMargins(dp(12), dp(36), dp(12), dp(12))
        root.addView(back, blp)
        setContentView(root)
        Edge.apply(this)
    }
}

/** One of the small games, full screen. */
class MiniGameActivity : Activity() {

    companion object {
        const val EXTRA_GAME = "game"
    }

    private var rounds = 0
    private var mood = Music.NONE

    /** Leaving a game is a natural break: after a few rounds a short ad may appear (spacing and daily limits apply). */
    private fun leave() {
        if (rounds >= 3) InterstitialAds.maybeShow(this) { finish() } else finish()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val game = intent.getIntExtra(EXTRA_GAME, MiniGames.GAME_BUBBLES)
        val view: GameView = when (game) {
            MiniGames.GAME_SHAPES -> DragMatchView(this, false)
            MiniGames.GAME_COLORS -> DragMatchView(this, true)
            MiniGames.GAME_COUNTING -> CountingView(this)
            MiniGames.GAME_DOCTOR -> DoctorView(this)
            MiniGames.GAME_CLASS -> ClassroomView(this)
            MiniGames.GAME_GHOST_BUBBLES -> GhostBubblesView(this)
            MiniGames.GAME_BUTTERFLY -> ButterflyView(this)
            MiniGames.GAME_BALL -> BallView(this)
            MiniGames.GAME_WHICH -> WhichShapeView(this)
            MiniGames.GAME_TWINS -> TwinsView(this)
            MiniGames.GAME_BAND -> BandView(this)
            MiniGames.GAME_ANIMALS -> AnimalSoundView(this)
            MiniGames.GAME_PEEKABOO -> PeekabooView(this)
            MiniGames.GAME_BALLPIT -> BallPitView(this)
            MiniGames.GAME_CARS -> CarsView(this)
            MiniGames.GAME_LEARN_COUNT, MiniGames.GAME_LEARN_MORE, MiniGames.GAME_LEARN_PICK,
            MiniGames.GAME_LEARN_ORDER, MiniGames.GAME_LEARN_ADD, MiniGames.GAME_LEARN_SUB -> LearnView(this, game)
            else -> BubblesView(this)
        }
        // The instruments and animal-sounds games make their own sounds, so they get no background music.
        mood = when (game) {
            MiniGames.GAME_BAND, MiniGames.GAME_ANIMALS,
            MiniGames.GAME_LEARN_COUNT, MiniGames.GAME_LEARN_ORDER, MiniGames.GAME_BALLPIT -> Music.NONE // these play their own sounds
            MiniGames.GAME_BUBBLES, MiniGames.GAME_GHOST_BUBBLES, MiniGames.GAME_BALL,
            MiniGames.GAME_BUTTERFLY -> Music.SUNNY
            MiniGames.GAME_SHAPES, MiniGames.GAME_COLORS, MiniGames.GAME_WHICH,
            MiniGames.GAME_COUNTING, MiniGames.GAME_CLASS, MiniGames.GAME_LEARN_MORE, MiniGames.GAME_LEARN_PICK,
            MiniGames.GAME_LEARN_ADD, MiniGames.GAME_LEARN_SUB -> Music.CALM
            else -> Music.PLAYFUL
        }
        view.onRound = {
            rounds += 1
            MiniGames.roundDone(this, game)
            // right answers and finished rounds get applause and a spoken "bravo"; the instrument games keep their jingle
            if (game == MiniGames.GAME_BAND || game == MiniGames.GAME_ANIMALS) Music.win(this) else Cheer.roundDone(this)
        }
        view.onStar = {
            Album.unlock(this, "discover_golden_bubble")
            MiniGames.goldenStar(this)
        }
        view.onProgress = { animal -> Album.animalHit(this, animal) }

        val root = FrameLayout(this)
        root.addView(
            view,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        val back = IconButtonView(this, IconButtonView.BACK, Color.parseColor("#9A8FC0"))
        back.setOnClickListener { leave() }
        val blp = FrameLayout.LayoutParams(dp(56), dp(56), Gravity.TOP or Gravity.START)
        blp.setMargins(dp(12), dp(36), dp(12), dp(12))
        root.addView(back, blp)
        setContentView(root)
        Edge.apply(this)
        InterstitialAds.preload(this)
        Cheer.warmUp(this)
    }

    override fun onResume() {
        super.onResume()
        Music.start(this, mood)
    }

    override fun onPause() {
        Music.stop()
        super.onPause()
    }

    override fun onDestroy() {
        Music.stop()
        super.onDestroy()
    }
}
