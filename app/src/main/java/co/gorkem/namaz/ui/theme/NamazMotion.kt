package co.gorkem.namaz.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment

/**
 * Material 3 Emphasized Motion tokens shared across the app.
 */
object NamazMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    const val DURATION_SHORT = 180
    const val DURATION_MEDIUM = 260
    const val DURATION_LONG = 340

    fun expandVerticalEnter(): EnterTransition =
        expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            expandFrom = Alignment.Top
        ) + fadeIn(tween(DURATION_MEDIUM, easing = EmphasizedDecelerate))

    fun shrinkVerticalExit(): ExitTransition =
        shrinkVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            shrinkTowards = Alignment.Top
        ) + fadeOut(tween(DURATION_SHORT, easing = EmphasizedAccelerate))

    fun counterRollSpec(): AnimatedContentTransitionScope<Int>.() -> ContentTransform = {
        val dir = if (targetState >= initialState) 1 else -1
        (slideInVertically(
            animationSpec = tween(200, easing = EmphasizedDecelerate),
            initialOffsetY = { it / 2 * dir }
        ) + fadeIn(tween(180))) togetherWith
            (slideOutVertically(
                animationSpec = tween(150, easing = EmphasizedAccelerate),
                targetOffsetY = { -it / 2 * dir }
            ) + fadeOut(tween(130)))
    }
}
