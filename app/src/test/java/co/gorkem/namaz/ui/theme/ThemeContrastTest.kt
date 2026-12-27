package co.gorkem.namaz.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ThemeContrastTest {

    private fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: androidx.compose.ui.graphics.Color): Double {
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        val bright = maxOf(l1, l2)
        val dark = minOf(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    @Test
    fun allThemes_mainTextPairsMeetAaContrast() {
        val failures = mutableListOf<String>()
        for (theme in AppThemeSelection.entries) {
            for (dark in listOf(false, true)) {
                val scheme = theme.toColorScheme(darkTheme = dark)
                val pairs = listOf(
                    "onSurface/surface" to contrast(scheme.onSurface, scheme.surface),
                    "onBackground/background" to contrast(scheme.onBackground, scheme.background),
                    "onPrimary/primary" to contrast(scheme.onPrimary, scheme.primary),
                    "onSecondaryContainer/secondaryContainer" to contrast(scheme.onSecondaryContainer, scheme.secondaryContainer),
                    "onPrimaryContainer/primaryContainer" to contrast(scheme.onPrimaryContainer, scheme.primaryContainer)
                )
                for ((name, ratio) in pairs) {
                    if (ratio < 4.5) {
                        failures += "${theme.name} dark=$dark $name contrast=${"%.2f".format(ratio)}"
                    }
                }
            }
        }
        assertTrue("Contrast failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }
}
