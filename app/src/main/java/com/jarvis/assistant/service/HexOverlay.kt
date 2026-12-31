package com.jarvis.assistant.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.jarvis.assistant.ui.orb.OrbState
import kotlin.math.*

/** Animated orb with an RGB line that rises from the bottom of the screen while Jarvis is active. */
class HexOverlay(private val context: Context, private val onTap: () -> Unit) {
    private val windows = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: OrbView? = null

    fun update(state: OrbState, level: Float, hidden: Boolean) {
        if (state == OrbState.STANDBY || hidden || !Settings.canDrawOverlays(context)) {
            remove()
            return
        }
        val v = view ?: OrbView(context).also { created ->
            val density = context.resources.displayMetrics.density
            val size = (220 * density).toInt()
            val params = WindowManager.LayoutParams(
                (300 * density).toInt(), size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
            params.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            created.setOnClickListener { onTap() }
            if (runCatching { windows.addView(created, params) }.isFailure) return
            created.translationY = size.toFloat()
            created.animate().translationY(0f).setDuration(450).start()
            view = created
        }
        v.state = state
        v.level = level.coerceIn(0f, 1f)
    }

    private fun remove() {
        view?.let { runCatching { windows.removeView(it) } }
        view = null
    }
}

private class OrbView(context: Context) : View(context) {
    var state = OrbState.LISTENING
    var level = 0f
    private val frames: List<Bitmap> = OrbFrames.get(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val box = RectF()
    private var frame = 0f
    private var last = 0L
    private var spokenMs = 0L
    private var heardAt = 0L
    private val colors = intArrayOf(
        0xFF00E5FF.toInt(), 0xFF3D5AFE.toInt(), 0xFFD500F9.toInt(), 0xFFFF1744.toInt(),
        0xFFFFC400.toInt(), 0xFF00E676.toInt(), 0xFF00E5FF.toInt()
    )
    private val ticker = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1000
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener { invalidate() }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ticker.start()
    }

    override fun onDetachedFromWindow() {
        ticker.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        val step = if (last == 0L) 0L else (now - last).coerceAtMost(100L)
        val dt = step / 1000f
        // Loading = the user has finished speaking and the reply has not started, or a task is running.
        if (state == OrbState.SPEAKING) {
            spokenMs = 0L
            heardAt = 0L
        } else if (state == OrbState.LISTENING && level > 0.06f) {
            spokenMs += step
            if (spokenMs > 250L) heardAt = now
        } else if (heardAt != 0L && now - heardAt > 8000L) {
            spokenMs = 0L
            heardAt = 0L
        }
        val loading = state == OrbState.THINKING ||
            (state == OrbState.LISTENING && heardAt != 0L && now - heardAt > 600L)
        last = now
        val speed = if (state == OrbState.THINKING) 2f else 1f
        frame = (frame + dt * 15f * speed) % frames.size

        val grow = if (state == OrbState.SPEAKING) 1f + level * 0.12f else 1f
        val w = width * 0.9f * grow
        val h = w * 223f / 360f
        val cy = height * 0.46f
        box.set(width / 2f - w / 2f, cy - h / 2f, width / 2f + w / 2f, cy + h / 2f)
        if (!loading) c.drawBitmap(frames[frame.toInt()], null, box, paint)

        // Flowing RGB line, only while the reply is loading.
        if (!loading) return
        val unit = width / 300f
        val span = width * 0.88f
        val start = (width - span) / 2f
        val shift = (now % 1700L) / 1700f * span
        val y = height - 14f * unit
        val line = Paint(Paint.ANTI_ALIAS_FLAG)
        line.shader = LinearGradient(start + shift, 0f, start + shift + span, 0f, colors, null, Shader.TileMode.REPEAT)
        line.strokeCap = Paint.Cap.ROUND
        line.alpha = 90
        line.strokeWidth = 10f * unit
        c.drawLine(start, y, start + span, y, line)
        line.alpha = 255
        line.strokeWidth = 3f * unit
        c.drawLine(start, y, start + span, y, line)
    }
}

/** The animation frames, decoded once and reused each time the orb appears. */
private object OrbFrames {
    private var cache: List<Bitmap>? = null

    fun get(context: Context): List<Bitmap> = cache ?: (0 until 50).map { i ->
        context.assets.open("orb/%02d.webp".format(java.util.Locale.US, i)).use { BitmapFactory.decodeStream(it)!! }
    }.also { cache = it }
}
