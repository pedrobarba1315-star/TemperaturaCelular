package com.pedrobarba.temperaturacelular

import android.app.Activity
import android.app.ActivityManager
import android.os.BatteryManager
import android.os.Bundle
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var tempValue: TextView
    private lateinit var tempStatus: TextView
    private lateinit var batteryValue: TextView
    private lateinit var batteryDetail: TextView
    private lateinit var ramValue: TextView
    private lateinit var ramDetail: TextView
    private lateinit var storageValue: TextView
    private lateinit var storageDetail: TextView
    private lateinit var deviceValue: TextView
    private lateinit var uptimeValue: TextView
    private lateinit var updated: TextView
    private lateinit var ramBar: View
    private lateinit var storageBar: View
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() { updateReadings(); handler.postDelayed(this, 5_000) }
    }
    private val bg = Color.rgb(7, 12, 27)
    private val panel = Color.rgb(17, 27, 49)
    private val cyan = Color.rgb(50, 220, 235)
    private val muted = Color.rgb(151, 169, 194)
    private val white = Color.rgb(239, 246, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); clipToPadding = false }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(root)
        root.addView(text("NEXUS  /  DEVICE MONITOR", 12f, cyan, true, Gravity.START))
        root.addView(text("Device Dashboard", 27f, white, true, Gravity.START).apply { setPadding(0, dp(7), 0, dp(3)) })
        root.addView(text("Live Samsung device diagnostics", 13f, muted, false, Gravity.START))
        root.addView(space(18))

        val batteryCard = card()
        batteryCard.addView(sectionTitle("BATTERY", "POWER / SENSOR"))
        tempValue = text("--.- °C", 43f, cyan, true, Gravity.START)
        batteryCard.addView(tempValue)
        tempStatus = text("Reading sensor…", 14f, muted, true, Gravity.START)
        batteryCard.addView(tempStatus)
        batteryCard.addView(space(12))
        batteryValue = text("Charge: --%", 20f, white, true, Gravity.START)
        batteryCard.addView(batteryValue)
        batteryDetail = text("Status: --", 12f, muted, false, Gravity.START)
        batteryCard.addView(batteryDetail)
        root.addView(batteryCard)

        root.addView(space(12))
        val ramCard = card()
        ramCard.addView(sectionTitle("RAM", "SYSTEM MEMORY"))
        ramValue = text("-- GB used", 25f, white, true, Gravity.START)
        ramCard.addView(ramValue)
        ramDetail = text("Available: --", 13f, muted, false, Gravity.START)
        ramCard.addView(ramDetail)
        ramBar = progressTrack(ramCard)
        root.addView(ramCard)

        root.addView(space(12))
        val storageCard = card()
        storageCard.addView(sectionTitle("STORAGE", "INTERNAL STORAGE"))
        storageValue = text("-- GB used", 25f, white, true, Gravity.START)
        storageCard.addView(storageValue)
        storageDetail = text("Free: --", 13f, muted, false, Gravity.START)
        storageCard.addView(storageDetail)
        storageBar = progressTrack(storageCard)
        root.addView(storageCard)

        root.addView(space(12))
        val systemCard = card()
        systemCard.addView(sectionTitle("SYSTEM", "DEVICE INFO"))
        deviceValue = text("", 15f, white, true, Gravity.START)
        systemCard.addView(deviceValue)
        uptimeValue = text("Uptime: --", 13f, muted, false, Gravity.START)
        systemCard.addView(uptimeValue)
        root.addView(systemCard)
        root.addView(space(14))
        updated = text("Refreshing every 5 seconds", 11f, muted, false, Gravity.CENTER)
        root.addView(updated)
        root.addView(text("Memory and storage values are Android system estimates.", 11f, muted, false, Gravity.CENTER))
        val ambientButton = Button(this).apply {
            text = "OPEN AMBIENT DISPLAY"
            setTextColor(Color.BLACK)
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            background = rounded(cyan, 14)
            setOnClickListener { startActivity(Intent(this@MainActivity, AmbientActivity::class.java)) }
        }
        root.addView(ambientButton, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(18) })
        setContentView(scroll)
        updateReadings()
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(16), dp(17), dp(17))
        background = rounded(panel, 20)
        elevation = dp(3).toFloat()
    }
    private fun sectionTitle(title: String, tag: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(text(title, 12f, muted, true, Gravity.START), LinearLayout.LayoutParams(0, dp(30), 1f))
        addView(text(tag, 9f, cyan, true, Gravity.END))
    }
    private fun text(value: String, size: Float, color: Int, bold: Boolean, gravity: Int): TextView = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); this.gravity = gravity
        if (bold) setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(3), 0, dp(3)); letterSpacing = 0.025f
    }
    private fun space(height: Int): View = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(height)) }
    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), Color.rgb(34, 55, 82))
    }
    private fun progressTrack(parent: LinearLayout): View {
        val track = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = rounded(Color.rgb(31, 44, 67), 8); clipToOutline = true }
        val fill = View(this).apply { background = rounded(cyan, 8) }
        track.addView(fill, LinearLayout.LayoutParams(0, dp(8)))
        track.tag = fill
        parent.addView(track, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(13) })
        return track
    }
    private fun setProgress(trackView: View, fraction: Double) {
        val track = trackView as LinearLayout
        val fill = track.tag as View
        val pct = fraction.coerceIn(0.0, 1.0).toFloat()
        track.post {
            val width = (track.width * pct).toInt().coerceAtLeast(if (pct > 0) dp(4) else 0)
            val lp = fill.layoutParams as LinearLayout.LayoutParams
            if (lp.width != width) { lp.width = width; fill.layoutParams = lp }
        }
    }
    private fun gb(bytes: Long): String = String.format(Locale.getDefault(), "%.1f GB", bytes / 1_073_741_824.0)

    private fun updateReadings() {
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val rawTemp = bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val plugged = bi?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val health = bi?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0) ?: 0
        val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        if (rawTemp >= 0) {
            val c = rawTemp / 10.0
            tempValue.text = String.format(Locale.getDefault(), "%.1f °C", c)
            tempStatus.text = when {
                c < 20 -> "● LOW TEMPERATURE"
                c < 38 -> "● NORMAL TEMPERATURE"
                c < 43 -> "● ELEVATED TEMPERATURE"
                else -> "● TOO HOT · Let the device cool down"
            }
            tempStatus.setTextColor(if (c >= 43) Color.rgb(255,105,120) else if (c >= 38) Color.rgb(255,190,90) else Color.rgb(83,225,173))
        } else { tempValue.text = "Not available"; tempStatus.text = "Sensor reading unavailable" }
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
        batteryValue.text = if (pct >= 0) "Battery: " + pct + "%" else "Carga: --"
        val state = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Fully charged"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_AC -> "AC power"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Not connected"
        }
        val healthText = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheated"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Faulty"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "No disponible"
        }
        batteryDetail.text = "Status: " + state + "  ·  Source: " + source + "  ·  Health: " + healthText

        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRam = mi.totalMem
        val freeRam = mi.availMem
        val usedRam = (totalRam - freeRam).coerceAtLeast(0)
        ramValue.text = gb(usedRam) + " used"
        ramDetail.text = "Total: " + gb(totalRam) + "   ·   Available: " + gb(freeRam)
        setProgress(ramBar, if (totalRam > 0) usedRam.toDouble() / totalRam else 0.0)

        val stat = StatFs(filesDir.absolutePath)
        val totalStorage = stat.totalBytes
        val freeStorage = stat.availableBytes
        val usedStorage = (totalStorage - freeStorage).coerceAtLeast(0)
        storageValue.text = gb(usedStorage) + " used"
        storageDetail.text = "Total: " + gb(totalStorage) + "   ·   Free: " + gb(freeStorage)
        setProgress(storageBar, if (totalStorage > 0) usedStorage.toDouble() / totalStorage else 0.0)

        deviceValue.text = Build.MANUFACTURER.uppercase(Locale.getDefault()) + " " + Build.MODEL + "\nAndroid " + Build.VERSION.RELEASE + "  ·  API " + Build.VERSION.SDK_INT
        val uptime = android.os.SystemClock.elapsedRealtime() / 1000
        val hours = uptime / 3600
        val minutes = (uptime % 3600) / 60
        uptimeValue.text = "Uptime: " + hours + " h " + minutes + " min"
        updated.text = "● LIVE   ·   Updated " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        updated.setTextColor(cyan)
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onResume() { super.onResume(); handler.removeCallbacks(refresh); handler.post(refresh) }
    override fun onPause() { handler.removeCallbacks(refresh); super.onPause() }
}
