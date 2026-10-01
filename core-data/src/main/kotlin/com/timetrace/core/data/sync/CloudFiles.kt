package com.timetrace.core.data.sync

import com.timetrace.core.data.backup.JsonParseException
import com.timetrace.core.data.backup.JsonReader
import com.timetrace.core.data.backup.JsonValue
import com.timetrace.core.data.backup.arr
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

    /** Envelope around one kind's rows. */
    fun encode(kind: String, rows: List<String>, generatedAt: Long): String =
        "{\"format\": " + jsonString(FORMAT) +
            ", \"version\": " + VERSION +
            ", \"kind\": " + jsonString(kind) +
            ", \"generatedAt\": " + generatedAt +
            ", \"rows\": [" + rows.joinToString(", ") + "]}"

    /** Returns the raw row objects; callers hand each one to EntityJson. */
    fun decode(json: String): List<JsonValue.Obj> {
        val root = JsonReader.parse(json).objOrNull()
            ?: throw JsonParseException("云端文件不是一个 JSON 对象")
        val format = root.str("format")
        if (format != FORMAT) {
            throw JsonParseException("云端文件格式不是时迹的（format=" + format + "）")
        }
        return root.arr("rows").map { element ->
            element.objOrNull() ?: throw JsonParseException("云端文件里有非对象元素")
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
        if (root.str("format") != MANIFEST_FORMAT) {
            throw JsonParseException("manifest 格式不匹配")
        }
        // "kinds" is a JSON object, so it is read straight off the field map.
        val kindsField = root.fields["kinds"]?.objOrNull()
            ?: throw JsonParseException("manifest 缺少 kinds")
        val parsed = kindsField.fields.mapValues { (_, value) ->
            val entry = value.objOrNull() ?: return@mapValues KindSummary(0, 0L)
            KindSummary(count = entry.int("count") ?: 0, updatedAt = entry.long("updatedAt") ?: 0L)
        }
        return Manifest(parsed)
    }
}
