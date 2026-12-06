package com.wardiyati.plus

import android.app.*
import android.content.*
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

object NativeAlarms {
    private const val PREF = "native_schedule"
    private const val EVENTS = "events"
    const val CHANNEL = "wardiyati_alerts"
    const val PLAY_CHANNEL = "wardiyati_audio"

    fun createChannels(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "تنبيهات الورديات", NotificationManager.IMPORTANCE_HIGH).apply { description = "تنبيهات الوردية والبريك والصلاة" })
            nm.createNotificationChannel(NotificationChannel(PLAY_CHANNEL, "صوت التنبيهات", NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null); enableVibration(false) })
        }
    }
    fun saveAndSchedule(c: Context, events: JSONArray) {
        val prefs = c.getSharedPreferences(PREF, 0)
        val am = c.getSystemService(AlarmManager::class.java)
        try {
            val old = JSONArray(prefs.getString(EVENTS, "[]") ?: "[]")
            for (i in 0 until old.length()) am.cancel(pending(c, old.getJSONObject(i)))
        } catch (_: Exception) { }
        prefs.edit().putString(EVENTS, events.toString()).apply()
        for (i in 0 until events.length()) scheduleOne(c, am, events.getJSONObject(i))
    }
    private fun pending(c: Context, item: JSONObject): PendingIntent {
        val id = item.optString("id")
        val i = Intent(c, AlarmReceiver::class.java).putExtra("event", item.toString()).putExtra("eventId", id)
        return PendingIntent.getBroadcast(c, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    private fun scheduleOne(c: Context, am: AlarmManager, item: JSONObject) {
        val at = item.optLong("at")
        if (at <= System.currentTimeMillis()) return
        val pi = pending(c, item)
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else am.setExact(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
    }
    fun rescheduleRepeat(c: Context, item: JSONObject) {
        val repeat = item.optLong("repeatMs")
        if (repeat <= 0) return
        val now = System.currentTimeMillis()
        val next = JSONObject(item.toString())
        var at = now + repeat
        val windows = item.optJSONArray("windows")
        if (windows != null) {
            var wi = item.optInt("windowIndex", 0)
            var found = false
            while (wi < windows.length()) {
                val w = windows.optJSONObject(wi) ?: break
                val start = w.optLong("start")
                val end = w.optLong("end")
                if (at < start) { at = start; found = true; break }
                if (at < end) { found = true; break }
                wi++
                if (wi < windows.length()) at = maxOf(at, windows.getJSONObject(wi).optLong("start"))
            }
            if (!found) return
            next.put("windowIndex", wi)
        }
        next.put("at", at)
        scheduleOne(c, c.getSystemService(AlarmManager::class.java), next)
    }
    fun notify(c: Context, id: String, message: String, mode: String) {
        createChannels(c)
        val stop = PendingIntent.getBroadcast(c, (id + "stop").hashCode(), Intent(c, StopReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(c, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("الورديات بلس").setContentText(message).setStyle(Notification.BigTextStyle().bigText(message)).setAutoCancel(true).addAction(android.R.drawable.ic_media_pause, "إيقاف الرنين", stop).build()
        c.getSystemService(NotificationManager::class.java).notify(id.hashCode(), n)
    }
}
