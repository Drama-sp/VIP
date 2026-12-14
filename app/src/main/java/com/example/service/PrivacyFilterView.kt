package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import com.example.data.PrivacyConfig
import com.example.data.PrivacyMaskMode
import kotlin.math.abs

/**
 * Hardware-accelerated non-touchable overlay Canvas that draws anti-peeping tempered glass
 * privacy louvers, directional side masks, perimeter vignettes, or full blackout without
 * blocking underlying apps (e.g. YouTube) or locking the screen.
 */
class PrivacyFilterView(context: Context) : View(context) {

    private var config: PrivacyConfig = PrivacyConfig()
    private var intensity: Float = 0f
    private var isBlackout: Boolean = false
    private var directionalBias: Float = 0f

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val louverPaint = Paint().apply {
        isAntiAlias = false
        strokeWidth = 2f
    }

    private var cachedWidth = 0
    private var cachedHeight = 0

    fun updateFilterState(
        config: PrivacyConfig,
        intensity: Float,
        isBlackout: Boolean,
        directionalBias: Float
    ) {
        val changed = this.config != config ||
            abs(this.intensity - intensity) > 0.005f ||
            this.isBlackout != isBlackout ||
            abs(this.directionalBias - directionalBias) > 0.01f

        this.config = config
        this.intensity = intensity.coerceIn(0f, 1f)
        this.isBlackout = isBlackout
        this.directionalBias = directionalBias.coerceIn(-1f, 1f)

        if (changed) {
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cachedWidth = w
        cachedHeight = h
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (config.isPaused || (intensity <= 0.005f && !isBlackout)) return

        if (isBlackout || config.manualBlackoutActive) {
            // Near-total OLED/LCD screen dimming while keeping device unlocked & YouTube audible
            val blackoutAlpha = (0.985f * 255).toInt()
            canvas.drawColor(Color.argb(blackoutAlpha, 2, 3, 6))
            return
        }

        val maxAlpha = (intensity * config.maxOpacity).coerceIn(0f, 0.98f)

        when (config.maskMode) {
            PrivacyMaskMode.LATERAL -> drawLateralAntiPeep(canvas, w, h, maxAlpha)
            PrivacyMaskMode.PERIMETER -> drawPerimeterVignette(canvas, w, h, maxAlpha)
            PrivacyMaskMode.TOP_BOTTOM -> drawTopBottomCurtains(canvas, w, h, maxAlpha)
            PrivacyMaskMode.FULL_DIM -> {
                val alphaInt = (maxAlpha * 255).toInt()
                canvas.drawColor(Color.argb(alphaInt, 4, 6, 10))
            }
        }

        if (config.microLouversEnabled && config.maskMode != PrivacyMaskMode.FULL_DIM) {
            drawMicroLouvers(canvas, w, h, intensity)
        }
    }

    private fun drawLateralAntiPeep(canvas: Canvas, w: Float, h: Float, maxAlpha: Float) {
        // Base subtle center dim proportional to tilt so angle changes always reduce side glare
        val centerAlpha = (maxAlpha * 0.28f * 255).toInt()
        val edgeAlpha = (maxAlpha * 255).toInt()

        // Directional boost: tilting phone right obscures left/right side even deeper
        val leftBoost = (1f + (-directionalBias * 0.35f)).coerceIn(0.7f, 1.35f)
        val rightBoost = (1f + (directionalBias * 0.35f)).coerceIn(0.7f, 1.35f)

        val leftAlpha = (edgeAlpha * leftBoost).toInt().coerceIn(0, 252)
        val rightAlpha = (edgeAlpha * rightBoost).toInt().coerceIn(0, 252)

        val maskFraction = (config.sideMaskWidthPercent / 100f).coerceIn(0.15f, 0.46f)
        val leftStop = (maskFraction * (0.65f + 0.35f * intensity)).coerceIn(0.12f, 0.48f)
        val rightStop = (1f - leftStop).coerceIn(0.52f, 0.88f)

        fillPaint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(
                Color.argb(leftAlpha, 2, 4, 8),
                Color.argb((leftAlpha * 0.88f).toInt(), 3, 5, 10),
                Color.argb(centerAlpha, 4, 6, 12),
                Color.argb(centerAlpha, 4, 6, 12),
                Color.argb((rightAlpha * 0.88f).toInt(), 3, 5, 10),
                Color.argb(rightAlpha, 2, 4, 8)
            ),
            floatArrayOf(0f, leftStop * 0.72f, leftStop, rightStop, 1f - (1f - rightStop) * 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null
    }

    private fun drawPerimeterVignette(canvas: Canvas, w: Float, h: Float, maxAlpha: Float) {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = maxOf(w, h) * 0.62f
        val edgeAlpha = (maxAlpha * 255).toInt().coerceIn(0, 252)
        val centerAlpha = (maxAlpha * 0.14f * 255).toInt()
        val clearRadiusFrac = (0.48f - 0.24f * (config.sideMaskWidthPercent / 45f)).coerceIn(0.18f, 0.45f)

        fillPaint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(
                Color.argb(centerAlpha, 3, 5, 9),
                Color.argb((edgeAlpha * 0.72f).toInt(), 3, 5, 9),
                Color.argb(edgeAlpha, 2, 3, 6)
            ),
            floatArrayOf(clearRadiusFrac, clearRadiusFrac + 0.26f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null
    }

    private fun drawTopBottomCurtains(canvas: Canvas, w: Float, h: Float, maxAlpha: Float) {
        val edgeAlpha = (maxAlpha * 255).toInt().coerceIn(0, 252)
        val centerAlpha = (maxAlpha * 0.15f * 255).toInt()
        val band = (config.sideMaskWidthPercent / 100f).coerceIn(0.15f, 0.45f)

        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                Color.argb(edgeAlpha, 2, 4, 8),
                Color.argb((edgeAlpha * 0.85f).toInt(), 3, 5, 10),
                Color.argb(centerAlpha, 4, 6, 12),
                Color.argb(centerAlpha, 4, 6, 12),
                Color.argb((edgeAlpha * 0.85f).toInt(), 3, 5, 10),
                Color.argb(edgeAlpha, 2, 4, 8)
            ),
            floatArrayOf(0f, band * 0.75f, band, 1f - band, 1f - band * 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null
    }

    private fun drawMicroLouvers(canvas: Canvas, w: Float, h: Float, intensity: Float) {
        // Optical vertical micro-louver lattice simulating 30° physical privacy glass
        val louverAlpha = (intensity * 105f).toInt().coerceIn(0, 120)
        if (louverAlpha < 4) return
        louverPaint.color = Color.argb(louverAlpha, 0, 0, 0)
        val step = 6f
        var x = 0f
        while (x < w) {
            canvas.drawLine(x, 0f, x, h, louverPaint)
            x += step
        }
    }
}
