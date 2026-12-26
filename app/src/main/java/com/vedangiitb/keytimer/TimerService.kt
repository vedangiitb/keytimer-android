package com.vedangiitb.keytimer

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.*

class TimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdownJob: Job? = null
    private var alarmJob: Job? = null
    private var tone: ToneGenerator? = null
    private var durationSeconds: Long = 0L
    private var isRinging = false

    private val prefs by lazy { getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                durationSeconds = intent.getLongExtra(EXTRA_DURATION, 0L)
                if (durationSeconds > 0L) startNewCountdown(durationSeconds) else stopTimer()
            }
            ACTION_STOP -> stopTimer()
            ACTION_RESTART -> {
                if (durationSeconds <= 0L) durationSeconds = prefs.getLong(KEY_DURATION, 0L)
                if (durationSeconds > 0L) startNewCountdown(durationSeconds)
            }
            ACTION_FIRE -> ringAlarm()
            null -> restorePreviousState()
        }
        return START_STICKY
    }

    private fun startNewCountdown(seconds: Long) {
        stopAlarmSound()
        countdownJob?.cancel()
        isRinging = false
        getSystemService(NotificationManager::class.java).cancel(ALARM_NOTIFICATION_ID)

        durationSeconds = seconds
        val endAt = SystemClock.elapsedRealtime() + seconds * 1000L
        prefs.edit()
            .putLong(KEY_DURATION, seconds)
            .putLong(KEY_END_AT, endAt)
            .putBoolean(KEY_RINGING, false)
            .apply()

        startAsForeground(notification("Timer is running"))
        scheduleExpiry(endAt)
        runCountdown(endAt)
    }

    private fun runCountdown(endAt: Long) {
        countdownJob?.cancel()
        countdownJob = scope.launch {
            while (isActive) {
                val remainingMs = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                updateNotification("Time remaining: ${format(remainingMs / 1000L)}")
                if (remainingMs == 0L) {
                    ringAlarm()
                    break
                }
                delay(minOf(1000L, remainingMs))
            }
        }
    }

    private fun restorePreviousState() {
        durationSeconds = prefs.getLong(KEY_DURATION, 0L)
        if (durationSeconds <= 0L) {
            stopSelf()
            return
        }
        if (prefs.getBoolean(KEY_RINGING, false)) {
            ringAlarm()
            return
        }
        val endAt = prefs.getLong(KEY_END_AT, 0L)
        if (endAt <= SystemClock.elapsedRealtime()) {
            ringAlarm()
        } else {
            startAsForeground(notification("Timer is running"))
            scheduleExpiry(endAt)
            runCountdown(endAt)
        }
    }

    private fun scheduleExpiry(endAt: Long) {
        val alarmManager = getSystemService(AlarmManager::class.java)
        val pendingIntent = expiryPendingIntent()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAt, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAt, pendingIntent)
        }
    }

    private fun cancelExpiry() {
        getSystemService(AlarmManager::class.java).cancel(expiryPendingIntent())
    }

    private fun expiryPendingIntent(): PendingIntent {
        val intent = Intent(this, TimerReceiver::class.java).setAction(TimerReceiver.ACTION_FIRE)
        return PendingIntent.getBroadcast(
            this,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ringAlarm() {
        if (isRinging) return
        countdownJob?.cancel()
        cancelExpiry()
        isRinging = true
        prefs.edit().putBoolean(KEY_RINGING, true).apply()

        startAsForeground(notification("Alarm is active"))
        getSystemService(NotificationManager::class.java).notify(
            ALARM_NOTIFICATION_ID,
            notification("TIME'S UP — Volume Down: stop • Volume Up: restart", isAlarm = true)
        )

        tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        alarmJob = scope.launch {
            while (isActive) {
                tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                delay(1000L)
            }
        }
    }

    private fun stopAlarmSound() {
        alarmJob?.cancel()
        alarmJob = null
        tone?.release()
        tone = null
    }

    private fun stopTimer() {
        countdownJob?.cancel()
        stopAlarmSound()
        cancelExpiry()
        isRinging = false
        prefs.edit().clear().apply()
        getSystemService(NotificationManager::class.java).cancel(ALARM_NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startAsForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun notification(message: String, isAlarm: Boolean = false): Notification {
        val contentIntent = if (isAlarm) {
            Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        } else {
            Intent(this, MainActivity::class.java)
        }
        val openActivity = PendingIntent.getActivity(
            this,
            if (isAlarm) ALARM_REQUEST_CODE + 1 else ALARM_REQUEST_CODE + 2,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isAlarm) "KeyTimer — Time's up" else "KeyTimer")
            .setContentText(message)
            .setContentIntent(openActivity)
            .apply {
                if (isAlarm) setFullScreenIntent(openActivity, true)
            }
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, notification(message))
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Timer and alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Countdown status and alarm controls"
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun format(seconds: Long): String =
        "%02d:%02d:%02d".format(seconds / 3600L, (seconds % 3600L) / 60L, seconds % 60L)

    override fun onDestroy() {
        countdownJob?.cancel()
        stopAlarmSound()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_DURATION = "duration_seconds"
        const val ACTION_START = "com.vedangiitb.keytimer.START"
        const val ACTION_STOP = "com.vedangiitb.keytimer.STOP"
        const val ACTION_RESTART = "com.vedangiitb.keytimer.RESTART"
        const val ACTION_FIRE = "com.vedangiitb.keytimer.FIRE"

        private const val PREFS = "keytimer_state"
        private const val KEY_DURATION = "duration_seconds"
        private const val KEY_END_AT = "end_at_elapsed"
        private const val KEY_RINGING = "is_ringing"
        private const val CHANNEL_ID = "keytimer_channel"
        private const val NOTIFICATION_ID = 1101
        private const val ALARM_NOTIFICATION_ID = 1103
        private const val ALARM_REQUEST_CODE = 1102
    }
}
