package com.timetrace.core.data.settings

import java.nio.charset.StandardCharsets
import java.util.Base64

internal const val MAX_SEARCH_HISTORY = 10

/** Most-recent unique terms first, capped at ten. */
internal fun mergeSearchHistory(existing: List<String>, term: String): List<String> {
    val query = term.trim()
    if (query.isEmpty()) return existing.take(MAX_SEARCH_HISTORY)
    return (listOf(query) + existing.filterNot { it == query }).take(MAX_SEARCH_HISTORY)
}

/** URL-safe Base64 keeps arbitrary query text safe for one Preferences string. */
internal fun encodeSearchHistory(items: List<String>): String =
    items.asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(MAX_SEARCH_HISTORY)
        .joinToString(".") { value ->
            Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.toByteArray(StandardCharsets.UTF_8))
        }

internal fun decodeSearchHistory(encoded: String?): List<String> {
    if (encoded.isNullOrEmpty()) return emptyList()
    return encoded.split('.')
        .asSequence()
        .mapNotNull { part ->
            runCatching {
                String(Base64.getUrlDecoder().decode(part), StandardCharsets.UTF_8)
            }.getOrNull()
        }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(MAX_SEARCH_HISTORY)
        .toList()
}
