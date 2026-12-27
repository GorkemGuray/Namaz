package co.gorkem.namaz.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import co.gorkem.namaz.domain.model.PrayerName

// ============================================================================
// ATMOSPHERIC PRAYER-TIME GRADIENTS
// Soft, muted, diffuse — like real sky light.
// Only 3 stops. Colors are close in tone so transitions feel misty/cloud-like.
// ============================================================================

/**
 * İmsak — Twilight before dawn.
 * Night indigo overhead melts into a whisper of warm horizon glow.
 * Feels like: cool air, silence, first hint of light beneath the clouds.
 */
private val ImsakGradient = listOf(
    Color(0xFF0E1B22),
    Color(0xFF1D3439),
    Color(0xFF6B5E4A)
)

/**
 * Güneş — Sunrise.
 * Cool slate sky above, soft warm sand at the horizon.
 * Feels like: fresh morning air, golden light touching rooftops.
 */
private val GunesGradient = listOf(
    Color(0xFF22403C),
    Color(0xFF56756A),
    Color(0xFFD8B076)
)

/**
 * Öğle — Midday.
 * Clear cerulean melting into pale airy blue.
 * Feels like: open sky, calm, bright but not harsh.
 */
private val OgleGradient = listOf(
    Color(0xFF1F4E4A),
    Color(0xFF3F7A70),
    Color(0xFF7FA79B)
)

/**
 * İkindi — Late afternoon.
 * Cool grey above, gentle golden warmth below.
 * Feels like: long shadows, warm light on walls, peaceful.
 */
private val IkindiGradient = listOf(
    Color(0xFF24423E),
    Color(0xFF5F6650),
    Color(0xFFC2A165)
)

/**
 * Akşam — Sunset.
 * Deep dusty purple overhead, faded rose-taupe at horizon.
 * NOT neon orange. Real sunset is muted by atmosphere.
 * Feels like: the day's last breath, calm, melancholic beauty.
 */
private val AksamGradient = listOf(
    Color(0xFF2A1F2A),
    Color(0xFF5A3C44),
    Color(0xFF9C7350)
)

/**
 * Yatsı — Night.
 * Near-black overhead, soft deep blue-grey below.
 * Feels like: quiet, starlight, cool air.
 */
private val YatsiGradient = listOf(
    Color(0xFF07110F),
    Color(0xFF10251F),
    Color(0xFF1D3A32)
)

private val DefaultGradient = listOf(
    Color(0xFF0E3B32),
    Color(0xFF145B48),
    Color(0xFF1D6D58)
)

// ============================================================================
// Public APIs
// ============================================================================

/**
 * Returns a diffuse, atmospheric gradient for the hero card.
 * Diagonal angle (topStart → bottomEnd) so light feels natural, not mechanical.
 */
@Composable
fun prayerHeroGradient(prayer: PrayerName?): Brush {
    val target = when (prayer) {
        PrayerName.IMSAK -> ImsakGradient
        PrayerName.GUNES -> GunesGradient
        PrayerName.OGLE -> OgleGradient
        PrayerName.IKINDI -> IkindiGradient
        PrayerName.AKSAM -> AksamGradient
        PrayerName.YATSI -> YatsiGradient
        null -> DefaultGradient
    }

    val animatedColors = target.mapIndexed { index, color ->
        val animated by animateColorAsState(
            targetValue = color,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessVeryLow  // very slow, gentle drift
            ),
            label = "grad_$index"
        )
        animated
    }

    // Diagonal gradient: light flows from top-start to bottom-end
    // like real sky light hitting at an angle
    return Brush.linearGradient(
        colors = animatedColors,
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

/**
 * Extremely subtle ambient tint for the screen background.
 * Barely perceptible — only adds a faint mood.
 */
@Composable
fun prayerAmbientColor(prayer: PrayerName?): Color {
    val base = when (prayer) {
        PrayerName.IMSAK -> Color(0xFF4A4055)
        PrayerName.GUNES -> Color(0xFF8A7A6A)
        PrayerName.OGLE -> Color(0xFF6A9AB8)
        PrayerName.IKINDI -> Color(0xFF9A8A6A)
        PrayerName.AKSAM -> Color(0xFF7A5A5A)
        PrayerName.YATSI -> Color(0xFF2A2A3A)
        null -> Color.Transparent
    }

    val animated by animateColorAsState(
        targetValue = base.copy(alpha = 0.03f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "ambient"
    )
    return animated
}

/**
 * Countdown accent — still functional for urgency.
 * On the hero card this is overridden to white for readability.
 */
@Composable
fun countdownAccentColor(remainingMinutes: Long): Color {
    return when {
        remainingMinutes <= 5 -> MaterialTheme.colorScheme.error
        remainingMinutes <= 15 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
}

/**
 * A soft highlight color used for small decorative elements.
 */
@Composable
fun prayerHighlightColor(prayer: PrayerName?): Color {
    return when (prayer) {
        PrayerName.IMSAK -> Color(0xFFAA9AAA)
        PrayerName.GUNES -> Color(0xFFD4B494)
        PrayerName.OGLE -> Color(0xFF94B8C8)
        PrayerName.IKINDI -> Color(0xFFC4A882)
        PrayerName.AKSAM -> Color(0xFFB09080)
        PrayerName.YATSI -> Color(0xFF8A8AA0)
        null -> MaterialTheme.colorScheme.primary
    }
}
