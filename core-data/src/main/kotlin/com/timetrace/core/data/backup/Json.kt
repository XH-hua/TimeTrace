package com.timetrace.core.data.backup

/**
 * The parsed shape of a backup document.
 *
 * Hand-written rather than taken from kotlinx.serialization: the app ships no
 * serialisation dependency, the format is fixed, and keeping this in pure Kotlin means
 * the export -> import round trip can be covered by ordinary JVM unit tests (org.json
 * would only exist on the device).
 */
sealed interface JsonValue {
    data class Obj(val fields: Map<String, JsonValue>) : JsonValue
    data class Arr(val items: List<JsonValue>) : JsonValue
    data class Str(val value: String) : JsonValue
    data class Num(val value: Double) : JsonValue
    data class Bool(val value: Boolean) : JsonValue
    data object Null : JsonValue
}

/** Thrown for anything malformed or unrecognised, so callers can show one message. */
class JsonParseException(message: String) : Exception(message)

internal fun JsonValue.objOrNull(): JsonValue.Obj? = this as? JsonValue.Obj

internal fun JsonValue.Obj.str(key: String): String? = (fields[key] as? JsonValue.Str)?.value
internal fun JsonValue.Obj.num(key: String): Double? = (fields[key] as? JsonValue.Num)?.value
internal fun JsonValue.Obj.long(key: String): Long? = num(key)?.toLong()
internal fun JsonValue.Obj.int(key: String): Int? = num(key)?.toInt()
internal fun JsonValue.Obj.bool(key: String): Boolean? = (fields[key] as? JsonValue.Bool)?.value
internal fun JsonValue.Obj.arr(key: String): List<JsonValue> =
    (fields[key] as? JsonValue.Arr)?.items ?: emptyList()

/** Recursive-descent reader for the subset of JSON this app writes. */
internal object JsonReader {

    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.readValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) {
            throw JsonParseException("文件结尾有多余内容（位置 " + parser.position + "）")
        }
        return value
    }

    private class Parser(private val text: String) {
        var position = 0
            private set

        fun atEnd(): Boolean = position >= text.length

        fun skipWhitespace() {
            while (!atEnd() && text[position].isWhitespace()) position++
        }

        fun readValue(depth: Int = 0): JsonValue {
            if (depth > 48) throw JsonParseException("JSON 嵌套过深")
            skipWhitespace()
            if (atEnd()) throw JsonParseException("内容意外结束")
            val c = text[position]
            return when {
                c == '{' -> readObject(depth)
                c == '[' -> readArray(depth)
                c == '"' -> JsonValue.Str(readString())
                c == 't' -> { expectLiteral("true"); JsonValue.Bool(true) }
                c == 'f' -> { expectLiteral("false"); JsonValue.Bool(false) }
                c == 'n' -> { expectLiteral("null"); JsonValue.Null }
                c == '-' || (c in '0'..'9') -> readNumber()
                else -> throw JsonParseException("位置 " + position + " 出现意外字符 '" + c + "'")
            }
        }

        private fun readObject(depth: Int): JsonValue.Obj {
            position++ // consume '{'
            val fields = LinkedHashMap<String, JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[position] == '}') { position++; return JsonValue.Obj(fields) }
            while (true) {
                skipWhitespace()
                if (atEnd() || text[position] != '"') {
                    throw JsonParseException("位置 " + position + " 期望一个字段名")
                }
                val key = readString()
                skipWhitespace()
                if (atEnd() || text[position] != ':') {
                    throw JsonParseException("位置 " + position + " 字段 '" + key + "' 后缺少冒号")
                }
                position++
                if (fields.containsKey(key)) throw JsonParseException("重复字段")
                fields[key] = readValue(depth + 1)
                skipWhitespace()
                if (atEnd()) throw JsonParseException("对象没有闭合")
                val next = text[position]
                if (next == ',') { position++; continue }
                if (next == '}') { position++; return JsonValue.Obj(fields) }
                throw JsonParseException("位置 " + position + " 期望 ',' 或 '}'")
            }
        }

        private fun readArray(depth: Int): JsonValue.Arr {
            position++ // consume '['
            val items = ArrayList<JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[position] == ']') { position++; return JsonValue.Arr(items) }
            while (true) {
                items.add(readValue(depth + 1))
                skipWhitespace()
                if (atEnd()) throw JsonParseException("数组没有闭合")
                val next = text[position]
                if (next == ',') { position++; continue }
                if (next == ']') { position++; return JsonValue.Arr(items) }
                throw JsonParseException("位置 " + position + " 期望 ',' 或 ']'")
            }
        }

        private fun readString(): String {
            position++ // consume opening quote
            val out = StringBuilder()
            while (true) {
                if (atEnd()) throw JsonParseException("字符串没有闭合")
                val c = text[position++]
                when {
                    c == '"' -> return out.toString()
                    c < ' ' -> throw JsonParseException("字符串含未转义控制字符")
                    c != '\\' -> out.append(c)
                    else -> {
                        if (atEnd()) throw JsonParseException("转义序列不完整")
                        when (val esc = text[position++]) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (position + 4 > text.length) {
                                    throw JsonParseException("\\u 转义不完整")
                                }
                                val hex = text.substring(position, position + 4)
                                position += 4
                                val code = hex.toIntOrNull(16)
                                    ?: throw JsonParseException("无效的 \\u 转义：" + hex)
                                out.append(code.toChar())
                            }
                            else -> throw JsonParseException("不支持的转义 '\\" + esc + "'")
                        }
                    }
                }
            }
        }

        private fun readNumber(): JsonValue.Num {
            val start = position
            if (!atEnd() && text[position] == '-') position++
            if (!atEnd() && text[position] == '0') position++ else digits()
            if (!atEnd() && text[position] == '.') {
                position++
                digits()
            }
            if (!atEnd() && (text[position] == 'e' || text[position] == 'E')) {
                position++
                if (!atEnd() && (text[position] == '+' || text[position] == '-')) position++
                digits()
            }
            val raw = text.substring(start, position)
            val value = raw.toDoubleOrNull()?.takeIf { it.isFinite() }
                ?: throw JsonParseException("无效的数字")
            return JsonValue.Num(value)
        }

        private fun digits() {
            if (atEnd() || text[position] !in '0'..'9') throw JsonParseException("缺少数字")
            while (!atEnd() && text[position] in '0'..'9') position++
        }

        private fun expectLiteral(literal: String) {
            if (position + literal.length > text.length ||
                text.substring(position, position + literal.length) != literal
            ) {
                throw JsonParseException("位置 " + position + " 期望 " + literal)
            }
            position += literal.length
        }
    }
}
