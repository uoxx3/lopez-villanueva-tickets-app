package lopez.villanueva.data.colors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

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

fun semanticTonalColorsFromText(
    seed: String,
    isDarkTheme: Boolean = false,
): DeterministicColors = semanticColorsFromText(seed, isDarkTheme, tonal = true)
    ?: tonalColorsFromText(seed, isDarkTheme)

fun semanticDeterministicColorsFromText(
    seed: String,
    isDarkTheme: Boolean = false,
): DeterministicColors = semanticColorsFromText(seed, isDarkTheme, tonal = false)
    ?: deterministicColorsFromText(seed, isDarkTheme)

private fun semanticColorsFromText(
    seed: String,
    isDarkTheme: Boolean,
    tonal: Boolean,
): DeterministicColors? {
    val normalized = Normalizer.normalize(seed.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("\\s+"), " ")
    val neutral = normalized in setOf(
        "closed", "cerrado", "cerrada", "solved", "resuelto", "resuelta",
        "total", "totales", "total tickets",
    )
    val hue: Number = when (normalized) {
        "new", "nuevo", "nueva" -> 200f
        "open", "abierto", "abierta" -> 145f
        "in progress", "en progreso", "en curso" -> 300f
        "pending", "pendiente" -> 28f
        "closed", "cerrado", "cerrada", "solved", "resuelto", "resuelta", "total tickets", "completado" -> 220f
        "total" -> 100f

        "low", "baja", "bajo" -> 195f
        "normal", "medium", "media", "medio" -> 215f
        "high", "alta", "alto" -> 28f
        "urgent", "urgente", "critical", "critica", "critico" -> 5f
        else -> return null
    }

    if (neutral) {
        return if (isDarkTheme) {
            DeterministicColors(
                container = Color.hsl(220f, 0.12f, if (tonal) 0.25f else 0.20f),
                content = Color.hsl(220f, 0.12f, 0.86f),
            )
        } else {
            DeterministicColors(
                container = Color.hsl(220f, 0.12f, if (tonal) 0.91f else 0.84f),
                content = Color.hsl(220f, 0.28f, 0.20f),
            )
        }
    }

    return if (isDarkTheme) {
        DeterministicColors(
            container = Color.hsl(
                hue.toFloat(),
                if (tonal) 0.48f else 0.56f,
                if (tonal) 0.24f else 0.30f
            ),
            content = Color.hsl(hue.toFloat(), 0.72f, if (tonal) 0.82f else 0.86f),
        )
    } else {
        DeterministicColors(
            container = Color.hsl(
                hue.toFloat(),
                if (tonal) 0.68f else 0.58f,
                if (tonal) 0.89f else 0.78f
            ),
            content = Color.hsl(hue.toFloat(), 0.72f, if (tonal) 0.25f else 0.20f),
        )
    }
}