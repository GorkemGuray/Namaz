package co.gorkem.namaz.service

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.gorkem.namaz.LocaleManager
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.ui.theme.NamazTheme
import co.gorkem.namaz.ui.theme.ZumrutPalette

class PrayerAlarmActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.applyLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAndRemoveTask()
            }
        })
        showOverLockScreen()
        val prayerNameStr = intent.getStringExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_NAME) ?: PrayerName.OGLE.name
        val prayerTime = intent.getStringExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_TIME) ?: ""
        val cityName = intent.getStringExtra(PrayerAlarmActionReceiver.EXTRA_CITY_NAME) ?: ""
        val notificationId = intent.getIntExtra(PrayerAlarmActionReceiver.EXTRA_NOTIFICATION_ID, -1)
        val windowEnd = intent.getLongExtra(PrayerAlarmActionReceiver.EXTRA_WINDOW_END_MS, 0L)
        val prayer = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrDefault(PrayerName.OGLE)
        val canSnooze = windowEnd <= 0L || windowEnd - System.currentTimeMillis() >= PrayerAlarmActionReceiver.SNOOZE_MIN_REMAIN_MS

        setContent {
            NamazTheme {
                AlarmScreen(
                    prayerName = prayer,
                    prayerTime = prayerTime,
                    cityName = cityName,
                    canSnooze = canSnooze,
                    onDismiss = {
                        sendAction(NotificationHelper.ACTION_DISMISS, prayer, prayerTime, cityName, notificationId, windowEnd)
                        finishAndRemoveTask()
                    },
                    onSnooze = {
                        sendAction(NotificationHelper.ACTION_SNOOZE, prayer, prayerTime, cityName, notificationId, windowEnd)
                        finishAndRemoveTask()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun sendAction(
        action: String,
        prayer: PrayerName,
        prayerTime: String,
        cityName: String,
        notificationId: Int,
        windowEnd: Long
    ) {
        val intent = Intent(this, PrayerAlarmActionReceiver::class.java).apply {
            this.action = action
            putExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_NAME, prayer.name)
            putExtra(PrayerAlarmActionReceiver.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(PrayerAlarmActionReceiver.EXTRA_CITY_NAME, cityName)
            putExtra(PrayerAlarmActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(PrayerAlarmActionReceiver.EXTRA_WINDOW_END_MS, windowEnd)
        }
        sendBroadcast(intent)
    }
}

@Composable
private fun AlarmScreen(
    prayerName: PrayerName,
    prayerTime: String,
    cityName: String,
    canSnooze: Boolean,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit
) {
    val localizedName = stringResource(prayerName.nameRes)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.alarm_screen_title),
                style = MaterialTheme.typography.labelLarge,
                color = ZumrutPalette.BrassSoft,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = localizedName,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center
            )
            if (prayerTime.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = prayerTime,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                )
            }
            if (cityName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = cityName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(44.dp))
            if (canSnooze) {
                Button(
                    onClick = onSnooze,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZumrutPalette.BrassSoft,
                        contentColor = Color(0xFF2B1E05)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = stringResource(R.string.alarm_screen_snooze),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Text(
                    text = stringResource(R.string.alarm_screen_last_chance),
                    style = MaterialTheme.typography.labelMedium,
                    color = ZumrutPalette.BrassSoft
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = stringResource(R.string.alarm_screen_dismiss),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
