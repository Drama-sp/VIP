package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.data.PrivacyMaskMode
import kotlin.math.abs

/**
 * Compact, draggable floating pill controller rendered over any active application (e.g. YouTube).
 * Uses clear brand styling (never mimics system dialogs) and provides instant controls for
 * 0° calibration, blackout without locking, mask cycling, and pausing.
 */
class FloatingControlController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onCalibrate: () -> Unit,
    private val onTogglePause: () -> Unit,
    private val onToggleBlackout: () -> Unit,
    private val onCycleMode: () -> Unit,
    private val onStopService: () -> Unit
) {

    private var rootContainer: LinearLayout? = null
    private var expandedPanel: LinearLayout? = null
    private var statusBadge: TextView? = null
    private var pauseBtn: TextView? = null
    private var blackoutBtn: TextView? = null
    private var modeBtn: TextView? = null

    private var isExpanded = false
    private lateinit var layoutParams: WindowManager.LayoutParams

    @SuppressLint("ClickableViewAccessibility")
    fun attach() {
        if (rootContainer != null) return

        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(140)
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6111620"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#8800E5FF"))
            }
            elevation = dp(8).toFloat()
        }

        val pillRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val badge = TextView(context).apply {
            text = "Escudo 0.0°"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setPadding(dp(8), dp(6), dp(8), dp(6))
            minHeight = dp(36)
            gravity = Gravity.CENTER_VERTICAL
        }

        val expandHint = TextView(context).apply {
            text = "⚙"
            setTextColor(Color.parseColor("#F1F5F9"))
            textSize = 14f
            setPadding(dp(6), dp(6), dp(8), dp(6))
            gravity = Gravity.CENTER
        }

        pillRow.addView(badge)
        pillRow.addView(expandHint)

        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(6), 0, 0)
        }

        fun createActionButton(label: String, textColor: String = "#F1F5F9", onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = label
                setTextColor(Color.parseColor(textColor))
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(10), dp(12), dp(10))
                minHeight = dp(44)
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#202B3D"))
                    cornerRadius = dp(12).toFloat()
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(6)
                }
                layoutParams = params
                setOnClickListener { onClick() }
            }
        }

        val pauseAction = createActionButton("Pausar Escudo") { onTogglePause() }
        val blackoutAction = createActionButton("Pantalla Negra: OFF", "#00E5FF") { onToggleBlackout() }
        val calibrateAction = createActionButton("Calibrar 0° Aquí", "#10B981") { onCalibrate() }
        val modeAction = createActionButton("Filtro: Lateral") { onCycleMode() }
        val openAppAction = createActionButton("Abrir Panel Escudo Tilt") {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(intent)
            toggleExpanded(false)
        }
        val stopAction = createActionButton("Detener Servicio", "#FF5A65") { onStopService() }

        panel.addView(pauseAction)
        panel.addView(blackoutAction)
        panel.addView(calibrateAction)
        panel.addView(modeAction)
        panel.addView(openAppAction)
        panel.addView(stopAction)

        container.addView(pillRow)
        container.addView(panel)

        // Dragging + click detection on the top pill
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        pillRow.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                    }
                    layoutParams.x = initialX + dx
                    layoutParams.y = initialY + dy
                    windowManager.updateViewLayout(container, layoutParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        toggleExpanded(!isExpanded)
                    }
                    true
                }
                else -> false
            }
        }

        rootContainer = container
        expandedPanel = panel
        statusBadge = badge
        pauseBtn = pauseAction
        blackoutBtn = blackoutAction
        modeBtn = modeAction

        windowManager.addView(container, layoutParams)
    }

    private fun toggleExpanded(expand: Boolean) {
        isExpanded = expand
        expandedPanel?.visibility = if (expand) View.VISIBLE else View.GONE
    }

    fun updateState(
        tiltDeg: Float,
        isPaused: Boolean,
        isBlackout: Boolean,
        intensity: Float,
        mode: PrivacyMaskMode
    ) {
        val badge = statusBadge ?: return
        val statusIcon = when {
            isPaused -> "⏸"
            isBlackout -> "◼"
            intensity > 0.05f -> "🛡"
            else -> "●"
        }
        badge.text = "$statusIcon ${String.format("%.1f°", tiltDeg)}"
        val colorHex = when {
            isPaused -> "#94A3B8"
            isBlackout -> "#F59E0B"
            intensity > 0.05f -> "#00E5FF"
            else -> "#10B981"
        }
        badge.setTextColor(Color.parseColor(colorHex))

        pauseBtn?.text = if (isPaused) "Reanudar Escudo" else "Pausar Escudo"
        blackoutBtn?.text = if (isBlackout) "Pantalla Negra: ON" else "Pantalla Negra: OFF"
        modeBtn?.text = "Filtro: ${
            when (mode) {
                PrivacyMaskMode.LATERAL -> "Lateral"
                PrivacyMaskMode.PERIMETER -> "Viñeta"
                PrivacyMaskMode.TOP_BOTTOM -> "Sup/Inf"
                PrivacyMaskMode.FULL_DIM -> "Total"
            }
        }"
    }

    fun detach() {
        rootContainer?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        rootContainer = null
        expandedPanel = null
        statusBadge = null
    }
}
