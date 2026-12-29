package com.timetrace.feature.note

/** IDs are local to one open document. Only Markdown crosses the repository boundary. */
internal enum class ListKind { CHECK, BULLET, ORDERED }

internal sealed interface NoteBlock {
    val id: Int
    val text: String
}

internal data class Paragraph(override val id: Int, override val text: String) : NoteBlock
internal data class HeadingItem(override val id: Int, override val text: String) : NoteBlock
internal data class QuoteItem(override val id: Int, override val text: String) : NoteBlock
internal data class CheckItem(override val id: Int, override val text: String, val checked: Boolean) : NoteBlock
internal data class BulletItem(override val id: Int, override val text: String) : NoteBlock
internal data class OrderedItem(override val id: Int, override val text: String, val number: Int) : NoteBlock
internal data class Divider(override val id: Int) : NoteBlock {
    override val text get() = ""
}

internal val NoteBlock.kind: ListKind? get() = when (this) {
    is CheckItem -> ListKind.CHECK
    is BulletItem -> ListKind.BULLET
    is OrderedItem -> ListKind.ORDERED
    else -> null
}

private val NoteBlock.hasPrefix get() = this !is Paragraph && this !is Divider

private fun NoteBlock.withText(text: String): NoteBlock = when (this) {
    is Paragraph -> copy(text = text)
    is HeadingItem -> copy(text = text)
    is QuoteItem -> copy(text = text)
    is CheckItem -> copy(text = text)
    is BulletItem -> copy(text = text)
    is OrderedItem -> copy(text = text)
    is Divider -> error("A divider has no editable text")
}

private fun ListKind.item(id: Int, text: String) = when (this) {
    ListKind.CHECK -> CheckItem(id, text, false)
    ListKind.BULLET -> BulletItem(id, text)
    ListKind.ORDERED -> OrderedItem(id, text, 1)
}

private val NoteBlock.marker get() = when (this) {
    is Paragraph -> ""
    is HeadingItem -> "## "
    is QuoteItem -> "> "
    is CheckItem -> if (checked) "- [x] " else "- [ ] "
    is BulletItem -> "- "
    is OrderedItem -> "$number. "
    is Divider -> "---"
}

private val orderedPrefix = Regex("""^[0-9]+\. """)
private val headingPrefix = Regex("""^#{1,6} """)
private val checkPrefix = Regex("""^- \[([ xX])](?: |$)""")

private fun specialLine(id: Int, line: String): NoteBlock? {
    val raw = line.trimStart(' ', '\t')
    if (raw.trimEnd() == "---") return Divider(id)
    headingPrefix.find(raw)?.let { return HeadingItem(id, raw.drop(it.value.length)) }
    if (raw.startsWith("> ")) return QuoteItem(id, raw.drop(2))
    checkPrefix.find(raw)?.let {
        return CheckItem(id, raw.drop(it.value.length), it.groupValues[1] != " ")
    }
    if (raw.startsWith("- ") || raw.startsWith("* ")) return BulletItem(id, raw.drop(2))
    orderedPrefix.find(raw)?.let { return OrderedItem(id, raw.drop(it.value.length), 1) }
    return null
}

private fun List<NoteBlock>.numbered(): List<NoteBlock> {
    var number = 0
    return map {
        if (it is OrderedItem) {
            number++
            if (number == it.number) it else it.copy(number = number)
        } else {
            number = 0
            it
        }
    }
}

