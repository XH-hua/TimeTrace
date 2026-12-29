package com.timetrace.core.data.util

/**
 * Pinyin matching for the search screen, without a schema change.
 *
 * A Hanzi-only query keeps using the DAO's `LIKE`; a query containing ASCII letters is
 * answered in memory instead, because `hyjl` is not a substring of 「会议记录」 and no
 * amount of SQL indexing can change that. The conversion runs once per memo and is cached
 * by `(id, updatedAt)`; see [PinyinIndex].
 *
 * Deliberately not a full pinyin library: [PinyinTable] is a generated GB2312 table
 * (~58 KB of source, roughly 20 KB compressed) and every polyphone reading in it is
 * matched. Characters outside GB2312 simply get no pinyin match; the literal text match
 * still works for them.
 */
object Pinyin {

    /** How many reading combinations one string may expand to before we fall back. */
    private const val MAX_VARIANTS = 8

    /**
     * Converts [input] into the two strings a query can be a substring of: the initials
     * (`hyjl`) and the full readings (`huiyijilu`).
     *
     * Punctuation and whitespace contribute nothing, so 「会议，记录」 still matches
     * `hyjl`. ASCII letters are kept as themselves, which keeps an English query working
     * through the same path.
     */
    fun text(input: String): PinyinText {
        if (input.isEmpty()) return PinyinText.EMPTY
        return PinyinText(
            full = variants(input, initialsOnly = false),
            initials = variants(input, initialsOnly = true)
        )
    }

    private fun variants(input: String, initialsOnly: Boolean): List<String> {
        var result = listOf("")
        // Once the cartesian product passes the cap, the remaining characters use their
        // primary reading only. Without this a title with four polyphones would already
        // need sixteen strings, and a 400-character body would never finish.
        var overflowed = false
        for (raw in input) {
            val options: List<String> = optionsFor(raw, initialsOnly) ?: continue
            if (overflowed) {
                val primary = options.first()
                result = result.map { it + primary }
                continue
            }
            var total = result.size * options.size
            if (total > MAX_VARIANTS) {
                overflowed = true
                val primary = options.first()
                result = result.map { it + primary }
                continue
            }
            val next = ArrayList<String>(total)
            for (prefix in result) {
                for (option in options) next.add(prefix + option)
            }
            result = next
        }
        return result.distinct()
    }

    /** null for a character that contributes nothing (punctuation, unknown Hanzi). */
    private fun optionsFor(raw: Char, initialsOnly: Boolean): List<String>? {
        val lower = raw.lowercaseChar()
        if (lower in 'a'..'z') return listOf(lower.toString())
        val readings = readings()[raw] ?: return null
        return if (initialsOnly) {
            readings.map { it.first().toString() }.distinct()
        } else {
            readings
        }
    }

    /**
     * char → its tone-less readings, most common first. Parsed once from [PinyinTable];
     * splitting 57 KB is a one-off cost paid on the first pinyin query.
     */
    private fun readings(): Map<Char, List<String>> = Tables.readings

    private object Tables {
        val readings: Map<Char, List<String>> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            val map = HashMap<Char, List<String>>(7_000)
            PinyinTable.CHUNKS.forEach { chunk ->
                var start = 0
                while (start < chunk.length) {
                    val end = chunk.indexOf(';', start).let { if (it < 0) chunk.length else it }
                    if (end > start) {
                        val entry = chunk.substring(start, end)
                        map[entry[0]] = entry.substring(1).split(',')
                    }
                    start = end + 1
                }
            }
            map
        }
    }
}

/** What a memo's text looks like to a pinyin query. */
data class PinyinText(
    val full: List<String>,
    val initials: List<String>
) {
    /** [term] is already lowercased by the caller. */
    fun matches(term: String): Boolean {
        if (term.isEmpty()) return false
        return full.any { it.contains(term) } || initials.any { it.contains(term) }
    }

    companion object {
        val EMPTY = PinyinText(emptyList(), emptyList())
    }
}

/**
 * Per-memo cache of [Pinyin.text] results, keyed by id and updatedAt so an edit invalidates
 * its entry without any listener. Search runs on every keystroke; converting titles and
 * bodies each time would make an ASCII query proportional to the whole library.
 */
object PinyinIndex {

    /** Only the beginning of a long memo is indexed; pinyin search is for titles in practice. */
    const val BODY_CHARS = 400

    /** A memo's two fields, converted lazily by the repository only when needed. */
    class Entry(titleSource: String, contentSource: String) {
        private val titleSource = titleSource
        private val bodySource = contentSource.take(BODY_CHARS)

        val title: PinyinText by lazy { Pinyin.text(titleSource) }
        val body: PinyinText by lazy { Pinyin.text(bodySource) }

        fun matches(term: String): Boolean = title.matches(term) || body.matches(term)
    }

    private const val MAX_ENTRIES = 2_048

    private data class Cached(val updatedAt: Long, val entry: Entry)

    private val cache = java.util.concurrent.ConcurrentHashMap<String, Cached>()

    fun forget(id: String) { cache.remove(id) }

    fun of(id: String, updatedAt: Long, title: String, content: String): Entry {
        val hit = cache[id]
        if (hit != null && hit.updatedAt == updatedAt) return hit.entry
        if (cache.size > MAX_ENTRIES) cache.clear()
        val entry = Entry(title, content)
        cache[id] = Cached(updatedAt, entry)
        return entry
    }
}
