package lopez.villanueva.data.colors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.security.MessageDigest

data class DeterministicColors(
    val container: Color,
    val content: Color
)

fun deterministicColorsFromText(
    seed: String,
    isDarkTheme: Boolean = false,
    normalize: Boolean = true
): DeterministicColors {
    val preparedSeed = if (normalize) seed.trim().lowercase() else seed
    val bytes = MessageDigest
        .getInstance("SHA-256")
        .digest(preparedSeed.toByteArray(Charsets.UTF_8))

    val unsignedInt = ((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF)
    val fraction = (unsignedInt.toLong() and 0xFFFFFFFFL).toFloat() / 0xFFFFFFFFL.toFloat()

    val hue = fraction * 360f
    // Término medio: colores con buena presencia pero sin ser demasiado chillones ni sosos
    val saturation = if (isDarkTheme) 0.45f else 0.52f
    val lightness = if (isDarkTheme) 0.35f else 0.80f

    val containerColor = Color.hsl(
        hue = hue,
        saturation = saturation,
        lightness = lightness
    )
    val contentColor = if (containerColor.luminance() > 0.35f) {
        Color(0xFF121212)
    } else {
        Color.White
    }

    return DeterministicColors(
        container = containerColor,
        content = contentColor
    )
}

fun tonalColorsFromText(
    seed: String,
    isDarkTheme: Boolean = false,
    normalize: Boolean = true
): DeterministicColors {
    val preparedInput = if (normalize) seed.trim().lowercase() else seed
    val bytes = MessageDigest.getInstance("SHA-256")
        .digest(preparedInput.toByteArray(Charsets.UTF_8))

    val unsignedInt = ((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF)

    val hue = ((unsignedInt.toLong() and 0xFFFFFFFFL).toFloat() / 0xFFFFFFFFL.toFloat()) * 360f

    return if (isDarkTheme) {
        DeterministicColors(
            container = Color.hsl(hue = hue, saturation = 0.45f, lightness = 0.24f),
            content = Color.hsl(hue = hue, saturation = 0.80f, lightness = 0.82f)
        )
    } else {
        DeterministicColors(
            container = Color.hsl(hue = hue, saturation = 0.70f, lightness = 0.88f),
            content = Color.hsl(hue = hue, saturation = 0.75f, lightness = 0.25f)
        )
    }
}