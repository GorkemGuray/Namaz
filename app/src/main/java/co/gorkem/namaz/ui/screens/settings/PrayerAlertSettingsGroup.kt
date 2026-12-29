package co.gorkem.namaz.ui.screens.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import co.gorkem.namaz.ui.theme.NamazMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.UserPreferences
import co.gorkem.namaz.domain.usecase.PrayerAlertResolver

private val alertPrayers = listOf(
    PrayerName.IMSAK,
    PrayerName.OGLE,
    PrayerName.IKINDI,
    PrayerName.AKSAM,
    PrayerName.YATSI
)

@Composable
private fun alertModeLabel(mode: Int): String = when (mode) {
    PrayerAlertResolver.MODE_NOTIFICATION -> stringResource(R.string.alert_mode_notification)
    PrayerAlertResolver.MODE_ADHAN -> stringResource(R.string.alert_mode_adhan)
    PrayerAlertResolver.MODE_SILENT -> stringResource(R.string.alert_mode_silent)
    else -> stringResource(R.string.alert_mode_default)
}

@Composable
fun PrayerAlertSettingsGroup(
    preferences: UserPreferences,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPolicyAccess by remember { mutableStateOf(hasDndAccess(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPolicyAccess = hasDndAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_alert_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                alertPrayers.forEach { prayer ->
                    val currentMode = preferences.prayerAlertModes[prayer.name] ?: PrayerAlertResolver.MODE_DEFAULT
                    var expanded by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(prayer.nameRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box {
                            FilterChip(
                                selected = currentMode != PrayerAlertResolver.MODE_DEFAULT,
                                onClick = { expanded = true },
                                label = {
                                    Text(
                                        text = alertModeLabel(currentMode),
                                        fontWeight = if (currentMode != PrayerAlertResolver.MODE_DEFAULT) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                listOf(
                                    PrayerAlertResolver.MODE_DEFAULT,
                                    PrayerAlertResolver.MODE_NOTIFICATION,
                                    PrayerAlertResolver.MODE_ADHAN,
                                    PrayerAlertResolver.MODE_SILENT
                                ).forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(alertModeLabel(mode)) },
                                        onClick = {
                                            expanded = false
                                            viewModel.setPrayerAlertMode(prayer.name, mode)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ListItem(
            headlineContent = {
                Text(
                    text = stringResource(R.string.settings_silence_title),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            supportingContent = {
                Text(
                    text = stringResource(R.string.settings_silence_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            trailingContent = {
                Switch(checked = preferences.prayerSilenceEnabled, onCheckedChange = null)
            },
            colors = ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier
                .clip(MaterialTheme.shapes.large)
                .toggleable(
                    value = preferences.prayerSilenceEnabled,
                    role = Role.Switch,
                    onValueChange = { viewModel.setPrayerSilenceEnabled(it) }
                )
        )

        AnimatedVisibility(
            visible = preferences.prayerSilenceEnabled,
            enter = NamazMotion.expandVerticalEnter(),
            exit = NamazMotion.shrinkVerticalExit()
        ) {
            Column {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_silence_before),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 5, 10).forEach { minutes ->
                            val selected = preferences.prayerSilenceMinutesBefore == minutes
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setPrayerSilenceMinutesBefore(minutes) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.minutes_short_format, minutes),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_silence_duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 20, 30, 45).forEach { minutes ->
                            val selected = preferences.prayerSilenceDurationMinutes == minutes
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setPrayerSilenceDurationMinutes(minutes) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.minutes_short_format, minutes),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (!hasPolicyAccess) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.silence_access_needed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) {
                            Text(text = stringResource(R.string.silence_grant_access))
                        }
                    }
                }
            }
            }
        }
    }
}

private fun hasDndAccess(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return manager.isNotificationPolicyAccessGranted
}