internal data class BlockDoc(
    val blocks: List<NoteBlock>,
    val index: Int = 0,
    val start: Int = 0,
    val end: Int = start
) {
    val current get() = blocks[index]
    private val nextId get() = blocks.maxOf { it.id } + 1

    companion object {
        fun parse(source: String, firstId: Int = 0): BlockDoc {
            val result = mutableListOf<NoteBlock>()
            val prose = mutableListOf<String>()
            var id = firstId
            fun flush() {
                if (prose.isEmpty()) return
                result.add(Paragraph(id++, prose.joinToString("\n")))
                prose.clear()
            }
            for (line in source.lineSequence()) {
                val block = specialLine(if (prose.isEmpty()) id else id + 1, line)
                if (block == null) prose.add(line) else {
                    flush()
                    result.add(block)
                    id++
                }
            }
            flush()
            return BlockDoc(result.numbered())
        }
    }

    fun markdown() = blocks.joinToString("\n") { it.marker + it.text }

    fun visibleCharCount(title: String): Int =
        title.count(Char::isLetterOrDigit) + blocks.sumOf { it.text.count(Char::isLetterOrDigit) }

    fun focus(index: Int, start: Int, end: Int = start): BlockDoc {
        val length = blocks[index].text.length
        return copy(index = index, start = start.coerceIn(0, length), end = end.coerceIn(0, length))
    }

    // Search and reading positions refer to the original file, even before its first
    // edit canonicalizes indentation, CRLF and ordered markers.
    private inline fun lines(source: String, visit: (Int, Int, Int, Int, Int) -> Unit) {
        var raw = 0
        blocks.forEachIndexed { i, block ->
            var local = 0
            for (line in block.text.lineSequence()) {
                val stop = source.indexOfAny(charArrayOf('\r', '\n'), raw).let { if (it < 0) source.length else it }
                val prefix = if (block.hasPrefix) (stop - raw - line.length).coerceAtLeast(0) else 0
                visit(i, local, raw + prefix, stop, line.length)
                local += line.length + 1
                raw = if (source.startsWith("\r\n", stop)) stop + 2 else (stop + 1).coerceAtMost(source.length)
            }
        }
    }

    fun atSource(source: String, offset: Int): BlockDoc {
        lines(source) { i, local, from, stop, length ->
            if (offset <= stop) return focus(i, local + (offset - from).coerceIn(0, length))
        }
        return focus(blocks.lastIndex, Int.MAX_VALUE)
    }

    fun sourceOffset(source: String): Int {
        lines(source) { i, local, from, _, length ->
            if (i == index && end <= local + length) return from + end - local
        }
        return source.length
    }

    private fun replace(parts: List<NoteBlock>, target: Int, offset: Int): BlockDoc {
        val updated = blocks.toMutableList()
        updated.removeAt(index)
        updated.addAll(index, parts)
        return BlockDoc(updated.numbered(), index + target, offset)
    }

    private fun joinProse(): BlockDoc {
        val result = mutableListOf<NoteBlock>()
        var target = 0
        var caret = end
        blocks.forEachIndexed { i, block ->
            val prev = result.lastOrNull()
            if (prev is Paragraph && block is Paragraph) {
                if (i == index) caret += prev.text.length + 1
                result[result.lastIndex] = prev.copy(text = prev.text + "\n" + block.text)
            } else result.add(block)
            if (i == index) target = result.lastIndex
        }
        return BlockDoc(result, target, caret)
    }

    private val lineStart get() = current.text.lastIndexOf('\n', end - 1) + 1
    private val lineEnd get() = current.text.indexOf('\n', end).let { if (it < 0) current.text.length else it }

    private fun convertLine(block: NoteBlock, caret: Int): BlockDoc {
        val parts = mutableListOf<NoteBlock>()
        val id = nextId
        if (lineStart > 0) parts.add(Paragraph(id, current.text.take(lineStart - 1)))
        val target = parts.size
        parts.add(block)
        if (lineEnd < current.text.length) parts.add(Paragraph(id + 1, current.text.drop(lineEnd + 1)))
        return replace(parts, target, caret)
    }

    fun toggleList(kind: ListKind): BlockDoc {
        if (current is Divider) return belowDivider().toggleList(kind)
        if (current.kind == kind) return stripList().joinProse()
        return convertSelection(kind::item)
    }

    fun toggleHeading(): BlockDoc = when (current) {
        is Divider -> belowDivider().toggleHeading()
        is HeadingItem -> stripList().joinProse()
        else -> convertSelection(::HeadingItem)
    }

    fun toggleQuote(): BlockDoc = when (current) {
        is Divider -> belowDivider().toggleQuote()
        is QuoteItem -> stripList().joinProse()
        else -> convertSelection(::QuoteItem)
    }

    private fun convertSelection(item: (Int, String) -> NoteBlock): BlockDoc {
        if (current is Paragraph && start != end) {
            val text = current.text
            val from = minOf(start, end)
            val to = maxOf(start, end)
            val first = text.lastIndexOf('\n', from - 1) + 1
            // The exclusive end may be just past the last selected line break.
            val last = text.indexOf('\n', to - 1).let { if (it < 0) text.length else it }
            val lines = text.substring(first, last)
            if ('\n' in lines) return convertLines(item, first, last, lines)
            if (end > last) return focus(index, last).convertSelection(item)
        }
        return convertLine(item(current.id, current.text.substring(lineStart, lineEnd)), end - lineStart)
    }

    private fun convertLines(item: (Int, String) -> NoteBlock, first: Int, last: Int, lines: String): BlockDoc {
        var id = nextId
        val parts = mutableListOf<NoteBlock>()
        if (first > 0) parts.add(Paragraph(id++, current.text.take(first - 1)))
        var target = -1
        for (line in lines.lineSequence()) {
            if (line.isEmpty()) parts.add(Paragraph(id++, ""))
            else {
                target = parts.size
                parts.add(item(id++, line))
            }
        }
        if (target < 0) return this
        if (last < current.text.length) parts.add(Paragraph(id, current.text.drop(last + 1)))
        return replace(parts, target, parts[target].text.length).joinProse()
    }

    fun insertText(snippet: String): BlockDoc {
        if (snippet.isEmpty()) return this
        if (current is Divider) return belowDivider().insertText(snippet)
        val from = minOf(start, end)
        val caret = from + snippet.length
        return editText(current.text.replaceRange(from, maxOf(start, end), snippet), caret, caret)
    }

    fun hasCheckItems(): Boolean = blocks.any { it is CheckItem }

    fun hasCheckedItems(): Boolean = blocks.any { it is CheckItem && it.checked }

    fun uncheckAll(): BlockDoc {
        if (!hasCheckedItems()) return this
        return copy(blocks = blocks.map {
            if (it is CheckItem && it.checked) it.copy(checked = false) else it
        })
    }

    fun clearCheckedItems(): BlockDoc {
        if (!hasCheckedItems()) return this
        val kept = blocks.filterNot { it is CheckItem && it.checked }.numbered()
        if (kept.isEmpty()) return BlockDoc(listOf(Paragraph(nextId, "")))
        val target = kept.indexOfFirst { it.id == current.id }
        if (target < 0) return BlockDoc(kept, index.coerceAtMost(kept.lastIndex)).joinProse()
        val joined = BlockDoc(kept, target, end).joinProse()
        // Both selection endpoints move by the length of any preceding merged prose.
        return joined.focus(joined.index, joined.end + (start - end), joined.end)
    }

    fun toggleCheck(at: Int): BlockDoc {
        val item = blocks[at] as? CheckItem ?: return this
        return copy(blocks = blocks.toMutableList().apply { set(at, item.copy(checked = !item.checked)) })
    }

    private fun stripList() = replace(listOf(Paragraph(current.id, current.text)), 0, end)

    fun enter(): BlockDoc {
        if (current is Divider) return belowDivider()
        val left = current.text.take(minOf(start, end))
        val right = current.text.drop(maxOf(start, end))
        if (current is Paragraph) {
            val text = "$left\n$right"
            val caret = left.length + 1
            if (left.substringAfterLast('\n').trim() == "---") return paste(text, caret)
            return editText(text, caret, caret)
        }
        if (current.text.isEmpty()) return stripList().joinProse()
        val next = when (current) {
            is HeadingItem -> Paragraph(nextId, right)
            is QuoteItem -> QuoteItem(nextId, right)
            else -> requireNotNull(current.kind).item(nextId, right)
        }
        val split = replace(listOf(current.withText(left), next), 1, 0)
        return if (next is Paragraph) split.joinProse() else split
    }

    /** Only handles a selected divider or a collapsed caret at the block boundary. */
    fun backspace(): BlockDoc {
        if (start != 0 || end != 0) return this
        if (current is Divider) {
            if (blocks.size == 1) return BlockDoc(listOf(Paragraph(nextId, "")))
            val updated = blocks.toMutableList().apply { removeAt(index) }.numbered()
            return BlockDoc(updated).focus(index.coerceAtMost(updated.lastIndex),
                if (index == updated.size) Int.MAX_VALUE else 0).joinProse()
        }
        if (current.hasPrefix) return stripList()
        val prev = blocks.getOrNull(index - 1) ?: return this
        if (prev is Divider) return focus(index - 1, 0).backspace()
        val updated = blocks.toMutableList()
        updated.removeAt(index)
        // Only the first line can join a prefixed block. Keep remaining lines in prose.
        val text = current.text
        val head = if (prev is Paragraph) text else text.substringBefore('\n')
        updated[index - 1] = prev.withText(prev.text + head)
        if (head.length < text.length) updated.add(index, Paragraph(current.id, text.drop(head.length + 1)))
        return BlockDoc(updated.numbered(), index - 1, prev.text.length)
    }

    fun belowDivider(): BlockDoc {
        if (blocks.getOrNull(index + 1) is Paragraph) return focus(index + 1, 0)
        return replace(listOf(current, Paragraph(nextId, "")), 1, 0)
    }

    fun insertDivider(): BlockDoc {
        val id = nextId
        val parts = mutableListOf(if (current is Paragraph) current.withText(current.text.take(lineEnd)) else current,
            Divider(id))
        if (lineEnd < current.text.length) parts.add(Paragraph(id + 1, current.text.drop(lineEnd + 1)))
        return replace(parts, 1, 0).belowDivider()
    }

    fun endOfBody(): BlockDoc {
        val last = focus(blocks.lastIndex, Int.MAX_VALUE)
        return if (last.current is Divider) last.belowDivider() else last
    }

    // While the user is still typing dashes the raw line remains editable. Once
    // they leave it, keep the destination in the appropriate piece of prose.
    fun settleDivider(caret: Int? = null): BlockDoc {
        if (current !is Paragraph || "---" !in current.text) return this
        val from = lineStart
        val to = lineEnd
        if (caret != null && caret in from..to || current.text.substring(from, to).trim() != "---") return this
        val split = convertLine(Divider(current.id), 0)
        return when {
            caret == null -> split
            caret < from -> split.focus(split.index - 1, caret)
            else -> split.focus(split.index + 1, caret - to - 1)
        }
    }

    private fun editText(text: String, start: Int, end: Int): BlockDoc {
        val updated = blocks.toMutableList()
        updated[index] = current.withText(text)
        return BlockDoc(updated, index, start, end)
    }

    private fun paste(text: String, caret: Int): BlockDoc {
        val raw = current.marker + text
        val parsed = parse(raw, nextId)
        val at = parsed.atSource(raw, current.marker.length + caret)
        return replace(parsed.blocks, at.index, at.end).joinProse()
    }

    /** Handles a single field callback, including IMEs which commit several characters at once. */
    fun input(text: String, start: Int, end: Int = start, composing: Boolean = false): BlockDoc {
        if (current is Divider) {
            if (text.isEmpty()) return this
            val below = belowDivider()
            if (text == "\n") return below
            return below.input(text + below.current.text, start, end, composing)
        }
        val edited = editText(text, start, end)
        if (composing) return edited
        val from = minOf(this.start, this.end)
        val tail = current.text.length - maxOf(this.start, this.end)
        val insertedEnd = text.length - tail
        if (insertedEnd > from && end == insertedEnd) {
            val inserted = text.substring(from, insertedEnd)
            if (inserted == "\n" && text.regionMatches(0, current.text, 0, from) &&
                text.regionMatches(end, current.text, current.text.length - tail, tail)) return enter()
            if ('\n' in inserted || '\r' in inserted || inserted.length > 1 && current is Paragraph &&
                specialLine(0, inserted) != null && edited.lineStart == from) return paste(text, end)
        }
        if (current.hasPrefix && '\n' in text) return paste(text, end)
        if (start != end || end == 0 || text[end - 1] != ' ') return edited
        val prefix = text.substring(edited.lineStart, end)
        val raw = when (current) {
            is Paragraph -> prefix
            is BulletItem -> "- $prefix" // "- " has already converted before "[x] " is typed.
            else -> return edited
        }
        val item = specialLine(current.id, raw) ?: return edited
        if (!item.hasPrefix || item.text.isNotEmpty() || current is BulletItem && item !is CheckItem) return edited
        return edited.convertLine(item.withText(text.substring(end, edited.lineEnd)), 0)
    }
}
