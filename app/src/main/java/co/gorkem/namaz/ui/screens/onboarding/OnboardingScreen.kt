package co.gorkem.namaz.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.gorkem.namaz.R
import co.gorkem.namaz.ui.components.OrnamentStar
import co.gorkem.namaz.ui.theme.NamazTheme
import co.gorkem.namaz.ui.theme.ZumrutPalette
import co.gorkem.namaz.util.NotificationPermissionHelper
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val ONBOARDING_PAGE_COUNT = 4
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onOpenCitySelection: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    OnboardingContent(
        uiState = uiState,
        onRequestLocation = {
            if (uiState.hasLocationPermission) {
                viewModel.detectAndSaveCurrentLocation()
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        onOpenCitySelection = onOpenCitySelection,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (uiState.hasNotificationPermission) {
                    viewModel.enableNotificationsDirectly()
                } else if (uiState.notificationDenied && !NotificationPermissionHelper.shouldShowRationale(context)) {
                    NotificationPermissionHelper.openAppSettings(context)
                } else {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                viewModel.enableNotificationsDirectly()
            }
        },
        onOpenNotificationSettings = { NotificationPermissionHelper.openAppSettings(context) },
        onSelectReminderMinutes = viewModel::setNotificationMinutesBefore,
        onToggleVoice = viewModel::setPrayerVoiceEnabled,
        onToggleFullScreenAlarm = viewModel::setFullScreenAlarmEnabled,
        onOpenExactAlarmSettings = { openExactAlarmSettings(context) },
        onOpenBatterySettings = { openBatterySettings(context) },
        onFinish = { viewModel.completeOnboarding(onFinished) }
    )
}

@Composable
private fun OnboardingContent(
    uiState: OnboardingUiState,
    onRequestLocation: () -> Unit,
    onOpenCitySelection: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSelectReminderMinutes: (Int) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleFullScreenAlarm: (Boolean) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == ONBOARDING_PAGE_COUNT - 1

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: step indicator + skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = pagerState.currentPage + 1,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        (slideInVertically(tween(240, easing = EmphasizedDecelerate)) { it / 2 * direction } +
                            fadeIn(tween(220))) togetherWith
                            (slideOutVertically(tween(180)) { -it / 2 * direction } + fadeOut(tween(160)))
                    },
                    label = "step_label_anim"
                ) { step ->
                    Text(
                        text = stringResource(
                            R.string.onboarding_step_label,
                            step,
                            ONBOARDING_PAGE_COUNT
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OnboardingPageIndicator(
                    pageCount = ONBOARDING_PAGE_COUNT,
                    currentPage = pagerState.currentPage
                )

                Box(
                    modifier = Modifier.width(56.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isLastPage,
                        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
                        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.88f, animationSpec = tween(160))
                    ) {
                        TextButton(
                            onClick = onFinish,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Pager with depth, fade, and gentle vertical lift
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val visibility = (1f - pageOffset.coerceIn(0f, 1f))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = lerpFloat(0.93f, 1f, visibility)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerpFloat(0.35f, 1f, visibility)
                            translationY = (1f - visibility) * 18.dp.toPx()
                        }
                ) {
                    when (page) {
                        0 -> WelcomePage()
                        1 -> LocationPage(
                            uiState = uiState,
                            onRequestLocation = onRequestLocation,
                            onOpenCitySelection = onOpenCitySelection
                        )
                        2 -> NotificationsPage(
                            uiState = uiState,
                            onRequestNotifications = onRequestNotifications,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onSelectReminderMinutes = onSelectReminderMinutes,
                            onToggleVoice = onToggleVoice,
                            onToggleFullScreenAlarm = onToggleFullScreenAlarm
                        )
                        3 -> ReliabilityPage(
                            uiState = uiState,
                            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                            onOpenBatterySettings = onOpenBatterySettings
                        )
                    }
                }
            }

            // Bottom action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = pagerState.currentPage > 0,
                    enter = expandHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(tween(220)),
                    exit = shrinkHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeOut(tween(150))
                ) {
                    Row {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(52.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            page = (pagerState.currentPage - 1).coerceAtLeast(0),
                                            animationSpec = tween(420, easing = EmphasizedDecelerate)
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.onboarding_back),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = pagerState.currentPage + 1,
                                    animationSpec = tween(420, easing = EmphasizedDecelerate)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    AnimatedContent(
                        targetState = isLastPage,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(240, easing = EmphasizedDecelerate)) { it / 3 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 3 })
                        },
                        label = "cta_label_anim"
                    ) { last ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(
                                    if (last) R.string.onboarding_start else R.string.onboarding_next
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageIndicator(
    pageCount: Int,
    currentPage: Int
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
                label = "indicator_width"
            )
            val color by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                label = "indicator_color"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        WelcomeHeroCard()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FeatureHighlightRow(
                icon = Icons.Rounded.Schedule,
                title = stringResource(R.string.onboarding_feature_times_title),
                description = stringResource(R.string.onboarding_feature_times_desc)
            )
            FeatureHighlightRow(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.onboarding_feature_alerts_title),
                description = stringResource(R.string.onboarding_feature_alerts_desc)
            )
            FeatureHighlightRow(
                icon = Icons.Rounded.Explore,
                title = stringResource(R.string.onboarding_feature_companion_title),
                description = stringResource(R.string.onboarding_feature_companion_desc)
            )
        }
    }
}

