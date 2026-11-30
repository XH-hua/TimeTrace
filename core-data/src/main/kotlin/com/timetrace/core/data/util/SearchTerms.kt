package com.timetrace.core.data.util

/**
 * Turns a typed query into the fixed number of LIKE patterns the DAO expects.
 *
 * Room cannot express a variable number of LIKE clauses without a RawQuery, so the
 * query takes a fixed set of slots and unused ones are filled with an empty string
 * (which the SQL ignores). Words are ANDed, so "会议 记录" narrows the result instead of
 * widening it — the previous single-substring search could never do that.
 */
object SearchTerms {

    /** Slots compiled into the search SQL. Words beyond this are dropped. */
    const val MAX_TERMS = 4

    /** The meaningful words in [query], in order. */
    fun words(query: String): List<String> =
        query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(MAX_TERMS)

    /**
     * Whether [query] contains an ASCII letter and therefore may be a pinyin (or English)
     * query. Such a query cannot be answered by SQL `LIKE` alone: `hyjl` is not a substring
     * of 「会议记录」, so the repositories switch to the in-memory matcher.
     */
    fun hasLetters(query: String): Boolean =
        words(query).any { word -> word.any { it in 'a'..'z' || it in 'A'..'Z' } }

    /** [words] padded to [MAX_TERMS] with empty strings. */
    fun slots(query: String): List<String> {
        val words = words(query)
        return List(MAX_TERMS) { words.getOrElse(it) { "" } }
    }
}
