package co.gorkem.namaz.ui.screens.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import co.gorkem.namaz.ui.theme.NamazMotion
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import co.gorkem.namaz.ui.components.EmptyState
import co.gorkem.namaz.ui.components.ErrorState
import co.gorkem.namaz.ui.components.LoadingState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerTime
import co.gorkem.namaz.util.DateTimeUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val locationInfo by viewModel.locationInfo.collectAsState()
    val selectedYear by viewModel.selectedYear.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()

    val listState = rememberLazyListState()
    val locale = LocalConfiguration.current.locales[0]
    var selectedDay by remember { mutableStateOf<PrayerTime?>(null) }

    LaunchedEffect(prayerTimes, selectedMonth, selectedYear) {
        if (prayerTimes.isNotEmpty()) {
            val todayIndex = prayerTimes.indexOfFirst { item ->
                try {
                    LocalDate.parse(item.date, DateTimeUtils.DATE_FORMATTER) == LocalDate.now()
                } catch (_: Exception) {
                    false
                }
            }
            val targetIndex = if (todayIndex != -1) maxOf(0, todayIndex - 3) else 0
            listState.scrollToItem(targetIndex)
        }
    }

    val locationDisplay = locationInfo.formattedName

    val monthYearText = try {
        val date = LocalDate.of(selectedYear, selectedMonth, 1)
        date.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    } catch (_: Exception) {
        stringResource(R.string.calendar_year_month_fallback, selectedMonth, selectedYear)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.calendar_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.prevMonth() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.calendar_prev_month),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    AnimatedContent(
                        targetState = selectedYear * 12 + selectedMonth,
                        transitionSpec = {
                            val dir = if (targetState >= initialState) 1 else -1
                            (slideInHorizontally(
                                animationSpec = tween(220, easing = NamazMotion.EmphasizedDecelerate),
                                initialOffsetX = { (it * 0.25f).toInt() * dir }
                            ) + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(160, easing = NamazMotion.EmphasizedAccelerate),
                                    targetOffsetX = { -(it * 0.25f).toInt() * dir }
                                ) + fadeOut(tween(140)))
                        },
                        label = "calendar_month_title"
                    ) { monthKey ->
                        val yr = (monthKey - 1) / 12
                        val mo = (monthKey - 1) % 12 + 1
                        val labelText = try {
                            LocalDate.of(yr, mo, 1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
                        } catch (_: Exception) {
                            monthYearText
                        }
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }

                    IconButton(onClick = { viewModel.nextMonth() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.calendar_next_month),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = locationDisplay,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            TextButton(onClick = { viewModel.goToToday() }) {
                Text(stringResource(R.string.calendar_go_today))
            }

            Spacer(modifier = Modifier.height(4.dp))

            val contentState = when {
                isLoading -> "loading"
                error != null -> "error"
                prayerTimes.isEmpty() -> "empty"
                else -> "list"
            }

            Crossfade(
                targetState = contentState,
                animationSpec = tween(220, easing = NamazMotion.EmphasizedDecelerate),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "calendar_content_state"
            ) { state ->
            when (state) {
                "loading" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingState(message = stringResource(R.string.home_loading))
                    }
                }
                "error" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(
                            title = stringResource(R.string.home_no_data_title),
                            message = error ?: stringResource(R.string.home_unknown_error),
                            onRetry = { viewModel.retry() }
                        )
                    }
                }
                "empty" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = stringResource(R.string.calendar_empty_title),
                            message = stringResource(R.string.calendar_empty_desc),
                            actionLabel = stringResource(R.string.home_retry),
                            onAction = { viewModel.retry() }
                        )
                    }
                }
                else -> {
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.calendar_date_header),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1.3f),
                                    textAlign = TextAlign.Center
                                )

                                listOf(
                                    R.string.prayer_imsak,
                                    R.string.prayer_gunes,
                                    R.string.prayer_ogle,
                                    R.string.prayer_ikindi,
                                    R.string.prayer_aksam,
                                    R.string.prayer_yatsi
                                ).forEach { resId ->
                                    Text(
                                        text = stringResource(resId),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(prayerTimes) { index, item ->
                                    val dateParsed = try {
                                        LocalDate.parse(item.date, DateTimeUtils.DATE_FORMATTER)
                                    } catch (_: Exception) {
                                        null
                                    }
                                    val isToday = dateParsed == LocalDate.now()
                                    val isNextToday = try {
                                        if (index < prayerTimes.lastIndex) {
                                            LocalDate.parse(prayerTimes[index + 1].date, DateTimeUtils.DATE_FORMATTER) == LocalDate.now()
                                        } else false
                                    } catch (_: Exception) {
                                        false
                                    }

                                    CalendarRow(item = item, locale = locale, onClick = { selectedDay = item })

                                    if (index < prayerTimes.lastIndex && !isToday && !isNextToday) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    selectedDay?.let { day ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedDay = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            val dateParsed = try {
                LocalDate.parse(day.date, DateTimeUtils.DATE_FORMATTER)
            } catch (_: Exception) {
                null
            }
            val dateTitle = dateParsed?.format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", locale)) ?: day.date
            val hijri = if (day.hijriDay.isNotEmpty() && day.hijriMonthNumber in 1..12) {
                "${day.hijriDay} ${DateTimeUtils.getShortHijriMonth(day.hijriMonthNumber, locale)} ${day.hijriYear}"
            } else ""
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = dateTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (hijri.isNotBlank()) {
                    Text(
                        text = hijri,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.calendar_day_prayers),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(3.dp))
                val names = listOf(
                    R.string.prayer_imsak,
                    R.string.prayer_gunes,
                    R.string.prayer_ogle,
                    R.string.prayer_ikindi,
                    R.string.prayer_aksam,
                    R.string.prayer_yatsi
                )
                day.getAllPrayers().forEachIndexed { index, (_, time) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(names[index]),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = time,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarRow(item: PrayerTime, locale: Locale, onClick: () -> Unit = {}) {
    val dateParsed = try {
        LocalDate.parse(item.date, DateTimeUtils.DATE_FORMATTER)
    } catch (_: Exception) {
        null
    }

    val isToday = dateParsed == LocalDate.now()

    val rowBg = if (isToday) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }

    val textStyle = if (isToday) {
        MaterialTheme.typography.bodyMedium.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    } else {
        MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = if (isToday) 4.dp else 0.dp, vertical = if (isToday) 2.dp else 0.dp)
            .background(
                color = rowBg,
                shape = if (isToday) RoundedCornerShape(10.dp) else RectangleShape
            )
            .then(
                if (isToday) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp)
                    )
                } else Modifier
            )
    ) {
        if (isToday) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .width(4.dp)
                    .height(22.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dateStr = dateParsed?.let {
                it.format(DateTimeFormatter.ofPattern("d E", locale))
            } ?: item.date

            Column(
                modifier = Modifier.weight(1.3f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = dateStr,
                    style = textStyle,
                    textAlign = TextAlign.Center
                )
                if (item.hijriDay.isNotEmpty() && item.hijriMonthNumber in 1..12) {
                    val shortMonth = DateTimeUtils.getShortHijriMonth(item.hijriMonthNumber, locale)
                    val hijriDisplay = "${item.hijriDay} $shortMonth"
                    Text(
                        text = hijriDisplay,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isToday) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }

            item.getAllPrayers().forEach { (_, time) ->
                Text(
                    text = time,
                    style = textStyle,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
