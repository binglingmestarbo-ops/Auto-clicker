package com.bingling.auto_clicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast

class ClickAccessibilityService : AccessibilityService() {
    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var bubble: TextView? = null
    private var marker: TextView? = null
    private var markerStartX = 0
    private var markerStartY = 0
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var moved = false
    private val prefs by lazy { getSharedPreferences("clicker", MODE_PRIVATE) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
        handler.post(poll)
    }

    private val poll = object : Runnable {
        override fun run() {
            if (!prefs.getBoolean("pick_mode", false)) removeMarker() else if (marker == null) showMarker()
            updateBubble()
            if (prefs.getBoolean("running", false)) {
                clickAtPoint()
                handler.postDelayed(this, prefs.getInt("interval", 500).coerceIn(50, 2000).toLong())
            } else handler.postDelayed(this, 300)
        }
    }

    private fun overlayParams(width: Int, height: Int) = WindowManager.LayoutParams(
        width, height, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private fun showBubble() {
        if (bubble != null) return
        val view = TextView(this).apply {
            text = "OFF"
            textSize = 13f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(14, 10, 14, 10)
            setBackgroundColor(0xFF252525.toInt())
            setOnClickListener {
                if (!prefs.getBoolean("target_set", false)) {
                    prefs.edit().putBoolean("pick_mode", true).apply()
                    Toast.makeText(this@ClickAccessibilityService, "Choose a tap point in the app first.", Toast.LENGTH_SHORT).show()
                } else prefs.edit().putBoolean("running", !prefs.getBoolean("running", false)).apply()
                updateBubble()
            }
        }
        val params = overlayParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT).apply { x = 24; y = 220 }
        wm.addView(view, params)
        bubble = view
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { markerStartX = params.x; markerStartY = params.y; touchStartX = event.rawX; touchStartY = event.rawY; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt(); val dy = (event.rawY - touchStartY).toInt()
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) moved = true
                    params.x = markerStartX + dx; params.y = markerStartY + dy
                    wm.updateViewLayout(v, params); true
                }
                MotionEvent.ACTION_UP -> { if (!moved) v.performClick(); true }
                else -> true
            }
        }
    }

    private fun updateBubble() {
        val on = prefs.getBoolean("running", false)
        bubble?.text = if (on) "ON" else "OFF"
        bubble?.setBackgroundColor(if (on) 0xFF16834A.toInt() else 0xFF252525.toInt())
    }

    private fun showMarker() {
        val view = TextView(this).apply {
            text = "✥"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xCC1677FF.toInt())
            contentDescription = "Drag target and tap to save"
        }
        val metrics = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val params = overlayParams(76, 76).apply { x = metrics.widthPixels / 2 - 38; y = metrics.heightPixels / 2 - 38 }
        wm.addView(view, params)
        marker = view
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { markerStartX = params.x; markerStartY = params.y; touchStartX = event.rawX; touchStartY = event.rawY; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt(); val dy = (event.rawY - touchStartY).toInt()
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) moved = true
                    params.x = (markerStartX + dx).coerceAtLeast(0); params.y = (markerStartY + dy).coerceAtLeast(0)
                    wm.updateViewLayout(v, params); true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        prefs.edit().putInt("tap_x", params.x + 38).putInt("tap_y", params.y + 38)
                            .putBoolean("target_set", true).putBoolean("pick_mode", false).apply()
                        Toast.makeText(this, "Tap point saved.", Toast.LENGTH_SHORT).show()
                        removeMarker()
                    }
                    true
                }
                else -> true
            }
        }
    }

    private fun removeMarker() {
        marker?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        marker = null
    }

    private fun clickAtPoint() {
        val x = prefs.getInt("tap_x", -1).toFloat()
        val y = prefs.getInt("tap_y", -1).toFloat()
        if (x < 0 || y < 0) return
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 40)).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() { prefs.edit().putBoolean("running", false).apply() }
    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        removeMarker()
        super.onDestroy()
    }
}
