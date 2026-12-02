package lopez.villanueva.data.serialization

import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

object AppJson {
    val format: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    inline fun <reified T> encode(value: T): String = format.encodeToString(value)

    inline fun <reified T> decode(source: String): T = format.decodeFromString(source)

    fun parse(source: String): JsonElement = format.parseToJsonElement(source)

    fun parseOrNull(source: String): JsonElement? = try {
        parse(source)
    } catch (_: SerializationException) {
        null
    }

    fun stringify(value: JsonElement): String =
        format.encodeToString(JsonElement.serializer(), value)
}
