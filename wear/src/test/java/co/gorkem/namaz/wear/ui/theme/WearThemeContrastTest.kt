package co.gorkem.namaz.wear.ui.theme

import androidx.wear.compose.material3.ColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class WearThemeContrastTest {

    private fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: androidx.compose.ui.graphics.Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    private val schemes: List<Pair<String, ColorScheme>> = listOf(
        "Emerald" to EmeraldColorScheme,
        "Sapphire" to SapphireColorScheme,
        "Amber" to AmberColorScheme,
        "Monochrome" to MonochromeColorScheme,
        "YumusakAydinlik" to YumusakAydinlikColorScheme,
        "TamAydinlik" to TamAydinlikColorScheme,
        "SamanKagidi" to SamanKagidiColorScheme,
        "Karanlik" to KaranlikColorScheme,
        "Galaksi" to GalaksiColorScheme,
        "GunBatimi" to GunBatimiColorScheme,
        "AmberGece" to AmberGeceColorScheme
    )

    @Test
    fun allWearThemes_meetMinimumContrast() {
        val failures = mutableListOf<String>()
        for ((name, scheme) in schemes) {
            val pairs = listOf(
                "onBackground/background" to contrast(scheme.onBackground, scheme.background),
                "onSurface/surfaceContainer" to contrast(scheme.onSurface, scheme.surfaceContainer),
                "onPrimary/primary" to contrast(scheme.onPrimary, scheme.primary),
                "onPrimaryContainer/primaryContainer" to contrast(scheme.onPrimaryContainer, scheme.primaryContainer)
            )
            for ((pair, ratio) in pairs) {
                if (ratio < 3.0) failures += "$name $pair=${"%.2f".format(ratio)}"
            }
        }
        assertTrue("Wear contrast failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }
}
