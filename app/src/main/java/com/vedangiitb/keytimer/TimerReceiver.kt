package com.vedangiitb.keytimer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_FIRE) return
        val serviceIntent = Intent(context, TimerService::class.java)
            .setAction(TimerService.ACTION_FIRE)
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        const val ACTION_FIRE = "com.vedangiitb.keytimer.ALARM_FIRE"
    }
}
