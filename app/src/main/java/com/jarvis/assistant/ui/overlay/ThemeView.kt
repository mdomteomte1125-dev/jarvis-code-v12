package com.jarvis.assistant.ui.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

val THEME_NAMES = listOf("Edge glow", "Floating orb", "Waves", "Star sphere", "Rings", "Bars",
    "Aurora", "Spiral galaxy", "Liquid blob", "Radar")

/** Draws one animated assistant theme. Used by the screen overlay and the Settings preview. */
class ThemeView(context: Context) : View(context) {
    var theme = 0
    var level: () -> Float = { 0f }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val d = resources.displayMetrics.density

    private fun color(h: Float, a: Float) =
        Color.HSVToColor((a.coerceIn(0f, 1f) * 255).toInt(), floatArrayOf(((h % 360f) + 360f) % 360f, 0.75f, 1f))

    private fun fill(c: Canvas, x: Float, y: Float, r: Float, col: Int) {
        paint.style = Paint.Style.FILL
        paint.color = col
        c.drawCircle(x, y, r, paint)
    }

    private fun stroke(width: Float, col: Int) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.color = col
    }

    override fun onDraw(c: Canvas) {
        val t = (SystemClock.uptimeMillis() % 1_000_000L) / 1000f
        val v = 0.35f + 0.65f * level().coerceIn(0f, 1f) + 0.12f * sin(t * 3f)
        val w = width.toFloat()
        val h = height.toFloat()
        val x = w / 2f
        val r = min(w, h) * 0.14f
        val y = h - r * 1.8f
        when (theme) {
            0 -> for (i in 0..3) {
                stroke((5 + i * 6) * d * v, color(190f + i * 40 + t * 40, 0.3f))
                c.drawRoundRect(0f, 0f, w, h, 32 * d, 32 * d, paint)
            }
            1 -> for (i in 0..3) for (k in 3 downTo 1) {
                fill(c, x + cos(t * 2 + i * 1.6f) * r * 0.35f, y + sin(t * 2.4f + i * 1.6f) * r * 0.35f,
                    r * (0.4f + 0.2f * k) * (0.7f + v * 0.4f), color(190f + i * 45, 0.14f))
            }
            2 -> for (k in 0..3) {
                path.reset()
                for (i in 0..60) {
                    val px = w * i / 60f
                    val py = y + sin(i * 0.3f + t * (3 + k) + k) * r * 0.8f * v * sin(PI.toFloat() * i / 60f)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                stroke(3 * d, color(180f + k * 45, 0.85f))
                c.drawPath(path, paint)
            }
            3 -> for (i in 0 until 180) {
                val py = 1f - 2f * (i + 0.5f) / 180f
                val ring = sqrt(1f - py * py)
                val a = i * 2.4f + t
                val z = sin(a) * ring
                val size = r * (1f + 0.15f * v)
                fill(c, x + cos(a) * ring * size, y + py * size, (1.6f + z) * d, color(190f, 0.55f + z * 0.4f))
            }
            4 -> {
                for (i in 0..4) {
                    val p = (t * 0.5f + i / 5f) % 1f
                    stroke(3 * d, color(265f - i * 18, 1f - p))
                    c.drawCircle(x, y, r * (0.2f + p * 1.4f), paint)
                }
                fill(c, x, y, r * 0.4f * (0.8f + v * 0.4f), color(200f, 0.9f))
            }
            5 -> for (i in 0 until 19) {
                val bar = 8 * d + abs(sin(t * 4 + i * 0.7f)) * r * 1.6f * v * sin(PI.toFloat() * (i + 1) / 20f)
                val px = x + (i - 9) * 11 * d
                paint.style = Paint.Style.FILL
                paint.color = color(170f + i * 9, 0.95f)
                c.drawRoundRect(px - 3 * d, y - bar / 2, px + 3 * d, y + bar / 2, 3 * d, 3 * d, paint)
            }
            6 -> for (k in 0..3) {
                path.reset()
                path.moveTo(0f, h)
                for (i in 0..40) {
                    val px = w * i / 40f
                    path.lineTo(px, h - r * (0.7f + k * 0.25f) - sin(i * 0.18f + t * (1.2f + k * 0.4f) + k * 2) * r * 0.5f * v)
                }
                path.lineTo(w, h)
                path.close()
                paint.style = Paint.Style.FILL
                paint.color = color(130f + k * 45, 0.22f)
                c.drawPath(path, paint)
            }
            7 -> for (i in 0 until 160) {
                val a = i * 0.24f + t * 1.5f + (i % 3) * 2.09f
                val dist = r * 1.4f * i / 160f * (0.8f + v * 0.3f)
                fill(c, x + cos(a) * dist, y + sin(a) * dist * 0.6f, (1f + i % 4) * d * 0.8f, color(210f + i, 0.9f))
            }
            8 -> for (k in 0..2) {
                path.reset()
                for (i in 0..48) {
                    val a = i / 48f * 2f * PI.toFloat()
                    val size = r * (0.9f + 0.22f * v * sin(a * (3 + k) + t * (2 + k)))
                    val px = x + cos(a) * size
                    val py = y + sin(a) * size
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                paint.style = Paint.Style.FILL
                paint.color = color(285f + k * 35, 0.4f)
                c.drawPath(path, paint)
            }
            else -> {
                for (i in 1..3) {
                    stroke(1.5f * d, color(140f, 0.6f))
                    c.drawCircle(x, y, r * 0.4f * i, paint)
                }
                for (i in 0 until 24) {
                    val a = t * 3f - i * 0.06f
                    stroke(3 * d, color(140f, 0.8f - i * 0.033f))
                    c.drawLine(x, y, x + cos(a) * r * 1.2f, y + sin(a) * r * 1.2f, paint)
                }
                fill(c, x + r * 0.5f, y - r * 0.4f, 4 * d * v, color(100f, 1f))
            }
        }
        postInvalidateOnAnimation()
    }
}
