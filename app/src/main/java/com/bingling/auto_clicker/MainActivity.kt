package com.bingling.auto_clicker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("clicker", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var toggle: Button
    private lateinit var speedLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 34, 28, 28)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        val title = TextView(this).apply {
            text = "Auto Clicker"
            textSize = 30f
            setTextColor(0xFF151515.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        status = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF666666.toInt())
            setPadding(0, 10, 0, 22)
        }
        toggle = Button(this).apply {
            textSize = 16f
            setOnClickListener {
                val next = !prefs.getBoolean("running", false)
                prefs.edit().putBoolean("running", next).apply()
                refresh()
            }
        }
        val choose = Button(this).apply {
            text = "Choose tap point"
            setOnClickListener {
                prefs.edit().putBoolean("pick_mode", true).apply()
                Toast.makeText(this@MainActivity, "Drag the target marker in any app, then tap it to save.", Toast.LENGTH_LONG).show()
                refresh()
            }
        }
        val settingsTitle = TextView(this).apply {
            text = "Click speed"
            textSize = 20f
            setTextColor(0xFF202020.toInt())
            setPadding(0, 26, 0, 4)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        speedLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF666666.toInt())
        }
        val speed = SeekBar(this).apply {
            max = 195
            progress = ((prefs.getInt("interval", 500) - 50) / 10).coerceIn(0, 195)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    val ms = 50 + value * 10
                    prefs.edit().putInt("interval", ms).apply()
                    updateSpeedLabel(ms)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        val instant = Button(this).apply {
            text = "Instant (fastest)"
            setOnClickListener {
                prefs.edit().putInt("interval", 50).apply()
                speed.progress = 0
                updateSpeedLabel(50)
            }
        }
        val slow = Button(this).apply {
            text = "Slow"
            setOnClickListener {
                prefs.edit().putInt("interval", 2000).apply()
                speed.progress = 195
                updateSpeedLabel(2000)
            }
        }
        val access = Button(this).apply {
            text = "Enable accessibility service"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val note = TextView(this).apply {
            text = "To click in other apps, enable Auto Clicker in Android Accessibility settings. The floating button stays above other apps. Choose a point, then turn clicking on or off whenever you need."
            textSize = 14f
            setTextColor(0xFF777777.toInt())
            setPadding(0, 22, 0, 0)
        }
        listOf(title, status, toggle, choose, settingsTitle, speedLabel, speed, instant, slow, access, note).forEach {
            root.addView(it, LinearLayout.LayoutParams(-1, if (it == speed) 48 else -2).apply { bottomMargin = 8 })
        }
        setContentView(root)
        updateSpeedLabel(prefs.getInt("interval", 500))
        refresh()
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun updateSpeedLabel(ms: Int) {
        if (::speedLabel.isInitialized) speedLabel.text = if (ms <= 50) "50 ms • Fastest available" else "$ms ms between taps"
    }

    private fun refresh() {
        if (!::status.isInitialized) return
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .contains("$packageName/.ClickAccessibilityService", ignoreCase = true)
        val running = prefs.getBoolean("running", false)
        val state = if (prefs.getBoolean("target_set", false)) "Tap point saved" else "Choose a tap point"
        status.text = if (enabled) "Service enabled • $state" else "Service not enabled yet"
        toggle.text = if (running) "Auto Clicker ON • tap to turn OFF" else "Auto Clicker OFF • tap to turn ON"
        toggle.isEnabled = enabled && prefs.getBoolean("target_set", false)
    }
}
