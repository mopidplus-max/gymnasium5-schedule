package ru.gymnasium5.schedule

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class ThemedBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var theme: ThemeSpec? = null
    private var accent: Int = Color.WHITE
    private var phase = 0f
    private var animator: ValueAnimator? = null
    private var stars: FloatArray = FloatArray(0)
    private var petals: Array<FloatArray> = emptyArray()

    private fun animatedStyle(style: BgStyle?): Boolean = when (style) {
        BgStyle.GLASS, BgStyle.AURORA, BgStyle.SAKURA, BgStyle.OCEAN,
        BgStyle.NEON, BgStyle.KAWAII -> true
        else -> false
    }

    fun apply(theme: ThemeSpec, accent: Int) {
        this.theme = theme
        this.accent = accent
        if (stars.isEmpty() || petals.isEmpty()) {
            val rnd = Random(11)
            stars = FloatArray(160) { rnd.nextFloat() }
            petals = Array(18) {
                floatArrayOf(
                    rnd.nextFloat(),
                    rnd.nextFloat(),
                    8f + rnd.nextFloat() * 14f,
                    0.4f + rnd.nextFloat() * 0.9f,
                    rnd.nextFloat() * PI.toFloat() * 2f
                )
            }
        }
        restartAnimation()
        invalidate()
    }

    private fun restartAnimation() {
        animator?.cancel()
        animator = null
        if (!animatedStyle(theme?.style)) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 22000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animator == null) restartAnimation()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (stars.isEmpty()) {
            val rnd = Random(11)
            stars = FloatArray(160) { rnd.nextFloat() }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val t = theme ?: return
        drawBase(canvas, t)
        when (t.style) {
            BgStyle.MINECRAFT -> drawMinecraft(canvas, t)
            BgStyle.GLASS -> drawGlass(canvas, t)
            BgStyle.NEON -> drawNeon(canvas, t)
            BgStyle.PAPER -> drawPaper(canvas)
            BgStyle.ACADEMIA -> drawAcademia(canvas, t)
            BgStyle.KAWAII -> drawKawaii(canvas, t)
            BgStyle.TERMINAL -> drawTerminal(canvas, t)
            BgStyle.AURORA -> drawAurora(canvas, t)
            BgStyle.SUNSET -> drawSunset(canvas, t)
            BgStyle.MINIMAL -> drawMinimal(canvas, t)
            BgStyle.SAKURA -> drawSakura(canvas, t)
            BgStyle.OCEAN -> drawOcean(canvas, t)
        }
        if (t.dark) drawVignette(canvas)
    }

    private fun drawBase(canvas: Canvas, t: ThemeSpec) {
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            t.bgTop, t.bgBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    private fun radial(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
        if (radius <= 0f) return
        paint.shader = RadialGradient(
            cx, cy, radius,
            color.withAlpha(alpha), color.withAlpha(0), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null
    }

    private fun drawVignette(canvas: Canvas) {
        val radius = max(width, height) * 0.9f
        val cx = width / 2f
        val cy = height / 2f
        paint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, 0x55000000),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    // ---------------------------------------------------------------- styles

    private fun drawMinecraft(canvas: Canvas, t: ThemeSpec) {
        val cell = dpf(30f)
        val cols = (width / cell).toInt() + 1
        val rows = (height / cell).toInt() + 1
        for (x in 0 until cols) {
            for (y in 0 until rows) {
                val hash = (x * 73856093) xor (y * 19349663) xor 0x5f3759df
                val shade = when (hash and 7) {
                    0 -> 0x18FFFFFF
                    1 -> 0x22000000
                    2 -> 0x0E000000
                    else -> 0
                }
                if (shade != 0) {
                    paint.color = shade
                    canvas.drawRect(
                        x * cell + dpf(2f), y * cell + dpf(2f),
                        (x + 1) * cell - dpf(2f), (y + 1) * cell - dpf(2f), paint
                    )
                }
            }
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dpf(1f)
        paint.color = 0x11000000
        var x = 0f
        while (x < width) {
            canvas.drawLine(x, 0f, x, height.toFloat(), paint)
            x += cell
        }
        var y = 0f
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, paint)
            y += cell
        }
        paint.style = Paint.Style.FILL

        // grass block strip at the very top
        paint.shader = LinearGradient(
            0f, 0f, 0f, dpf(120f),
            t.accent.withAlpha(46), t.accent.withAlpha(0), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), dpf(120f), paint)
        paint.shader = null
    }

    private fun drawGlass(canvas: Canvas, t: ThemeSpec) {
        val colors = intArrayOf(
            accent, 0xFFFF6FD8.toInt(), 0xFF6C63FF.toInt(), 0xFF4ADEDE.toInt()
        )
        val baseR = max(width, height) * 0.46f
        for (i in colors.indices) {
            val a = phase * 2f * PI.toFloat() + i * 1.9f
            val cx = width * (0.5f + 0.34f * cos(a))
            val cy = height * (0.45f + 0.3f * sin(a * 1.27f + i))
            radial(canvas, cx, cy, baseR, colors[i], if (i == 0) 105 else 78)
        }
        paint.shader = LinearGradient(
            0f, 0f, width * 0.9f, height * 0.6f,
            intArrayOf(0x24FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dpf(36f)
        paint.color = 0x0CFFFFFF
        canvas.drawLine(-dpf(40f), height * 0.7f, width * 0.8f, -dpf(40f), paint)
        paint.strokeWidth = dpf(14f)
        paint.color = 0x10FFFFFF
        canvas.drawLine(-dpf(60f), height * 0.9f, width.toFloat(), height * 0.25f, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawNeon(canvas: Canvas, t: ThemeSpec) {
        val horizon = height * 0.62f
        radial(canvas, width * 0.5f, horizon, width * 0.7f, accent, 46)
        radial(canvas, width * 0.85f, height * 0.1f, width * 0.45f, 0xFFFF2D95.toInt(), 30)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dpf(1f)
        paint.color = accent.withAlpha(42)
        val cx = width / 2f
        for (i in -10..10) {
            val x = width / 2f + i * (width / 7f)
            canvas.drawLine(cx, horizon, x, height.toFloat(), paint)
        }
        var y = horizon
        var step = dpf(5f)
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, paint)
            y += step
            step *= 1.42f
        }
        paint.strokeWidth = dpf(2f)
        paint.color = accent.withAlpha(if (phase > 0.5f) 120 else 80)
        canvas.drawLine(0f, horizon, width.toFloat(), horizon, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawPaper(canvas: Canvas) {
        val lineColor = 0x66A9C4DA
        paint.color = lineColor
        var y = dpf(96f)
        while (y < height) {
            canvas.drawRect(0f, y, width.toFloat(), y + dpf(1f), paint)
            y += dpf(32f)
        }
        paint.color = 0x55D98A8A
        canvas.drawRect(dpf(46f), 0f, dpf(47f), height.toFloat(), paint)
        paint.color = 0x22D98A8A
        canvas.drawRect(dpf(40f), 0f, dpf(41f), height.toFloat(), paint)
    }

    private fun drawAcademia(canvas: Canvas, t: ThemeSpec) {
        radial(canvas, width * 0.3f, height * 0.2f, width * 0.8f, t.accent, 22)
        paint.color = 0x0AFFFFFF
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dpf(1f)
        var x = -height.toFloat()
        while (x < width) {
            canvas.drawLine(x, 0f, x + height.toFloat(), height.toFloat(), paint)
            x += dpf(52f)
        }
        paint.style = Paint.Style.FILL
        paint.color = t.accent.withAlpha(70)
        canvas.drawRect(0f, dpf(14f), width.toFloat(), dpf(15f), paint)
        canvas.drawRect(0f, height - dpf(15f), width.toFloat(), height - dpf(14f), paint)
    }

    private fun drawKawaii(canvas: Canvas, t: ThemeSpec) {
        radial(canvas, width * 0.15f, height * 0.2f, width * 0.7f, 0xFFFFB8D9.toInt(), 60)
        radial(canvas, width * 0.9f, height * 0.75f, width * 0.75f, 0xFF9FD8FF.toInt(), 55)
        radial(canvas, width * 0.55f, height * 0.45f, width * 0.5f, 0xFFFFFFFF.toInt(), 40)
        val rnd = Random(5)
        for (i in 0 until 14) {
            val bx = ((rnd.nextFloat() + phase * 0.02f * (0.5f + i % 3)) % 1f) * width
            val by = rnd.nextFloat() * height
            val r = dpf(3f + rnd.nextFloat() * 6f)
            paint.color = if (i % 2 == 0) accent.withAlpha(70) else 0x88FFFFFF.toInt()
            canvas.drawCircle(bx, by, r, paint)
        }
    }

    private fun drawTerminal(canvas: Canvas, t: ThemeSpec) {
        radial(canvas, width * 0.5f, height * 0.8f, width * 0.9f, accent, 34)
        paint.color = 0x1200FF66
        var y = 0f
        while (y < height) {
            canvas.drawRect(0f, y, width.toFloat(), y + dpf(1f), paint)
            y += dpf(4f)
        }
        paint.color = accent.withAlpha(if (phase > 0.5f) 150 else 40)
        canvas.drawRect(width - dpf(26f), dpf(24f), width - dpf(16f), dpf(36f), paint)
        paint.color = 0x22000000
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawAurora(canvas: Canvas, t: ThemeSpec) {
        val rnd = Random(11)
        paint.color = 0xCCFFFFFF.toInt()
        for (i in 0 until 60) {
            val x = rnd.nextFloat() * width
            val y = rnd.nextFloat() * height
            canvas.drawCircle(x, y, dpf(0.6f + rnd.nextFloat()), paint)
        }
        val ribbons = intArrayOf(accent, 0xFF7C9CFF.toInt(), 0xFFD07CFF.toInt())
        for (i in 0 until 3) {
            val path = Path()
            val baseY = height * (0.2f + 0.16f * i)
            path.moveTo(-width * 0.1f, baseY)
            var x = -width * 0.1f
            val step = width / 18f
            while (x <= width * 1.1f) {
                val wobble = sin((x / width) * 4.2f + phase * 6f + i * 1.4f) * height * 0.055f
                path.lineTo(x, baseY + wobble)
                x += step
            }
            path.lineTo(width * 1.1f, baseY + height * 0.32f)
            path.lineTo(-width * 0.1f, baseY + height * 0.32f)
            path.close()
            paint.shader = LinearGradient(
                0f, baseY - height * 0.05f, 0f, baseY + height * 0.3f,
                intArrayOf(0x00FFFFFF, ribbons[i].withAlpha(85), ribbons[i].withAlpha(5)),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, paint)
            paint.shader = null
        }
        paint.color = 0x22000000
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawSunset(canvas: Canvas, t: ThemeSpec) {
        val sunX = width * 0.72f
        val sunY = height * 0.2f
        val sunR = minOf(width * 0.34f, dpf(150f))
        radial(canvas, sunX, sunY, sunR * 1.9f, 0xFFFF8A50.toInt(), 70)
        paint.shader = LinearGradient(
            sunX, sunY - sunR, sunX, sunY + sunR,
            intArrayOf(0xFFFFE38A.toInt(), 0xFFFF7A59.toInt(), 0xFFE94560.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sunX, sunY, sunR, paint)
        paint.shader = null
        // retro sun slits
        paint.color = t.bgTop
        var i = 0
        while (i < 5) {
            val y = sunY + sunR * (0.12f + i * 0.17f)
            val h = sunR * (0.035f + i * 0.018f)
            canvas.drawRect(sunX - sunR, y, sunX + sunR, y + h, paint)
            i++
        }
        // perspective grid
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dpf(1f)
        paint.color = accent.withAlpha(38)
        val horizon = height * 0.66f
        for (k in -8..8) {
            canvas.drawLine(width / 2f, horizon, width / 2f + k * width / 5f, height.toFloat(), paint)
        }
        var y = horizon
        var step = dpf(6f)
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, paint)
            y += step
            step *= 1.45f
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawMinimal(canvas: Canvas, t: ThemeSpec) {
        paint.color = 0x14000000
        canvas.drawRect(width * 0.33f, 0f, width * 0.33f + dpf(1f), height.toFloat(), paint)
        canvas.drawRect(width * 0.66f, 0f, width * 0.66f + dpf(1f), height.toFloat(), paint)
        canvas.drawRect(0f, height * 0.3f, width.toFloat(), height * 0.3f + dpf(1f), paint)
        canvas.drawRect(0f, height * 0.7f, width.toFloat(), height * 0.7f + dpf(1f), paint)
        paint.color = t.accent.withAlpha(190)
        canvas.drawRect(0f, 0f, width.toFloat(), dpf(2f), paint)
    }

    private fun drawSakura(canvas: Canvas, t: ThemeSpec) {
        radial(canvas, width * 0.1f, height * 0.15f, width * 0.8f, 0xFFFFC3D9.toInt(), 60)
        radial(canvas, width.toFloat(), height * 0.9f, width * 0.7f, 0xFFFFFFFF.toInt(), 50)
        for (p in petals) {
            val speed = p[3]
            val y = ((p[1] + phase * speed) % 1.12f) * height - dpf(20f)
            val x = p[0] * width + sin(phase * 2f * PI.toFloat() + p[4]) * dpf(18f)
            val size = dpf(p[2])
            canvas.save()
            canvas.rotate(phase * 360f * speed + p[4] * 60f, x, y)
            paint.color = if (p[0] > 0.5f) accent.withAlpha(90) else 0xCCFFFFFF.toInt()
            canvas.drawOval(x - size / 2f, y - size / 4f, x + size / 2f, y + size / 4f, paint)
            canvas.restore()
        }
    }

    private fun drawOcean(canvas: Canvas, t: ThemeSpec) {
        radial(canvas, width * 0.2f, -height * 0.1f, width * 0.9f, 0xFF9BEBFF.toInt(), 40)
        val baseLevels = floatArrayOf(0.56f, 0.68f, 0.8f)
        for (i in 0 until 3) {
            val path = Path()
            val baseY = height * baseLevels[i]
            val amp = height * (0.025f + i * 0.012f)
            path.moveTo(0f, height.toFloat())
            path.lineTo(0f, baseY)
            var x = 0f
            val step = width / 24f
            while (x <= width) {
                val y = baseY + sin((x / width) * 2f * PI.toFloat() * 1.4f + phase * 4f + i) * amp
                path.lineTo(x, y)
                x += step
            }
            path.lineTo(width.toFloat(), height.toFloat())
            path.close()
            paint.color = if (i == 0) accent.withAlpha(30) else 0xFF02243A.toInt().withAlpha(120 + i * 30)
            canvas.drawPath(path, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dpf(1.4f)
            paint.color = accent.withAlpha(70 - i * 15)
            canvas.drawPath(path, paint)
            paint.style = Paint.Style.FILL
        }
        val rnd = Random(9)
        for (i in 0 until 22) {
            val x = rnd.nextFloat() * width
            val speed = 0.2f + rnd.nextFloat() * 0.4f
            val progress = ((rnd.nextFloat() + phase * speed) % 1f)
            val y = height * (1f - progress)
            val r = dpf(0.8f + rnd.nextFloat() * 2.2f)
            paint.color = 0x55FFFFFF
            canvas.drawCircle(x, y, r, paint)
        }
    }

    private fun dpf(value: Float): Float = value * resources.displayMetrics.density
}