@Composable
private fun WelcomeHeroCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_ambient")
    val starRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing)
        ),
        label = "watermark_rotation"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = EmphasizedDecelerate),
            repeatMode = RepeatMode.Reverse
        ),
        label = "active_node_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A2E26),
                        ZumrutPalette.EmeraldDeep,
                        ZumrutPalette.Emerald
                    )
                )
            )
            .border(
                width = 1.dp,
                color = ZumrutPalette.BrassSoft.copy(alpha = 0.22f),
                shape = RoundedCornerShape(32.dp)
            )
    ) {
        // Subtle radial brass glow behind the crescent
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ZumrutPalette.BrassSoft.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.minDimension * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.minDimension * 0.65f
            )
        }

        // Delicate corner geometric watermark — completely clear of center content
        OrnamentStar(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 0.dp, end = 0.dp)
                .size(136.dp)
                .graphicsLayer {
                    translationX = 36.dp.toPx()
                    translationY = (-32).dp.toPx()
                    rotationZ = starRotation
                },
            color = ZumrutPalette.BrassSoft.copy(alpha = 0.11f),
            strokeWidth = 1.8f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle app badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(ZumrutPalette.BrassSoft.copy(alpha = 0.8f))
                )
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ZumrutPalette.BrassSoft.copy(alpha = 0.9f)
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(ZumrutPalette.BrassSoft.copy(alpha = 0.8f))
                )
            }

            // Centerpiece: clean celestial arc + crescent + 5 prayer time nodes
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val w = size.width
                val h = size.height
                val arcWidth = w * 0.78f
                val arcLeft = (w - arcWidth) / 2f
                val arcTop = h * 0.24f
                val arcHeight = h * 1.28f

                // Horizon baseline
                drawLine(
                    color = ZumrutPalette.BrassSoft.copy(alpha = 0.22f),
                    start = Offset(w * 0.08f, h * 0.88f),
                    end = Offset(w * 0.92f, h * 0.88f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Sun/prayer trajectory arc
                drawArc(
                    color = ZumrutPalette.BrassSoft.copy(alpha = 0.35f),
                    startAngle = 192f,
                    sweepAngle = 156f,
                    useCenter = false,
                    topLeft = Offset(arcLeft, arcTop),
                    size = Size(arcWidth, arcHeight),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active progress portion of the arc
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            ZumrutPalette.Brass.copy(alpha = 0.45f),
                            ZumrutPalette.BrassSoft
                        )
                    ),
                    startAngle = 192f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = Offset(arcLeft, arcTop),
                    size = Size(arcWidth, arcHeight),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // 5 prayer nodes along the arc
                val anglesDeg = listOf(202.0, 232.0, 270.0, 308.0, 338.0)
                val cx = arcLeft + arcWidth / 2f
                val cy = arcTop + arcHeight / 2f
                val rx = arcWidth / 2f
                val ry = arcHeight / 2f
                anglesDeg.forEachIndexed { idx, deg ->
                    val rad = Math.toRadians(deg)
                    val px = cx + (rx * kotlin.math.cos(rad)).toFloat()
                    val py = cy + (ry * kotlin.math.sin(rad)).toFloat()
                    val isHighlighted = idx == 2
                    if (isHighlighted) {
                        drawCircle(
                            color = ZumrutPalette.BrassSoft.copy(alpha = 0.24f),
                            radius = (10f * glowPulse).dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = ZumrutPalette.BrassSoft,
                            radius = 4.5.dp.toPx(),
                            center = Offset(px, py)
                        )
                    } else {
                        drawCircle(
                            color = ZumrutPalette.EmeraldDeep,
                            radius = 4.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = ZumrutPalette.BrassSoft.copy(alpha = if (idx < 2) 0.9f else 0.45f),
                            radius = 3.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                // Refined crescent moon centered cleanly inside the dome of the arc
                val moonCenter = Offset(w * 0.5f, h * 0.56f)
                val outerR = 16.dp.toPx()
                val crescentPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = moonCenter.x - outerR,
                            top = moonCenter.y - outerR,
                            right = moonCenter.x + outerR,
                            bottom = moonCenter.y + outerR
                        )
                    )
                }
                val cutoutPath = Path().apply {
                    val shiftX = outerR * 0.42f
                    val shiftY = -outerR * 0.14f
                    val innerR = outerR * 0.84f
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = moonCenter.x + shiftX - innerR,
                            top = moonCenter.y + shiftY - innerR,
                            right = moonCenter.x + shiftX + innerR,
                            bottom = moonCenter.y + shiftY + innerR
                        )
                    )
                }
                val finalCrescent = Path.combine(
                    androidx.compose.ui.graphics.PathOperation.Difference,
                    crescentPath,
                    cutoutPath
                )
                drawPath(path = finalCrescent, color = ZumrutPalette.BrassSoft)

                // Small 4-point star beside crescent
                val starCenter = Offset(moonCenter.x + outerR * 0.62f, moonCenter.y - outerR * 0.48f)
                val sr = 3.2.dp.toPx()
                val starPath = Path().apply {
                    moveTo(starCenter.x, starCenter.y - sr)
                    quadraticTo(starCenter.x, starCenter.y, starCenter.x + sr, starCenter.y)
                    quadraticTo(starCenter.x, starCenter.y, starCenter.x, starCenter.y + sr)
                    quadraticTo(starCenter.x, starCenter.y, starCenter.x - sr, starCenter.y)
                    quadraticTo(starCenter.x, starCenter.y, starCenter.x, starCenter.y - sr)
                    close()
                }
                drawPath(path = starPath, color = ZumrutPalette.BrassSoft.copy(alpha = 0.9f))
            }

            // Bottom subtle caption row: 5 prayer names spaced cleanly
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val prayerLabels = listOf(
                    R.string.prayer_imsak,
                    R.string.prayer_ogle,
                    R.string.prayer_ikindi,
                    R.string.prayer_aksam,
                    R.string.prayer_yatsi
                )
                prayerLabels.forEachIndexed { idx, resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == 2) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (idx == 2) {
                            ZumrutPalette.BrassSoft
                        } else {
                            ZumrutPalette.Paper.copy(alpha = 0.62f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LocationPage(
    uiState: OnboardingUiState,
    onRequestLocation: () -> Unit,
    onOpenCitySelection: () -> Unit
) {
    val isLocationSet = uiState.selectedCityDisplay.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        StepHeaderEmblem(
            icon = Icons.Rounded.MyLocation,
            accentColor = MaterialTheme.colorScheme.primary
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_location_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.onboarding_location_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        AnimatedVisibility(
            visible = isLocationSet,
            enter = fadeIn(tween(260)) + expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(tween(180)) + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.onboarding_location_ready, uiState.selectedCityDisplay),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenCitySelection) {
                        Text(stringResource(R.string.onboarding_location_change))
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onRequestLocation,
                enabled = !uiState.isDetectingLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLocationSet) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isLocationSet) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                )
            ) {
                if (uiState.isDetectingLocation) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.onboarding_location_detecting))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.onboarding_location_grant),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenCitySelection,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationCity,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.onboarding_location_manual),
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        if (uiState.locationDenied && !isLocationSet) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.onboarding_location_denied_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.onboarding_location_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NotificationsPage(
    uiState: OnboardingUiState,
    onRequestNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSelectReminderMinutes: (Int) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleFullScreenAlarm: (Boolean) -> Unit
) {
    val notifReady = uiState.hasNotificationPermission && uiState.notificationsEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepHeaderEmblem(
            icon = if (notifReady) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
            accentColor = if (notifReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_notif_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.onboarding_notif_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Notification permission status + primary CTA
        val notifCardContainerColor by animateColorAsState(
            targetValue = if (notifReady) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            animationSpec = tween(320),
            label = "notif_card_bg"
        )
        val notifCardBorderColor by animateColorAsState(
            targetValue = if (notifReady) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
            animationSpec = tween(320),
            label = "notif_card_border"
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = notifCardContainerColor,
            border = BorderStroke(1.dp, notifCardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (notifReady) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (notifReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(
                            if (notifReady) R.string.onboarding_notif_status_on else R.string.onboarding_notif_status_off
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (notifReady) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (!notifReady) {
                    Button(
                        onClick = onRequestNotifications,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.onboarding_notif_enable_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (uiState.notificationDenied) {
                        TextButton(
                            onClick = onOpenNotificationSettings,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(stringResource(R.string.onboarding_notif_open_settings))
                        }
                    }
                }
            }
        }

        // Quick Notification Preferences Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_notif_reminder_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val minuteRows = listOf(listOf(0, 10), listOf(15, 30))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    minuteRows.forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowOptions.forEach { minutes ->
                                val selected = uiState.notificationMinutesBefore == minutes
                                val label = if (minutes == 0) {
                                    stringResource(R.string.onboarding_notif_at_time)
                                } else {
                                    stringResource(R.string.onboarding_notif_minutes_before, minutes)
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectReminderMinutes(minutes) },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                OnboardingToggleRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = stringResource(R.string.onboarding_notif_voice_title),
                    subtitle = stringResource(R.string.onboarding_notif_voice_desc),
                    checked = uiState.prayerVoiceEnabled,
                    onCheckedChange = onToggleVoice
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                OnboardingToggleRow(
                    icon = Icons.Rounded.Alarm,
                    title = stringResource(R.string.onboarding_notif_fullscreen_title),
                    subtitle = stringResource(R.string.onboarding_notif_fullscreen_desc),
                    checked = uiState.fullScreenAlarmEnabled,
                    onCheckedChange = onToggleFullScreenAlarm
                )
            }
        }
    }
}

@Composable
private fun OnboardingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ReliabilityPage(
    uiState: OnboardingUiState,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepHeaderEmblem(
            icon = Icons.Rounded.Alarm,
            accentColor = MaterialTheme.colorScheme.primary
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_ready_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.onboarding_ready_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        PermissionCheckCard(
            icon = Icons.Rounded.Alarm,
            title = stringResource(R.string.onboarding_perm_exact_title),
            description = stringResource(R.string.onboarding_perm_exact_desc),
            granted = uiState.hasExactAlarmPermission,
            onAction = onOpenExactAlarmSettings
        )

        PermissionCheckCard(
            icon = Icons.Rounded.BatteryChargingFull,
            title = stringResource(R.string.onboarding_perm_battery_title),
            description = stringResource(R.string.onboarding_perm_battery_desc),
            granted = uiState.isBatteryUnrestricted,
            onAction = onOpenBatterySettings
        )

        // Setup Summary Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_summary_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SummaryRow(
                    label = stringResource(R.string.onboarding_summary_location),
                    value = uiState.selectedCityDisplay.ifEmpty {
                        stringResource(R.string.onboarding_summary_default_city)
                    }
                )
                val notifOn = uiState.hasNotificationPermission && uiState.notificationsEnabled
                val notifSummary = if (notifOn) {
                    val timing = if (uiState.notificationMinutesBefore == 0) {
                        stringResource(R.string.onboarding_notif_at_time)
                    } else {
                        stringResource(R.string.onboarding_notif_minutes_before, uiState.notificationMinutesBefore)
                    }
                    "${stringResource(R.string.onboarding_summary_notif_on)} · $timing"
                } else {
                    stringResource(R.string.onboarding_summary_notif_off)
                }
                SummaryRow(
                    label = stringResource(R.string.onboarding_summary_notifications),
                    value = notifSummary
                )
            }
        }

        Text(
            text = stringResource(R.string.onboarding_later_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PermissionCheckCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val cardBg by animateColorAsState(
        targetValue = if (granted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(300),
        label = "perm_card_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (granted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        },
        animationSpec = tween(300),
        label = "perm_card_border"
    )
    val iconContainer by animateColorAsState(
        targetValue = if (granted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(300),
        label = "perm_icon_bg"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (granted) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (granted) {
                Text(
                    text = stringResource(R.string.onboarding_perm_granted),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_perm_allow),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StepHeaderEmblem(
    icon: ImageVector,
    accentColor: Color
) {
    Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center
    ) {
        OrnamentStar(
            modifier = Modifier.size(96.dp),
            color = ZumrutPalette.Brass.copy(alpha = 0.35f),
            strokeWidth = 2f
        )
        Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.14f),
            modifier = Modifier
                .size(64.dp)
                .border(1.dp, accentColor.copy(alpha = 0.3f), CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            NotificationPermissionHelper.openAppSettings(context)
        }
    }
}

private fun openBatterySettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.onFailure {
        NotificationPermissionHelper.openAppSettings(context)
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreview() {
    NamazTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                selectedCityDisplay = "Kadıköy, İstanbul",
                hasNotificationPermission = true,
                notificationsEnabled = true
            ),
            onRequestLocation = {},
            onOpenCitySelection = {},
            onRequestNotifications = {},
            onOpenNotificationSettings = {},
            onSelectReminderMinutes = {},
            onToggleVoice = {},
            onToggleFullScreenAlarm = {},
            onOpenExactAlarmSettings = {},
            onOpenBatterySettings = {},
            onFinish = {}
        )
    }
}
