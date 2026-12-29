package com.timetrace.feature.note

internal enum class LinkKind { URL, PHONE }

internal data class DetectedLink(
    val kind: LinkKind,
    val start: Int,
    val end: Int,
    val raw: String,
    val uri: String
)

private const val URL_CHAR = """[^\s\p{Z}<>"，。！？；：、（）《》【】“”‘’]"""
private val urlPattern = Regex(
    """(?<![A-Za-z0-9])(?:https?://$URL_CHAR+|www\.[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+(?:[/?#]$URL_CHAR*)?)""",
    RegexOption.IGNORE_CASE
)

private const val MOBILE = """(?:\+?86[ -]?)?1[3-9][0-9](?:[ -]?[0-9]{4}){2}"""
private const val LANDLINE = """0[0-9]{2,3}-[0-9]{7,8}"""
private const val SERVICE = """[48]00-[0-9]{3}-[0-9]{4}"""
private val phonePattern = Regex(
    """(?<![A-Za-z0-9+\p{Sc}])(?<![0-9]\.)(?:$MOBILE|$LANDLINE|$SERVICE)(?![A-Za-z0-9]|\.[0-9])"""
)

// Keep balanced delimiters in paths, e.g. /wiki/Function_(mathematics).
private fun String.trimUrlEnd(): String {
    var round = 0
    var square = 0
    var curly = 0
    var stop = 0
    forEachIndexed { index, char ->
        when (char) {
            '(' -> round++
            '[' -> square++
            '{' -> curly++
            ')' -> if (round > 0) round-- else return@forEachIndexed
            ']' -> if (square > 0) square-- else return@forEachIndexed
            '}' -> if (curly > 0) curly-- else return@forEachIndexed
            in ".,;:!?'" -> return@forEachIndexed
        }
        stop = index + 1
    }
    return take(stop)
}

internal fun detectLinks(text: String): List<DetectedLink> = buildList {
    fun addPhones(from: Int, until: Int) {
        if (until - from < 11) return
        for (match in phonePattern.findAll(text.substring(from, until))) {
            val start = from + match.range.first
            val raw = match.value
            val uri = "tel:" + raw.filter { it.isDigit() || it == '+' }
            add(DetectedLink(LinkKind.PHONE, start, start + raw.length, raw, uri))
        }
    }

    var cursor = 0
    for (match in urlPattern.findAll(text)) {
        val raw = match.value.trimUrlEnd()
        if (raw.endsWith("://")) continue
        val start = match.range.first
        addPhones(cursor, start)
        val uri = if (raw.startsWith("www.", ignoreCase = true)) "https://$raw" else raw
        cursor = start + raw.length
        add(DetectedLink(LinkKind.URL, start, cursor, raw, uri))
    }
    addPhones(cursor, text.length)
}

internal fun linkAt(links: List<DetectedLink>, offset: Int): DetectedLink? =
    links.firstOrNull { offset in it.start until it.end }
