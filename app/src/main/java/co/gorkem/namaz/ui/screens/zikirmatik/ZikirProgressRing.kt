package co.gorkem.namaz.ui.screens.zikirmatik

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.gorkem.namaz.R
import co.gorkem.namaz.ui.theme.ZumrutPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ZikirProgressRing(
    currentCount: Int,
    targetCount: Int,
    animatedProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = if (targetCount > 0) {
        stringResource(R.string.zikirmatik_ring_desc, currentCount, targetCount)
    } else {
        stringResource(R.string.zikirmatik_ring_desc_unlimited, currentCount)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "medallion_scale"
    )
    val smoothProgress by animateFloatAsState(
        targetValue = (animatedProgress * 1000f).let { it / 1000f },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "medallion_progress"
    )
    val roundProgress = if (targetCount > 0) {
        val remainder = currentCount % targetCount
        if (remainder == 0 && currentCount > 0) 1f else remainder.toFloat() / targetCount.toFloat()
    } else {
        0f
    }
    val smoothRound by animateFloatAsState(
        targetValue = roundProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "medallion_round"
    )
    val primary = MaterialTheme.colorScheme.primary
    val brass = MaterialTheme.colorScheme.tertiary
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val centerTop = MaterialTheme.colorScheme.primaryContainer
    val centerBottom = MaterialTheme.colorScheme.surfaceContainerLow
    val countColor = MaterialTheme.colorScheme.onPrimaryContainer
    val targetColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
    val beadOff = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .clip(CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val beadRadius = radius * 0.055f
            val beadOrbit = radius - beadRadius * 1.4f
            val beads = 33
            val activeBeads = (smoothProgress * beads).toInt()
            for (i in 0 until beads) {
                val angle = (-90.0 + i * (360.0 / beads)) * Math.PI / 180.0
                val pos = Offset(
                    center.x + (beadOrbit * cos(angle)).toFloat(),
                    center.y + (beadOrbit * sin(angle)).toFloat()
                )
                drawCircle(
                    color = if (i <= activeBeads && smoothProgress > 0f) brass.copy(alpha = 0.95f) else beadOff,
                    radius = beadRadius,
                    center = pos
                )
            }
            val ringRadius = radius * 0.76f
            drawCircle(
                color = track,
                radius = ringRadius,
                center = center,
                style = Stroke(width = radius * 0.075f)
            )
            drawArc(
                color = primary,
                startAngle = -90f,
                sweepAngle = 360f * smoothRound,
                useCenter = false,
                topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                style = Stroke(width = radius * 0.075f, cap = StrokeCap.Round)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(centerTop, centerBottom)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = currentCount.toString(),
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = countColor,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = if (targetCount > 0) "/ $targetCount" else "∞",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = targetColor
                )
                if (targetCount > 0 && currentCount >= targetCount) {
                    val completedRounds = currentCount / targetCount
                    Text(
                        text = "Tur $completedRounds",
                        style = MaterialTheme.typography.labelSmall,
                        color = brass,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
