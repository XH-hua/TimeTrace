package com.timetrace.core.data.sync

import com.timetrace.core.data.backup.JsonParseException
import com.timetrace.core.data.backup.JsonReader
import com.timetrace.core.data.backup.JsonValue
import com.timetrace.core.data.backup.int
import com.timetrace.core.data.backup.jsonString
import com.timetrace.core.data.backup.long
import com.timetrace.core.data.backup.objOrNull
import com.timetrace.core.data.backup.str

/**
 * The files this app writes into 坚果云.
 *
 * Layout is **one file per entity kind**, not one file per row. 坚果云 allows 600 requests
 * per 30 minutes, and a row-per-file design needs at least one request per row in each
 * direction — a library of 750 memos would blow the budget on the very first sync, which
 * is exactly what the 750-files-per-run note in the design doc was warning about. Five
 * files means a full sync costs well under ten requests no matter how much the user has
 * written, and only the kinds that actually changed get uploaded.
 *
 * The manifest carries just enough to skip work: per kind, how many rows the cloud holds
 * and when it last changed.
 */
object CloudFiles {

    const val FORMAT = "timetrace-sync"
    const val MANIFEST_FORMAT = "timetrace-manifest"
    const val VERSION = 1

    /** Preserve unrelated fields from other versions during single-note withdrawal. */
    fun encodeRow(row: JsonValue.Obj): String {
        fun render(value: JsonValue): String = when (value) {
            is JsonValue.Obj -> value.fields.entries.joinToString(",", "{", "}") {
                jsonString(it.key) + ":" + render(it.value)
            }
            is JsonValue.Arr -> value.items.joinToString(",", "[", "]") { render(it) }
            is JsonValue.Str -> jsonString(value.value)
            is JsonValue.Num -> if (value.value == value.value.toLong().toDouble())
                value.value.toLong().toString() else value.value.toString()
            is JsonValue.Bool -> value.value.toString()
            JsonValue.Null -> "null"
        }
        return render(row)
    }

    /** Envelope around one kind's rows. */
    fun encode(kind: String, rows: List<String>, generatedAt: Long): String =
        "{\"format\": " + jsonString(FORMAT) +
            ", \"version\": " + VERSION +
            ", \"kind\": " + jsonString(kind) +
            ", \"generatedAt\": " + generatedAt +
            ", \"rows\": [" + rows.joinToString(", ") + "]}"

    /** Returns the raw row objects; callers hand each one to EntityJson. */
    fun decode(json: String, kind: String): List<JsonValue.Obj> {
        val root = JsonReader.parse(json).objOrNull()
            ?: throw JsonParseException("云端文件不是一个 JSON 对象")
        val format = root.str("format")
        if (format != FORMAT) {
            throw JsonParseException("云端文件格式不是时迹的（format=" + format + "）")
        }
        if (root.int("version") != VERSION || root.str("kind") != kind) {
            throw JsonParseException("云端文件版本或类型不匹配")
        }
        val rows = root.fields["rows"] as? JsonValue.Arr
            ?: throw JsonParseException("云端文件缺少有效的 rows 数组")
        val ids = HashSet<String>()
        return rows.items.map { element ->
            val row = element.objOrNull() ?: throw JsonParseException("云端文件里有非对象元素")
            if (kind == "notes" && "isPrivate" in row.fields && row.fields["isPrivate"] !is JsonValue.Bool) {
                throw JsonParseException("云端备忘隐私标志无效")
            }
            val id = row.str("id")
            if (id.isNullOrBlank() || !ids.add(id)) {
                throw JsonParseException("云端文件记录 ID 缺失或重复")
            }
            row
        }
    }

    /** Per-kind summary: how many rows, and the newest updatedAt among them. */
    data class KindSummary(val count: Int, val updatedAt: Long)

    data class Manifest(val kinds: Map<String, KindSummary>)

    fun encodeManifest(kinds: Map<String, KindSummary>, generatedAt: Long): String {
        val body = kinds.entries.joinToString(", ") { (kind, summary) ->
            jsonString(kind) + ": {\"count\": " + summary.count +
                ", \"updatedAt\": " + summary.updatedAt + "}"
        }
        return "{\"format\": " + jsonString(MANIFEST_FORMAT) +
            ", \"version\": " + VERSION +
            ", \"generatedAt\": " + generatedAt +
            ", \"kinds\": {" + body + "}}"
    }

    fun decodeManifest(json: String): Manifest {
        val root = JsonReader.parse(json).objOrNull()
            ?: throw JsonParseException("manifest 不是一个 JSON 对象")
        if (root.str("format") != MANIFEST_FORMAT || root.int("version") != VERSION) {
            throw JsonParseException("manifest 格式不匹配")
        }
        // "kinds" is a JSON object, so it is read straight off the field map.
        val kindsField = root.fields["kinds"]?.objOrNull()
            ?: throw JsonParseException("manifest 缺少 kinds")
        val parsed = kindsField.fields.mapValues { (_, value) ->
            val entry = value.objOrNull() ?: throw JsonParseException("清单条目不是对象")
            val count = entry.int("count")?.takeIf { it >= 0 }
                ?: throw JsonParseException("清单条数无效")
            val updatedAt = entry.long("updatedAt")?.takeIf { it >= 0 }
                ?: throw JsonParseException("清单更新时间无效")
            KindSummary(count, updatedAt)
        }
        return Manifest(parsed)
    }
}
