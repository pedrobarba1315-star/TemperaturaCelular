package com.pedrobarba.temperaturacelular

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.app.ActivityManager
import android.os.BatteryManager
import android.widget.RemoteViews
import java.util.Locale

class MonitorWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            updateAll(context, manager, manager.getAppWidgetIds(ComponentName(context, MonitorWidgetProvider::class.java)))
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.pedrobarba.temperaturacelular.WIDGET_REFRESH"

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val rawTemp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
            val temp = if (rawTemp >= 0) String.format(Locale.getDefault(), "%.1f °C", rawTemp / 10.0) else "--.- °C"
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memory = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memory)
            val usedRam = (memory.totalMem - memory.availMem).coerceAtLeast(0)
            val ram = String.format(Locale.getDefault(), "%.1f GB RAM usada", usedRam / 1_073_741_824.0)

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_monitor)
                views.setTextViewText(R.id.widget_temperature, temp)
                views.setTextViewText(R.id.widget_battery, if (percent >= 0) "BATERÍA  $percent%" else "BATERÍA  --%")
                views.setTextViewText(R.id.widget_ram, ram)
                val launch = PendingIntent.getActivity(
                    context, 10, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, launch)
                val refresh = PendingIntent.getBroadcast(
                    context, 11, Intent(context, MonitorWidgetProvider::class.java).setAction(ACTION_REFRESH),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_refresh, refresh)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
