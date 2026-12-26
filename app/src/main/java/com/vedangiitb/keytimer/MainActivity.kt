package com.vedangiitb.keytimer

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private var pendingDuration: Long? = null

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                KeyTimerScreen(
                    onStart = ::startTimer,
                    onStop = ::stopTimer,
                    onOpenAlarmSettings = ::openAlarmSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val seconds = pendingDuration ?: return
        if (canScheduleExactAlarms()) {
            pendingDuration = null
            launchTimer(seconds)
        }
    }

    private fun startTimer(seconds: Long) {
        if (!canScheduleExactAlarms()) {
            pendingDuration = seconds
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:$packageName")
                    )
                )
            }
            return
        }
        launchTimer(seconds)
    }

    private fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun launchTimer(seconds: Long) {
        val intent = Intent(this, TimerService::class.java)
            .setAction(TimerService.ACTION_START)
            .putExtra(TimerService.EXTRA_DURATION, seconds)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopTimer() {
        startService(Intent(this, TimerService::class.java).setAction(TimerService.ACTION_STOP))
    }

    private fun openAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 34) {
            val manager = getSystemService(NotificationManager::class.java)
            if (!manager.canUseFullScreenIntent()) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        } else {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }
}

@Composable
private fun KeyTimerScreen(
    onStart: (Long) -> Unit,
    onStop: () -> Unit,
    onOpenAlarmSettings: () -> Unit
) {
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(5) }
    var seconds by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("KEYTIMER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("A timer you can control
without looking.", fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(36.dp))
            Text("SET DURATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberPicker("Hours", hours, 99) { hours = it }
                Text(":", fontSize = 28.sp)
                NumberPicker("Minutes", minutes, 59) { minutes = it }
                Text(":", fontSize = 28.sp)
                NumberPicker("Seconds", seconds, 59) { seconds = it }
            }
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = {
                    val total = hours * 3600L + minutes * 60L + seconds
                    if (total > 0) {
                        onStart(total)
                        started = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !started && (hours + minutes + seconds > 0)
            ) {
                Text("START TIMER", fontWeight = FontWeight.Bold)
            }
            if (started) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onStop(); started = false },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("CANCEL TIMER") }
            }
            Spacer(Modifier.height(30.dp))
            HorizontalDivider()
            Spacer(Modifier.height(20.dp))
            Text("WHEN THE ALARM RINGS", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(14.dp))
            KeyHint("Volume Down", "Stop the beeping")
            Spacer(Modifier.height(10.dp))
            KeyHint("Volume Up", "Restart the same countdown")
            Spacer(Modifier.height(18.dp))
            OutlinedButton(onClick = onOpenAlarmSettings, modifier = Modifier.fillMaxWidth()) {
                Text("ALARM / LOCK-SCREEN SETTINGS")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "For hardware keys, the alarm screen must be visible. Android does not allow apps to capture volume keys globally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NumberPicker(label: String, value: Int, max: Int, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onChange(if (value == 0) max else value - 1) }) {
                Text("−", fontSize = 22.sp)
            }
            Text(value.toString().padStart(2, '0'), fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { onChange(if (value == max) 0 else value + 1) }) {
                Text("+", fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun KeyHint(key: String, description: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
            Text(key, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Text(description, style = MaterialTheme.typography.bodyMedium)
    }
}
