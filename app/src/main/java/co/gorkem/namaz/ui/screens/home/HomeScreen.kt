package co.gorkem.namaz.ui.screens.home

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.usecase.PrayerDashboardData
import co.gorkem.namaz.ui.components.CountdownTimer
import co.gorkem.namaz.ui.components.UpdateBanner
import co.gorkem.namaz.ui.components.PrayerHeroCard
import co.gorkem.namaz.ui.components.PrayerTimesList
import co.gorkem.namaz.ui.components.SourceChipRow
import co.gorkem.namaz.ui.components.SpecialDayBanner
import co.gorkem.namaz.ui.theme.PillShape
import co.gorkem.namaz.util.DateTimeUtils
import co.gorkem.namaz.core.HijriDate
import co.gorkem.namaz.core.HijriDateAdjuster
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
    onLocationClick: () -> Unit,
    onNavigateToTesbihat: () -> Unit = {},
    onNavigateToCalendar: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onPrayerContextChanged: (co.gorkem.namaz.domain.model.PrayerName?) -> Unit = {}
) {
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val dashboard by viewModel.dashboardData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val locationInfo by viewModel.locationInfo.collectAsState()
    val needsLocationPermission by viewModel.needsLocationPermission.collectAsState()
    val needsBackgroundLocationPermission by viewModel.needsBackgroundLocationPermission.collectAsState()
    val nextPrayer by viewModel.nextPrayer.collectAsState()
    val ramadanCounters by viewModel.ramadanCounters.collectAsState()
    val specialDay by viewModel.specialDay.collectAsState()
    val isDefaultLocation by viewModel.isDefaultLocation.collectAsState()
    val shouldPromptNotifications by viewModel.shouldPromptNotifications.collectAsState()
    val dataSource by viewModel.dataSource.collectAsState()
    val iqamahEnabled by viewModel.iqamahEnabled.collectAsState()
    val iqamahMinutes by viewModel.iqamahMinutes.collectAsState()
    val hijriOffsetDays by viewModel.hijriOffsetDays.collectAsState()
    val hijriChangeAtMaghrib by viewModel.hijriChangeAtMaghrib.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val lastUpdatedMillis by viewModel.lastUpdatedMillis.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    val lastUpdatedFormatted = lastUpdatedMillis?.let { millis ->
        formatLastUpdated(
            millis = millis,
            nowZone = DateTimeUtils.zoneIdOrDefault(locationInfo.timezone),
            locale = Locale.getDefault()
        )
    }
    val lastUpdatedText = if (lastUpdatedFormatted != null) {
        stringResource(R.string.source_last_updated, lastUpdatedFormatted)
    } else {
        null
    }

    LaunchedEffect(dashboard?.currentPeriod?.prayerName) {
        onPrayerContextChanged(dashboard?.currentPeriod?.prayerName)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (isGranted) {
            viewModel.onLocationPermissionGranted()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    if (needsLocationPermission) {
        LocationPermissionScreen(
            onGrantPermission = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onSkip = { viewModel.onLocationPermissionDenied() },
            onChooseCity = onLocationClick
        )
        return
    }

    if (needsBackgroundLocationPermission) {
        BackgroundLocationPermissionDialog(
            onGrantPermission = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                viewModel.dismissBackgroundLocationPermission()
            },
            onDismiss = {
                viewModel.dismissBackgroundLocationPermission()
            }
        )
    }

    val locationDisplay = locationInfo.formattedName

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.nav_times),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            ),
            actions = {
                IconButton(onClick = onNavigateToCalendar) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = stringResource(R.string.nav_calendar),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onNavigateToSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        UpdateBanner()

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.home_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = error ?: stringResource(R.string.home_unknown_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.retry() }) {
                        Text(stringResource(R.string.home_retry))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onLocationClick) {
                        Text(stringResource(R.string.home_default_location_action))
                    }
                }
            }
            else -> {
                val resolvedZone = DateTimeUtils.zoneIdOrDefault(
                    prayerTimes.firstOrNull()?.timezone?.takeIf { it.isNotBlank() } ?: locationInfo.timezone
                )
                val todayDate = LocalDate.now(resolvedZone)
                val todayKey = todayDate.format(DateTimeUtils.DATE_FORMATTER)
                val todayTimes = prayerTimes.find { it.date == todayKey }
                val dash = dashboard

                if (dash != null && todayTimes != null) {
                    val hijriMonths = stringArrayResource(R.array.hijri_months)
                    val baseHijriDay = todayTimes.hijriDay.toIntOrNull()
                    val baseHijriYear = todayTimes.hijriYear.toIntOrNull()
                    val todayHijri = if (baseHijriDay != null && baseHijriYear != null && todayTimes.hijriMonthNumber in 1..12) {
                        HijriDate(baseHijriDay, todayTimes.hijriMonthNumber, baseHijriYear)
                    } else null
                    val tomorrowKey = todayDate.plusDays(1).format(DateTimeUtils.DATE_FORMATTER)
                    val tomorrowTimes = prayerTimes.find { it.date == tomorrowKey }
                    val tomorrowHijri = tomorrowTimes?.let { t ->
                        val day = t.hijriDay.toIntOrNull()
                        val year = t.hijriYear.toIntOrNull()
                        if (day != null && year != null && t.hijriMonthNumber in 1..12) {
                            HijriDate(day, t.hijriMonthNumber, year)
                        } else null
                    }
                    val now = LocalTime.now(resolvedZone)
                    val nowMinutes = now.hour * 60 + now.minute
                    val aksamMinutes = parseMinutesOfDay(todayTimes.aksam)
                    val adjustedHijri = if (todayHijri != null) {
                        runCatching {
                            HijriDateAdjuster.resolveForTime(
                                todayHijri = todayHijri,
                                tomorrowHijri = tomorrowHijri,
                                nowMinutesOfDay = nowMinutes,
                                maghribMinutesOfDay = aksamMinutes ?: Int.MAX_VALUE,
                                changeAtMaghrib = hijriChangeAtMaghrib,
                                offsetDays = hijriOffsetDays
                            )
                        }.getOrNull()
                    } else null
                    val hijriDay = adjustedHijri?.day ?: baseHijriDay ?: 0
                    val hijriMonthNumber = adjustedHijri?.month ?: todayTimes.hijriMonthNumber
                    val hijriYear = adjustedHijri?.year ?: baseHijriYear ?: 0
                    val hijriMonthName = hijriMonths.getOrElse(hijriMonthNumber - 1) { "" }
                    val hijriDateDisplay = "$hijriDay $hijriMonthName $hijriYear"

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            PrayerHeroCard(
                                dashboard = dash,
                                locationName = locationDisplay,
                                hijriDate = hijriDateDisplay,
                                ramadanCounters = ramadanCounters,
                                iqamahEnabled = iqamahEnabled,
                                iqamahMinutes = iqamahMinutes,
                                onLocationClick = onLocationClick,
                                onCountdownFinished = { viewModel.refreshDashboardImmediately() }
                            )
                        }
                        if (isDefaultLocation) {
                            item {
                                DefaultLocationBanner(onClick = onLocationClick)
                            }
                        }

                        if (shouldPromptNotifications) {
                            item {
                                NotificationPromptCard(
                                    onEnable = onNavigateToSettings,
                                    onDismiss = { viewModel.dismissNotificationPrompt() }
                                )
                            }
                        }

                        if (specialDay != null) {
                            item {
                                SpecialDayBanner(specialDay = specialDay)
                            }
                        }

                        if (dash.kerahatInfo != null || (dash.nextKerahatInfo != null && dash.nextKerahatInfo.remainingToStartMinutes <= 60)) {
                            item {
                                KerahatBanner(dashboard = dash)
                            }
                        }

                        item {
                            TesbihatQuickCard(
                                currentPeriodName = stringResource(dash.currentPeriod.prayerName.nameRes),
                                onClick = onNavigateToTesbihat
                            )
                        }

                        item {
                            Text(
                                text = stringResource(R.string.home_today_prayers),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp, bottom = 0.dp)
                            )
                        }

                        item {
                            PrayerTimesList(
                                prayerTime = todayTimes,
                                nextPrayer = dash.nextPrayer,
                                currentPrayerName = dash.currentPeriod.prayerName,
                                currentPeriodType = dash.currentPeriod.periodType
                            )
                        }

                        item {
                            SourceChipRow(
                                dataSource = dataSource,
                                isRefreshing = isRefreshing,
                                lastUpdatedText = lastUpdatedText,
                                onRefresh = { viewModel.refresh() }
                            )
                        }
                    }
            } else if (todayTimes != null) {
                val np = nextPrayer
                if (np != null) {
                    val dash = dashboard
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            CountdownTimer(
                                nextPrayer = np,
                                onCountdownFinished = { viewModel.refreshDashboardImmediately() }
                            )
                        }

                        if (specialDay != null) {
                            item {
                                SpecialDayBanner(specialDay = specialDay)
                            }
                        }

                        if (dash != null && (dash.kerahatInfo != null || (dash.nextKerahatInfo != null && dash.nextKerahatInfo.remainingToStartMinutes <= 60))) {
                            item {
                                KerahatBanner(dashboard = dash)
                            }
                        }

                        item {
                            TesbihatQuickCard(
                                currentPeriodName = null,
                                onClick = onNavigateToTesbihat
                            )
                        }

                        item {
                            Text(
                                text = stringResource(R.string.home_today_prayers),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        item {
                            PrayerTimesList(
                                prayerTime = todayTimes,
                                nextPrayer = np,
                                currentPrayerName = null,
                                currentPeriodType = null
                            )
                        }

                        item {
                            SourceChipRow(
                                dataSource = dataSource,
                                isRefreshing = isRefreshing,
                                lastUpdatedText = lastUpdatedText,
                                onRefresh = { viewModel.refresh() }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.home_no_data_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.home_no_data_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.retry() }) {
                            Text(stringResource(R.string.home_retry))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onLocationClick) {
                            Text(stringResource(R.string.home_default_location_action))
                        }
                    }
                }
            }
        }
    }
}

}

