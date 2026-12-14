package com.pedrobarba.temperaturacelular

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.view.Gravity
import android.view.WindowManager
import android.graphics.Color
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AmbientActivity : Activity() {
    private lateinit var readings: TextView
    private lateinit var clock: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() { updateData(); handler.postDelayed(this, 5_000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (4 or 2 or 4096 or 1024 or 512)
        window.setBackgroundDrawableResource(android.R.color.black)
        window.attributes = window.attributes.apply { screenBrightness = 0.025f }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 20)
            setBackgroundColor(Color.BLACK)
        }
        val brand = TextView(this).apply {
            text = "N E X U S   /   A M B I E N T"
            textSize = 12f
            letterSpacing = 0.12f
            setTextColor(Color.rgb(0, 225, 255))
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
        }
        clock = TextView(this).apply {
            textSize = 34f
            setTextColor(Color.rgb(0, 225, 255))
            gravity = Gravity.CENTER
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, 18, 0, 18)
        }
        readings = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.rgb(190, 220, 235))
            gravity = Gravity.CENTER
            typeface = Typeface.MONOSPACE
            setLineSpacing(12f, 1f)
        }
        val hint = TextView(this).apply {
            text = "TAP ANYWHERE TO EXIT"
            textSize = 10f
            letterSpacing = 0.16f
            setTextColor(Color.rgb(65, 120, 140))
            gravity = Gravity.CENTER
            setPadding(0, 26, 0, 0)
        }
        root.addView(brand)
        root.addView(clock)
        root.addView(readings)
        root.addView(hint)
        root.setOnClickListener { finish() }
        setContentView(root)
        updateData()
    }

    private fun updateData() {
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val rawTemp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val health = battery?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0) ?: 0
        val temp = if (rawTemp >= 0) String.format(Locale.US, "%.1f °C", rawTemp / 10.0) else "Unavailable"
        val pct = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "--"
        val state = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Unplugged"
        }
        val healthText = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheated"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Faulty"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val usedRam = (mem.totalMem - mem.availMem).coerceAtLeast(0)
        val ram = "${usedRam / 1_073_741_824.0}"
        val fs = StatFs(filesDir.absolutePath)
        val usedStorage = (fs.totalBytes - fs.availableBytes).coerceAtLeast(0)
        val storageUsed = String.format(Locale.US, "%.1f", usedStorage / 1_073_741_824.0)
        val storageTotal = String.format(Locale.US, "%.1f", fs.totalBytes / 1_073_741_824.0)
        val ramUsed = String.format(Locale.US, "%.1f", usedRam / 1_073_741_824.0)
        val ramTotal = String.format(Locale.US, "%.1f", mem.totalMem / 1_073_741_824.0)
        val ramFree = String.format(Locale.US, "%.1f", mem.availMem / 1_073_741_824.0)
        val storageFree = String.format(Locale.US, "%.1f", fs.availableBytes / 1_073_741_824.0)
        clock.text = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        readings.text = "BATTERY TEMP   $temp\nBATTERY LEVEL  $pct\nBATTERY STATE  $state\nPOWER SOURCE   $source\nBATTERY HEALTH $healthText\n\nRAM USED       $ramUsed / $ramTotal GB\nRAM AVAILABLE  $ramFree GB\n\nSTORAGE USED   $storageUsed / $storageTotal GB\nSTORAGE FREE   $storageFree GB\n\nSYSTEM UPTIME  ${android.os.SystemClock.elapsedRealtime() / 3_600_000} h\n\nLIVE MONITOR  ·  5 SEC"
    }

    override fun onResume() { super.onResume(); handler.removeCallbacks(refresh); handler.post(refresh) }
    override fun onPause() { handler.removeCallbacks(refresh); super.onPause() }
}
