package com.timetrace.feature.note

internal data class NoteReadingPosition(val paragraphHash: Int, val paragraphIndex: Int, val offsetInParagraph: Int) {
    fun encode(): String = "$paragraphHash:$paragraphIndex:$offsetInParagraph"

    fun locate(body: String): Int? {
        var start = 0
        var match: Int? = null
        var distance = Long.MAX_VALUE
        body.splitToSequence('\n').forEachIndexed { index, paragraph ->
            val indexDistance = kotlin.math.abs(index.toLong() - paragraphIndex)
            if (paragraph.hashCode() == paragraphHash && offsetInParagraph in paragraph.indices &&
                indexDistance < distance) {
                match = start + offsetInParagraph
                distance = indexDistance
            } else if (paragraph.hashCode() == paragraphHash && indexDistance == distance) {
                match = null
            }
            start += paragraph.length + 1
        }
        return match
    }

    companion object {
        fun capture(body: String, offset: Int): NoteReadingPosition? {
            if (offset !in body.indices) return null
            var start = 0
            body.splitToSequence('\n').forEachIndexed { index, paragraph ->
                val end = start + paragraph.length
                if (offset < end) return NoteReadingPosition(paragraph.hashCode(), index, maxOf(0, offset - start))
                start = end + 1
            }
            return null
        }

        fun decode(value: String?): NoteReadingPosition? {
            val parts = value?.split(':') ?: return null
            if (parts.size != 3) return null
            val hash = parts[0].toIntOrNull() ?: return null
            val paragraph = parts[1].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val offset = parts[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            return NoteReadingPosition(hash, paragraph, offset)
        }
    }
}
