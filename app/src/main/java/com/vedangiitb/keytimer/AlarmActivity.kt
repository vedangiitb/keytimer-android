package com.vedangiitb.keytimer

import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("TIME'S UP", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        Text("Your countdown has finished.", fontSize = 18.sp)
                        Spacer(Modifier.height(32.dp))
                        Text("VOLUME DOWN", fontWeight = FontWeight.Bold)
                        Text("Stop the alarm")
                        Spacer(Modifier.height(16.dp))
                        Text("VOLUME UP", fontWeight = FontWeight.Bold)
                        Text("Restart the same timer")
                        Spacer(Modifier.height(30.dp))
                        Button(
                            onClick = ::stopAlarm,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("STOP ALARM") }
                        OutlinedButton(
                            onClick = ::restartTimer,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("RESTART TIMER") }
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    stopAlarm()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    restartTimer()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun stopAlarm() {
        startService(Intent(this, TimerService::class.java).setAction(TimerService.ACTION_STOP))
        finish()
    }

    private fun restartTimer() {
        startService(Intent(this, TimerService::class.java).setAction(TimerService.ACTION_RESTART))
        finish()
    }
}
