package com.lamz.data.system

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.ServiceCompat
import com.lamz.BuildConfig
import com.lamz.di.IoDispatcher
import com.lamz.domain.repository.AlarmSoundRepository
import com.lamz.presentation.alarm_alert.AlarmAlertActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import androidx.core.net.toUri
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class AlarmRingService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var activeAlarmStateHolder: ActiveAlarmStateHolder

    @Inject
    lateinit var powerManager: PowerManager

    @Inject
    lateinit var alarmSoundRepository: AlarmSoundRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var screenWakeLock: PowerManager.WakeLock? = null
    private var autoStopJob: Job? = null
    private var audioStartJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopAlarmAndFinish()
                return START_NOT_STICKY
            }

            ACTION_START_ALARM -> {
                val payload = AlarmTriggerPayload.fromIntent(intent)
                if (payload == null) {
                    Log.w(TAG, "ACTION_START_ALARM received without valid payload; stopping.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startAlarm(payload)
            }

            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startAlarm(payload: AlarmTriggerPayload) {
        releasePlaybackResources()
        acquireTemporaryWakeLock()

        activeAlarmStateHolder.setActiveAlarm(payload)

        val fullScreenIntent = AlarmAlertActivity.createIntent(this, payload)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            FULLSCREEN_REQUEST_CODE,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = createStopIntent(this)
        val dismissPendingIntent = PendingIntent.getService(
            this,
            DISMISS_REQUEST_CODE,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = notificationHelper.buildAlarmRingNotification(
            payload = payload,
            fullScreenPendingIntent = fullScreenPendingIntent,
            dismissPendingIntent = dismissPendingIntent,
        )

        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            NotificationHelper.ALARM_FOREGROUND_NOTIFICATION_ID,
            notification,
            foregroundServiceType,
        )

        startAlarmAudio(perPrayerRingtoneUri = payload.ringtoneUri)
        startAlarmVibration()
        scheduleAutoStop()
    }

    private fun startAlarmAudio(perPrayerRingtoneUri: String?) {
        val manager = getSystemService(AUDIO_SERVICE) as? AudioManager
        audioManager = manager

        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        requestAlarmAudioFocus(manager, alarmAttributes)

        audioStartJob?.cancel()
        audioStartJob = serviceScope.launch {
            val savedGlobalUriString = try {
                withContext(ioDispatcher) {
                    alarmSoundRepository.getRingtonePreference().uri
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read saved ringtone preference; using system default.", e)
                null
            }

            val candidateUris = buildList {
                perPrayerRingtoneUri?.takeIf { it.isNotBlank() }?.let { raw ->
                    runCatching { raw.toUri() }.getOrNull()?.let(::add)
                }
                savedGlobalUriString?.takeIf { it.isNotBlank() }?.let { raw ->
                    runCatching { raw.toUri() }.getOrNull()?.let(::add)
                }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let(::add)
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let(::add)
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let(::add)
            }.distinct()

            if (candidateUris.isEmpty()) {
                Log.w(TAG, "No alarm ringtone URI available on device.")
                return@launch
            }

            for (uri in candidateUris) {
                if (tryStartMediaPlayer(uri, alarmAttributes)) {
                    return@launch
                }
            }
            Log.e(TAG, "Unable to play any alarm ringtone URI.")
        }
    }

    private fun tryStartMediaPlayer(
        soundUri: Uri,
        alarmAttributes: AudioAttributes,
    ): Boolean {
        val player = MediaPlayer()
        return try {
            player.apply {
                setAudioAttributes(alarmAttributes)
                setDataSource(applicationContext, soundUri)
                isLooping = true
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    false
                }
                prepare()
                start()
            }
            mediaPlayer = player
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaPlayer with USAGE_ALARM for uri=$soundUri", e)
            try {
                player.release()
            } catch (_: Exception) {
                // Ignore cleanup failure on already broken MediaPlayer
            }
            false
        }
    }

    private fun requestAlarmAudioFocus(
        manager: AudioManager?,
        attributes: AudioAttributes,
    ) {
        if (manager == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(attributes)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { }
                .build()
            audioFocusRequest = request
            manager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                null,
                AudioManager.STREAM_ALARM,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE,
            )
        }
    }

    private fun startAlarmVibration() {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vib.hasVibrator()) return
        vibrator = vib

        val pattern = longArrayOf(0L, 650L, 450L, 650L, 900L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val effect = VibrationEffect.createWaveform(pattern, 0)
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vib.vibrate(effect, attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(pattern, 0)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vib.vibrate(effect, audioAttrs)
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun acquireTemporaryWakeLock() {
        releaseWakeLock()
        val lock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "$packageName:PrayerAlarmRingWakeLock",
        ).apply {
            setReferenceCounted(false)
            acquire(AUTO_STOP_TIMEOUT_MS + WAKE_LOCK_BUFFER_MS)
        }
        wakeLock = lock

        if (!powerManager.isInteractive) {
            @Suppress("DEPRECATION")
            val displayLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "$packageName:PrayerAlarmScreenWakeLock",
            ).apply {
                setReferenceCounted(false)
                acquire(SCREEN_WAKE_LOCK_TIMEOUT_MS)
            }
            screenWakeLock = displayLock
        }
    }

    private fun scheduleAutoStop() {
        autoStopJob?.cancel()
        autoStopJob = serviceScope.launch {
            delay(AUTO_STOP_TIMEOUT_MS.milliseconds)
            stopAlarmAndFinish()
        }
    }

    private fun stopAlarmAndFinish() {
        audioStartJob?.cancel()
        audioStartJob = null
        autoStopJob?.cancel()
        autoStopJob = null
        releasePlaybackResources()
        releaseWakeLock()
        activeAlarmStateHolder.clearActiveAlarm()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlaybackResources() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.reset()
                player.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing MediaPlayer", e)
        } finally {
            mediaPlayer = null
        }

        audioManager?.let { manager ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { request ->
                    manager.abandonAudioFocusRequest(request)
                }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(null)
            }
        }
        audioFocusRequest = null

        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling vibrator", e)
        } finally {
            vibrator = null
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { lock ->
                if (lock.isHeld) {
                    lock.release()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing WakeLock", e)
        } finally {
            wakeLock = null
        }

        try {
            screenWakeLock?.let { lock ->
                if (lock.isHeld) {
                    lock.release()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing screen WakeLock", e)
        } finally {
            screenWakeLock = null
        }
    }

    override fun onDestroy() {
        audioStartJob?.cancel()
        autoStopJob?.cancel()
        releasePlaybackResources()
        releaseWakeLock()
        activeAlarmStateHolder.clearActiveAlarm()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmRingService"
        private const val AUTO_STOP_TIMEOUT_MS = 5L * 60L * 1000L
        private const val WAKE_LOCK_BUFFER_MS = 30_000L
        private const val SCREEN_WAKE_LOCK_TIMEOUT_MS = 10_000L
        private const val FULLSCREEN_REQUEST_CODE = 9101
        private const val DISMISS_REQUEST_CODE = 9102

        val ACTION_START_ALARM = "${BuildConfig.APPLICATION_ID}.action.START_PRAYER_ALARM"
        val ACTION_STOP_ALARM = "${BuildConfig.APPLICATION_ID}.action.STOP_PRAYER_ALARM"

        fun createStartIntent(
            context: Context,
            payload: AlarmTriggerPayload,
        ): Intent = Intent(context, AlarmRingService::class.java).apply {
            action = ACTION_START_ALARM
            payload.writeToIntent(this)
        }

        fun createStopIntent(context: Context): Intent =
            Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
    }
}
