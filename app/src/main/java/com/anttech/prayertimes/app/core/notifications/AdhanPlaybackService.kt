package com.anttech.prayertimes.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Vakit sesini (ezan/melodi/özel MP3) uygulama içi ses seviyesiyle çalar.
 *
 * Neden servis: alarm tetiklendiğinde uygulama süreci kapalı olabilir. Sesin
 * kesilmemesi için `mediaPlayback` türünde ön plan servisi kullanılır ve
 * çalma süresince küçük, sessiz bir "çalıyor" bildirimi gösterilir.
 *
 * Ses seviyesi sistem bildirim/alarm sesinden bağımsızdır: kullanıcı
 * Ayarlar > Ezan ve Sesler ekranındaki kaydırıcı ile belirler. Cihaz zil
 * modu kontrolü [PrayerAlertPolicy] tarafında yapılır; bu servis yalnızca
 * çalma anında devreye girer.
 */
class AdhanPlaybackService : Service() {

    private var player: ExoPlayer? = null
    private var playbackIntent: Intent? = null
    private var volumeChangeReceiver: BroadcastReceiver? = null
    private var notificationId: Int = NOTIFICATION_ID
    private var hasForegroundNotification = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            stopSelf()
            return START_NOT_STICKY
        }

        val uri = intent?.getStringExtra(EXTRA_URI)
        if (uri.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val volume = intent.getFloatExtra(EXTRA_VOLUME, 0.8f).coerceIn(0f, 1f)
        playbackIntent = intent

        // Bildirim kimliği alarm kimliğinden türetilir; böylece farklı vakitlerin
        // "ses çalıyor" bildirimi birbirinin üzerine yazmaz ve metin bildirimleriyle
        // (alarm kimlikleri) çakışmaz.
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, 0)
        val newNotificationId = notificationIdFor(alarmId)
        if (newNotificationId != notificationId && hasForegroundNotification) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        notificationId = newNotificationId

        startForeground(notificationId, buildNotification(intent, alarmId))
        hasForegroundNotification = true
        play(uri, volume)

        return START_NOT_STICKY
    }

    private fun play(uriString: String, volume: Float) {
        stopPlayback()

        val newPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_ALARM)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                    .build(),
                // USAGE_ALARM için otomatik odak yönetimi desteklenmez; açılırsa
                // IllegalArgumentException ile servis çöker.
                /* handleAudioFocus = */ false
            )
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player = newPlayer
        newPlayer.volume = Media3AudioPlayerManager.perceptualVolume(volume)
        newPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    stopPlayback()
                    stopSelf()
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val sourceIntent = playbackIntent ?: return
                val title = sourceIntent.getStringExtra(EXTRA_TITLE) ?: "Namaz Vakti"
                stopPlayback()
                // SOUND_ONLY modunda metin bildirimi yoktur; ses hatasını görünür kıl.
                PrayerTextNotifier.post(
                    context = this@AdhanPlaybackService,
                    alarmId = AdhanPlaybackFallback.notificationId(sourceIntent, NOTIFICATION_ID),
                    title = title,
                    message = AdhanPlaybackFallback.message(sourceIntent),
                    vibrationEnabled = AdhanPlaybackFallback.vibrationEnabled(sourceIntent)
                )
                stopSelf()
            }
        })
        newPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
        newPlayer.prepare()
        newPlayer.play()
        registerVolumeChangeReceiver()
    }

    private fun stopPlayback() {
        unregisterVolumeChangeReceiver()
        player?.stop()
        player?.release()
        player = null
    }

    private fun registerVolumeChangeReceiver() {
        if (volumeChangeReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    val prevVolume = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
                    val newVolume = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
                    if (prevVolume != -1 && newVolume != -1 && prevVolume != newVolume) {
                        stopPlayback()
                        stopSelf()
                    }
                }
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        try {
            ContextCompat.registerReceiver(
                this,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            volumeChangeReceiver = receiver
        } catch (_: Exception) {}
    }

    private fun unregisterVolumeChangeReceiver() {
        volumeChangeReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
            volumeChangeReceiver = null
        }
    }

    private fun buildNotification(intent: Intent, alarmId: Int): android.app.Notification {
        createChannel()

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Namaz Vakti"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Vakit girdi."
        val prayerType = intent.getStringExtra(EXTRA_PRAYER_TYPE) ?: ""
        val originalTrigger = intent.getStringExtra(EXTRA_ORIGINAL_TRIGGER)
        val isPreAlarm = intent.getBooleanExtra(EXTRA_IS_PRE_ALARM, false)

        val stopIntent = Intent(this, AdhanPlaybackService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Tam ekran alarm ekranı: ekran kapalı/kilitliyken açılır, ekran açıkken
        // bildirime dokununca büyük Durdur butonlu ekranı açar.
        val alarmIntent = Intent(this, SahurAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SahurAlarmActionReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(SahurAlarmActionReceiver.EXTRA_PRAYER_TYPE, prayerType)
            putExtra(SahurAlarmActionReceiver.EXTRA_TITLE, title)
            putExtra(SahurAlarmActionReceiver.EXTRA_MESSAGE, message)
            putExtra(SahurAlarmActionReceiver.EXTRA_ORIGINAL_TRIGGER, originalTrigger)
            putExtra(SahurAlarmActionReceiver.EXTRA_IS_PRE_ALARM, isPreAlarm)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_FULL_SCREEN + alarmId,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(false)
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(android.R.drawable.ic_media_pause, "Durdur", stopPendingIntent)

        if (isPreAlarm) {
            val snoozeIntent = Intent(this, SahurAlarmActionReceiver::class.java).apply {
                action = SahurAlarmActionReceiver.ACTION_SNOOZE
                putExtra(SahurAlarmActionReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(SahurAlarmActionReceiver.EXTRA_PRAYER_TYPE, prayerType)
                putExtra(SahurAlarmActionReceiver.EXTRA_TITLE, title)
                putExtra(SahurAlarmActionReceiver.EXTRA_MESSAGE, message)
                putExtra(SahurAlarmActionReceiver.EXTRA_ORIGINAL_TRIGGER, originalTrigger)
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                this,
                REQUEST_SNOOZE + alarmId,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_next, "5 dk Ertele", snoozePendingIntent)
        }

        return builder.build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Kanal önem derecesi sonradan değiştirilemez; eski düşük önemli kanalı temizle.
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Vakit Alarmı",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Vakit alarmı; ses çalarken kilit ekranında tam ekran ve Durdur butonuyla görünür"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        stopPlayback()
        if (hasForegroundNotification) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            hasForegroundNotification = false
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.anttech.prayertimes.action.STOP_ADHAN"
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_VOLUME = "extra_volume"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_VIBRATION_ENABLED = "extra_vibration_enabled"
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_ORIGINAL_TRIGGER = "extra_original_trigger"
        const val EXTRA_IS_PRE_ALARM = "extra_is_pre_alarm"
        private const val CHANNEL_ID = "adhan_playback_v2"
        private const val LEGACY_CHANNEL_ID = "adhan_playback_v1"
        private const val REQUEST_STOP = 1
        private const val REQUEST_FULL_SCREEN = 2_000
        private const val REQUEST_SNOOZE = 1_000
        /** Vakit alarm kimlikleri bu aralığın altında kalır (~20 bin). */
        private const val PLAYBACK_NOTIFICATION_BASE = 1_000_000
        private const val PLAYBACK_NOTIFICATION_RANGE = 100_000
        private const val NOTIFICATION_ID = PLAYBACK_NOTIFICATION_BASE

        fun notificationIdFor(alarmId: Int): Int =
            PLAYBACK_NOTIFICATION_BASE + (alarmId % PLAYBACK_NOTIFICATION_RANGE)
    }
}
