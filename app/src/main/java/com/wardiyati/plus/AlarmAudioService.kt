package com.wardiyati.plus

import android.app.*
import android.content.*
import android.media.MediaPlayer
import android.os.*

class AlarmAudioService : Service() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val stopTask = Runnable { stopSelf() }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val kind = intent?.getStringExtra("kind") ?: "normal"
        val mode = intent?.getStringExtra("mode") ?: "both"
        val title = intent?.getStringExtra("title") ?: "تنبيه من الورديات بلس"
        val stop = PendingIntent.getBroadcast(this, 8821, Intent(this, StopReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, NativeAlarms.PLAY_CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("الورديات بلس").setContentText(title).setOngoing(true).addAction(android.R.drawable.ic_media_pause, "إيقاف", stop).build()
        startForeground(8821, notification)
        player?.release(); player = null
        if (mode == "both" || mode == "sound") {
            val res = when (kind) { "adhan" -> R.raw.adhan; "salawat" -> R.raw.salawat; else -> 0 }
            try {
                player = if (res != 0) MediaPlayer.create(this, res) else MediaPlayer().apply {
                    setDataSource(this@AlarmAudioService, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI); prepare()
                }
                player?.isLooping = kind == "normal" || kind == "salawat"
                player?.start()
            } catch (_: Exception) { }
        }
        if (mode == "both" || mode == "vibrate") {
            val vibrator = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator else getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 350, 180, 350, 250, 500), 0)) else @Suppress("DEPRECATION") vibrator.vibrate(longArrayOf(0,350,180,350,250,500), 0)
        }
        handler.removeCallbacks(stopTask); handler.postDelayed(stopTask, 120_000)
        return START_NOT_STICKY
    }
    override fun onDestroy() { handler.removeCallbacks(stopTask); try { player?.stop() } catch (_: Exception) {}; player?.release(); player = null; if (Build.VERSION.SDK_INT >= 26) getSystemService(VibratorManager::class.java).defaultVibrator.cancel() else getSystemService(Vibrator::class.java).cancel(); super.onDestroy() }
    override fun onBind(intent: Intent?) = null
}
