package lopez.villanueva.extensions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Suppress("unused")
fun Color.darker(fraction: Float = 0.2f): Color {
    val safeFraction = fraction.coerceIn(0f, 1f)
    return lerp(start = this, stop = Color.Black, fraction = safeFraction)
        .copy(alpha = this.alpha)
}

fun Color.lighten(fraction: Float = 0.2f): Color {
    val safeFraction = fraction.coerceIn(0f, 1f)
    return lerp(start = this, stop = Color.White, fraction = safeFraction)
        .copy(alpha = this.alpha)
}