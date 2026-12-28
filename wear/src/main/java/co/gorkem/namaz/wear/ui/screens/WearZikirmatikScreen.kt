package co.gorkem.namaz.wear.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.material3.*
import co.gorkem.namaz.wear.ui.WearZikirmatikViewModel

@Composable
fun WearZikirmatikScreen(
    viewModel: WearZikirmatikViewModel = hiltViewModel()
) {
    val mode by viewModel.currentMode.collectAsState()
    val interactiveStepIndex by viewModel.interactiveStepIndex.collectAsState()
    val interactiveCount by viewModel.interactiveCount.collectAsState()
    val freeCount by viewModel.freeCount.collectAsState()
    val freeTarget by viewModel.freeTarget.collectAsState()
    val context = LocalContext.current

    ScreenScaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WearModeTab(
                    text = stringResource(co.gorkem.namaz.wear.R.string.wear_free_counter),
                    selected = mode == 0,
                    onClick = { viewModel.setMode(0) }
                )
                Spacer(modifier = Modifier.width(6.dp))
                WearModeTab(
                    text = stringResource(co.gorkem.namaz.wear.R.string.wear_mode_tesbihat),
                    selected = mode == 1,
                    onClick = { viewModel.setMode(1) }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (mode) {
                    0 -> WearFreeCounter(
                        count = freeCount,
                        target = freeTarget,
                        viewModel = viewModel,
                        context = context
                    )
                    else -> {
                        val step = WearNamazTesbihatiSteps.steps.getOrNull(interactiveStepIndex)
                        if (step != null) {
                            AnimatedContent(
                                targetState = interactiveStepIndex,
                                transitionSpec = {
                                    val direction = if (targetState > initialState) 1 else -1
                                    slideInHorizontally(
                                        animationSpec = tween(300, easing = EaseInOut),
                                        initialOffsetX = { fullWidth -> fullWidth / 2 * direction }
                                    ) + fadeIn(tween(300)) togetherWith
                                    slideOutHorizontally(
                                        animationSpec = tween(300, easing = EaseInOut),
                                        targetOffsetX = { fullWidth -> fullWidth / 2 * -direction }
                                    ) + fadeOut(tween(300))
                                },
                                label = "tesbihat_step_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { stepIdx ->
                                val currentStep = WearNamazTesbihatiSteps.steps.getOrNull(stepIdx)
                                if (currentStep != null) {
                                    WearInteractiveFlow(
                                        step = currentStep,
                                        currentStepIndex = stepIdx,
                                        totalSteps = WearNamazTesbihatiSteps.steps.size,
                                        currentCount = interactiveCount,
                                        viewModel = viewModel,
                                        context = context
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

@Composable
private fun WearModeTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun WearInteractiveFlow(
    step: WearNamazTesbihatiStep,
    currentStepIndex: Int,
    totalSteps: Int,
    currentCount: Int,
    viewModel: WearZikirmatikViewModel,
    context: Context
) {
    if (step.type != WearStepType.COMPLETED) {
        if (step.type == WearStepType.PRAYER) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        if (step.textArabic.isNotEmpty()) {
                            Text(
                                text = step.textArabic,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    textAlign = TextAlign.Center
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Text(
                            text = step.textTurkish,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = step.meaning,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        if (!step.source.isNullOrBlank()) {
                            Text(
                                text = step.source,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { viewModel.nextInteractiveStep() },
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Text(stringResource(co.gorkem.namaz.wear.R.string.wear_continue), style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        } else {
            val target = step.targetCount
            val progress = (currentCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(300),
                label = "progress"
            )

            var scale by remember { mutableStateOf(1f) }
            LaunchedEffect(currentCount) {
                if (currentCount > 0) {
                    scale = 1.2f
                    kotlinx.coroutines.delay(70)
                    scale = 1f
                }
            }
            val animatedScale by animateFloatAsState(
                targetValue = scale,
                animationSpec = tween(70),
                label = "scale"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { viewModel.previousInteractiveStep() },
                        enabled = currentStepIndex > 0,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(co.gorkem.namaz.wear.R.string.wear_back),
                            modifier = Modifier.size(18.dp),
                            tint = if (currentStepIndex > 0) MaterialTheme.colorScheme.onSurfaceVariant else Color.Gray.copy(alpha = 0.3f)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(108.dp) // Large tap target matching the free counter
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                vibrate(context, isTargetReached = false)
                                viewModel.incrementInteractive {
                                    vibrate(context, isTargetReached = true)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            drawCircle(
                                color = Color.Gray.copy(alpha = 0.2f),
                                style = Stroke(width = 4.dp.toPx())
                            )
                        }

                        val primaryColor = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
                        ) {
                            Text(
                                text = currentCount.toString(),
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "/ $target",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = { viewModel.nextInteractiveStep() },
                        enabled = currentStepIndex < totalSteps - 1,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(co.gorkem.namaz.wear.R.string.wear_skip),
                            modifier = Modifier.size(18.dp),
                            tint = if (currentStepIndex < totalSteps - 1) MaterialTheme.colorScheme.onSurfaceVariant else Color.Gray.copy(alpha = 0.3f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FilledTonalButton(
                    onClick = { viewModel.resetInteractive() },
                    modifier = Modifier.height(36.dp).wrapContentWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(co.gorkem.namaz.wear.R.string.wear_restart) + " (${currentStepIndex + 1}/$totalSteps)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(co.gorkem.namaz.wear.R.string.wear_success),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = step.textTurkish,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = step.meaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    viewModel.resetInteractive()
                },
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text(stringResource(co.gorkem.namaz.wear.R.string.wear_done), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun WearFreeCounter(
    count: Int,
    target: Int,
    viewModel: WearZikirmatikViewModel,
    context: Context
) {
    val remainder = if (target > 0) count % target else 0
    val roundProgress = if (target > 0) {
        if (remainder == 0 && count > 0) 1f else remainder.toFloat() / target.toFloat()
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = roundProgress,
        animationSpec = tween(300),
        label = "progress"
    )

    var scale by remember { mutableStateOf(1f) }
    LaunchedEffect(count) {
        if (count > 0) {
            scale = 1.2f
            kotlinx.coroutines.delay(70)
            scale = 1f
        }
    }
    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = tween(70),
        label = "scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(co.gorkem.namaz.wear.R.string.wear_free_counter),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(108.dp) // Large touch dial
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    val newCount = count + 1
                    vibrate(context, isTargetReached = (target > 0 && newCount % target == 0))
                    viewModel.incrementFree()
                }
        ) {
            val medallionBrass = MaterialTheme.colorScheme.tertiary
            val medallionOff = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            val medallionPrimary = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f
                val beadRadius = radius * 0.045f
                val orbit = radius - beadRadius * 1.2f
                val beads = 33
                val active = (animatedProgress * beads).toInt()
                for (i in 0 until beads) {
                    val angle = (-90.0 + i * (360.0 / beads)) * Math.PI / 180.0
                    drawCircle(
                        color = if (i <= active && animatedProgress > 0f) medallionBrass else medallionOff,
                        radius = beadRadius,
                        center = androidx.compose.ui.geometry.Offset(
                            center.x + (orbit * kotlin.math.cos(angle)).toFloat(),
                            center.y + (orbit * kotlin.math.sin(angle)).toFloat()
                        )
                    )
                }
                val ringRadius = radius * 0.74f
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.2f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                if (target > 0) {
                    drawArc(
                        color = medallionPrimary,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(center.x - ringRadius, center.y - ringRadius),
                        size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )

                if (target > 0) {
                    Text(
                        text = "/ $target",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    if (count >= target) {
                        Text(
                            text = stringResource(
                                co.gorkem.namaz.wear.R.string.wear_zikir_round_count,
                                count / target
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { viewModel.resetFree() },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(co.gorkem.namaz.wear.R.string.wear_reset),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            FilledTonalButton(
                onClick = {
                    val nextTarget = when (target) {
                        0 -> 33
                        33 -> 99
                        99 -> 100
                        100 -> 1000
                        else -> 0
                    }
                    viewModel.setFreeTarget(nextTarget)
                },
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (target == 0) stringResource(co.gorkem.namaz.wear.R.string.wear_unlimited) else stringResource(co.gorkem.namaz.wear.R.string.wear_target) + ": $target" + if (count >= target) " ✓" else "",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

private fun vibrate(context: Context, isTargetReached: Boolean) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val duration = if (isTargetReached) 300L else 30L
        val amplitude = if (isTargetReached) 255 else 50
        vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(if (isTargetReached) 300L else 30L)
    }
}
