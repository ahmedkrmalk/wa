package com.wardiyati.plus

import android.Manifest
import android.app.*
import android.content.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.webkit.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    lateinit var web: WebView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NativeAlarms.createChannels(this)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.settings.allowContentAccess = true
        web.settings.javaScriptCanOpenWindowsAutomatically = true
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val u = request?.url ?: return false
                if (u.scheme == "https" || u.scheme == "http") {
                    startActivity(Intent(Intent.ACTION_VIEW, u)); return true
                }
                return false
            }
        }
        web.addJavascriptInterface(WardiyatiBridge(this), "WardiyatiNative")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
        requestRuntimePermissions()
    }
    private fun requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
    }
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }
}

class WardiyatiBridge(private val activity: Activity) {
    @JavascriptInterface fun scheduleEvents(json: String): String = try {
        NativeAlarms.saveAndSchedule(activity, JSONArray(json)); "scheduled"
    } catch (_: Exception) { "error" }
    @JavascriptInterface fun showNotification(message: String, mode: String) {
        NativeAlarms.notify(activity, "manual_${System.currentTimeMillis()}", message, mode)
    }
    @JavascriptInterface fun openAlarmSettings() {
        val c = activity
        try {
            if (Build.VERSION.SDK_INT >= 31 && !c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms())
                c.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${c.packageName}")))
            else if (Build.VERSION.SDK_INT >= 23) c.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${c.packageName}")))
            else c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}")))
        } catch (_: Exception) { c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))) }
    }
    @JavascriptInterface fun onAppReady() {
        val c = activity
        val am = c.getSystemService(AlarmManager::class.java)
        val notifications = if (Build.VERSION.SDK_INT >= 33) c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED else true
        val exact = if (Build.VERSION.SDK_INT >= 31) am.canScheduleExactAlarms() else true
        val battery = if (Build.VERSION.SDK_INT >= 23) c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName) else true
        val status = JSONObject().put("notifications", notifications).put("exactAlarms", exact).put("batteryExempt", battery).put("scheduleReady", true)
        activity.runOnUiThread { (activity as? MainActivity)?.web?.evaluateJavascript("window.onNativeStatus && window.onNativeStatus(${JSONObject.quote(status.toString())})", null) }
    }
}
