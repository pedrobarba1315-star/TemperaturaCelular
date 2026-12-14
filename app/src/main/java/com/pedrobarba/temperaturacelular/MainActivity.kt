package com.pedrobarba.temperaturacelular

import android.app.Activity
import android.os.BatteryManager
import android.os.Bundle
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.os.Handler
import android.os.Looper
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var temperature: TextView
    private lateinit var battery: TextView
    private lateinit var status: TextView
    private lateinit var updated: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val refresh = object : Runnable {
        override fun run() {
            updateReadings()
            handler.postDelayed(this, 10_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 25, 48)
        window.navigationBarColor = Color.rgb(12, 25, 48)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(Color.rgb(12, 25, 48))
        }

        fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
                if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(8, 10, 8, 10)
            }
        }

        root.addView(label("TEMPERATURA CELULAR", 19f, Color.WHITE, true))
        root.addView(label("Temperatura de la batería", 15f, Color.LTGRAY))
        temperature = label("-- °C", 58f, Color.WHITE, true)
        root.addView(temperature)
        status = label("Leyendo sensor…", 18f, Color.rgb(120, 220, 170), true)
        root.addView(status)
        battery = label("Batería: --%", 20f, Color.WHITE, true)
        root.addView(battery)
        root.addView(label("La lectura se actualiza cada 10 segundos.", 13f, Color.LTGRAY))
        updated = label("", 12f, Color.LTGRAY)
        root.addView(updated)
        root.addView(label("Mide la temperatura de la batería, no la del procesador.", 12f, Color.LTGRAY))
        setContentView(root)
        updateReadings()
    }

    private fun updateReadings() {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100

        if (rawTemp >= 0) {
            val celsius = rawTemp / 10.0
            temperature.text = String.format(Locale.getDefault(), "%.1f °C", celsius)
            status.text = when {
                celsius < 20 -> "Temperatura fría"
                celsius < 38 -> "Temperatura normal"
                celsius < 43 -> "Temperatura elevada"
                else -> "Muy caliente: deja descansar el teléfono"
            }
            status.setTextColor(if (celsius >= 43) Color.rgb(255, 110, 100) else if (celsius >= 38) Color.rgb(255, 190, 90) else Color.rgb(120, 220, 170))
        } else {
            temperature.text = "No disponible"
            status.text = "Este dispositivo no informó el sensor"
        }

        if (level >= 0 && scale > 0) battery.text = "Batería: ${(level * 100) / scale}%"
        updated.text = "Última actualización: ${java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date())}"
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }
}
