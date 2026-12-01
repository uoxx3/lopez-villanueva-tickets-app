package lopez.villanueva.extensions

fun String?.orElse(content: String): String {
    return this ?: content
}