internal fun formatLastUpdated(millis: Long, nowZone: ZoneId, locale: Locale): String {
    val dateTime = Instant.ofEpochMilli(millis).atZone(nowZone)
    val today = LocalDate.now(nowZone)
    val pattern = if (dateTime.toLocalDate() == today) {
        "HH:mm"
    } else {
        "d MMM, HH:mm"
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(dateTime)
}

@Composable
private fun NotificationPromptCard(
    onEnable: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notification_enable_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = stringResource(R.string.notification_enable_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            TextButton(onClick = onEnable) {
                Text(stringResource(R.string.notification_enable_action))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.notification_enable_dismiss),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun DefaultLocationBanner(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.home_default_location_banner),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.home_default_location_action),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun KerahatBanner(dashboard: PrayerDashboardData) {
    val kerahat = dashboard.kerahatInfo
    val nextKerahat = dashboard.nextKerahatInfo

    AnimatedVisibility(
        visible = kerahat != null || (nextKerahat != null && nextKerahat.remainingToStartMinutes <= 60),
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut()
    ) {
        when {
            kerahat != null -> {
                KerahatChip(
                    text = stringResource(R.string.kerahat_vakti),
                    subtext = "${kerahat.remainingToEndMinutes} ${stringResource(R.string.kerahat_ends_in)}",
                    isActive = true
                )
            }
            nextKerahat != null && nextKerahat.remainingToStartMinutes <= 60 -> {
                KerahatChip(
                    text = "${stringResource(R.string.kerahat_vakti)} ${stringResource(R.string.kerahat_approaching)}",
                    subtext = "${nextKerahat.remainingToStartMinutes} ${stringResource(R.string.kerahat_starts_in)}",
                    isActive = false
                )
            }
        }
    }
}

@Composable
private fun KerahatChip(
    text: String,
    subtext: String,
    isActive: Boolean
) {
    val backgroundColor = if (isActive) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }

    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(backgroundColor)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = contentColor
        )
        Column {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun TesbihatQuickCard(
    currentPeriodName: String?,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = PillShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FilterVintage,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = if (currentPeriodName != null) {
                            stringResource(R.string.home_tesbihat_vakti_format, currentPeriodName)
                        } else {
                            stringResource(R.string.home_tesbihat_vakti)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.home_start_tesbihat),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.home_start_tesbihat),
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun LocationPermissionScreen(
    onGrantPermission: () -> Unit,
    onSkip: () -> Unit,
    onChooseCity: () -> Unit = onSkip
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.location_permission_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.location_permission_desc),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.location_permission_later_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onGrantPermission) {
            Text(stringResource(R.string.location_permission_grant))
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onChooseCity) {
            Text(stringResource(R.string.location_permission_manual_city))
        }
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(onClick = onSkip) {
            Text(stringResource(R.string.location_permission_skip))
        }
    }
}

@Composable
fun BackgroundLocationPermissionDialog(
    onGrantPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.bg_location_permission_title))
        },
        text = {
            Text(stringResource(R.string.bg_location_permission_desc))
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onGrantPermission) {
                Text(stringResource(R.string.bg_location_permission_grant))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.bg_location_permission_skip))
            }
        }
    )
}

private fun parseMinutesOfDay(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}


