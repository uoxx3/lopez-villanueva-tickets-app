package lopez.villanueva.extensions

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun String.toInstant(): Instant = Instant.parse(this)

fun formatDateIsoUtc(
    instant: String,
    outputFormat: String,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String = instant.toInstant().let {
    val dateAtZone = it.atZone(zoneId)
    val formatter = DateTimeFormatter.ofPattern(outputFormat, locale)

    return dateAtZone.format(formatter)
}