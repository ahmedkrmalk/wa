package com.wardiyati.plus

import android.content.*
import android.os.Build
import org.json.JSONObject

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val raw = intent.getStringExtra("event") ?: return
        val item = try { JSONObject(raw) } catch (_: Exception) { return }
        val kind = item.optString("kind", "normal")
        val mode = item.optString("mode", "both")
        val title = item.optString("title", "تنبيه من الورديات بلس")
        NativeAlarms.notify(context, item.optString("id", System.currentTimeMillis().toString()), title, mode)
        if (mode != "notify") {
            val service = Intent(context, AlarmAudioService::class.java).putExtra("kind", kind).putExtra("mode", mode).putExtra("title", title)
            try { if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service) } catch (_: Exception) {}
        }
        NativeAlarms.rescheduleRepeat(context, item)
    }
}

class StopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.stopService(Intent(context, AlarmAudioService::class.java))
        context.getSystemService(android.app.NotificationManager::class.java).cancelAll()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val raw = context.getSharedPreferences("native_schedule", 0).getString("events", "[]") ?: "[]"
        try { NativeAlarms.saveAndSchedule(context, org.json.JSONArray(raw)) } catch (_: Exception) {}
    }
}
