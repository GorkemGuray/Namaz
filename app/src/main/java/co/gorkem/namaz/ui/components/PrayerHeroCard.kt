package co.gorkem.namaz.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.usecase.PrayerDashboardData
import co.gorkem.namaz.domain.usecase.IqamahCalculator
import co.gorkem.namaz.domain.usecase.PeriodType
import co.gorkem.namaz.domain.usecase.RamadanCounters
import co.gorkem.namaz.ui.theme.HeroCardShape
import co.gorkem.namaz.ui.theme.prayerHeroGradient
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PrayerHeroCard(
    dashboard: PrayerDashboardData,
    locationName: String,
    hijriDate: String = "",
    ramadanCounters: RamadanCounters? = null,
    iqamahEnabled: Boolean = false,
    iqamahMinutes: Int = 10,
    onLocationClick: () -> Unit = {},
    onCountdownFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val gradient = prayerHeroGradient(dashboard.currentPeriod.prayerName)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(HeroCardShape)
            .background(gradient)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.42f)
                        )
                    )
                )
        )
        OrnamentStar(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp)
                .size(148.dp),
            color = co.gorkem.namaz.ui.theme.ZumrutPalette.BrassSoft.copy(alpha = 0.17f),
            strokeWidth = 2.2f
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (locationName.isNotBlank()) {
                    HeroLocationChip(
                        locationName = locationName,
                        onClick = onLocationClick,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (hijriDate.isNotBlank()) {
                    Text(
                        text = hijriDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = co.gorkem.namaz.ui.theme.ZumrutPalette.BrassSoft,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val periodLabel = when (dashboard.currentPeriod.periodType) {
                    PeriodType.SABAH -> stringResource(R.string.period_sabah)
                    PeriodType.KUSLUK -> stringResource(R.string.period_kusluk)
                    else -> stringResource(dashboard.currentPeriod.prayerName.nameRes)
                } + " " + stringResource(R.string.period_vakti)

                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.home_in_prayer_time),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dashboard.currentPeriod.startTime.format(TIME_FORMAT),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(co.gorkem.namaz.ui.theme.ZumrutPalette.BrassSoft.copy(alpha = 0.8f))
                    )
                    Text(
                        text = dashboard.currentPeriod.endTime.format(TIME_FORMAT),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                if (iqamahEnabled) {
                    val useNextPrayer = dashboard.currentPeriod.periodType == PeriodType.KUSLUK ||
                        dashboard.currentPeriod.prayerName == PrayerName.GUNES
                    val basePrayer = if (useNextPrayer) dashboard.nextPrayer.prayerName else dashboard.currentPeriod.prayerName
                    val baseTime = if (useNextPrayer) {
                        runCatching { LocalTime.parse(dashboard.nextPrayer.prayerTime, TIME_FORMAT) }.getOrNull()
                    } else {
                        dashboard.currentPeriod.startTime
                    }
                    if (baseTime != null) {
                        val iqamahTime = IqamahCalculator.iqamahTime(baseTime, iqamahMinutes).format(TIME_FORMAT)
                        Text(
                            text = stringResource(basePrayer.nameRes) + " • " +
                                stringResource(R.string.iqamah_time_label, iqamahTime),
                            style = MaterialTheme.typography.labelMedium,
                            color = co.gorkem.namaz.ui.theme.ZumrutPalette.BrassSoft
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .height(1.dp)
                    .background(co.gorkem.namaz.ui.theme.ZumrutPalette.BrassSoft.copy(alpha = 0.30f))
            )

            if (ramadanCounters != null) {
                RamadanCountdownRow(
                    ramadanCounters = ramadanCounters,
                    onCountdownFinished = onCountdownFinished
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.home_next_prayer),
                            style = MaterialTheme.typography.labelSmall,
                            color = co.gorkem.namaz.ui.theme.ZumrutPalette.BrassSoft
                        )
                        AnimatedContent(
                            targetState = dashboard.nextPrayer.prayerName,
                            transitionSpec = {
                                scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                ) + fadeIn() togetherWith
                                scaleOut(targetScale = 1.15f) + fadeOut()
                            },
                            label = "next_prayer_name"
                        ) { name ->
                            Text(
                                text = stringResource(name.nameRes),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                        Text(
                            text = dashboard.nextPrayer.prayerTime,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }

                    CountdownDisplay(
                        targetPrayerTimeInMillis = dashboard.nextPrayer.targetPrayerTimeInMillis,
                        textColor = Color.White,
                        textAlign = TextAlign.End,
                        onCountdownFinished = onCountdownFinished
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroLocationChip(
    locationName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(MaterialTheme.shapes.small)
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.2f)),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_my_location),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = Color.White.copy(alpha = 0.9f)
        )
        Text(
            text = locationName,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.95f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CountdownDisplay(
    targetPrayerTimeInMillis: Long,
    textColor: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    onCountdownFinished: () -> Unit = {}
) {
    var remainingSeconds by remember { mutableLongStateOf(0L) }

    val currentOnFinished by rememberUpdatedState(onCountdownFinished)
    LaunchedEffect(targetPrayerTimeInMillis) {
        while (true) {
            val nowWall = System.currentTimeMillis()
            val remaining = ((targetPrayerTimeInMillis - nowWall) / 1000).coerceAtLeast(0)
            remainingSeconds = remaining
            if (nowWall >= targetPrayerTimeInMillis + 1200) {
                currentOnFinished()
                break
            }
            delay(1000L)
        }
    }

    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60

    val displayText = when {
        hours > 0 -> String.format("%02d:%02d:%02d", hours, minutes, seconds)
        minutes > 0 -> String.format("%02d:%02d", minutes, seconds)
        else -> String.format("%02ds", seconds)
    }

    val subLabel = when {
        hours > 0 -> stringResource(R.string.home_hours_left)
        minutes > 0 -> stringResource(R.string.home_minutes_left)
        else -> stringResource(R.string.home_seconds_left)
    }
    Column(
        horizontalAlignment = if (textAlign == TextAlign.End) Alignment.End else Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.displaySmall.copy(
                fontFeatureSettings = "tnum"
            ),
            color = textColor,
            textAlign = textAlign
        )
        Text(
            text = subLabel,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.68f),
            textAlign = textAlign,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")
