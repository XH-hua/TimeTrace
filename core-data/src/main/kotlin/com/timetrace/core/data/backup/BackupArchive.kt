package com.timetrace.core.data.backup

import com.timetrace.core.data.model.*
import com.timetrace.core.data.security.*
import java.io.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.zip.*

object BackupArchive {
    private const val FILE = "backup.json"
    private const val LIMIT = 32 * 1024 * 1024

    fun read(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val count = input.read(buf)
            if (count < 0) break
            require(out.size() + count <= LIMIT) { "备份超过 32 MiB" }
            out.write(buf, 0, count)
        }
        return out.toByteArray()
    }

    fun pack(json: String): ByteArray {
        val bytes = json.toByteArray()
        require(bytes.size <= LIMIT) { "备份超过 32 MiB" }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use {
            it.putNextEntry(ZipEntry(FILE))
            it.write(bytes)
            it.closeEntry()
        }
        return out.toByteArray().also { require(it.size <= LIMIT) }
    }

    fun decode(bytes: ByteArray): String {
        require(bytes.size <= LIMIT)
        val data = if (bytes.firstOrNull() == 'P'.code.toByte()) {
            // ZipInputStream 只查本地记录，不校验中央目录。两处都必须指向唯一的 backup.json。
            val directory = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            fun u16(offset: Int) = directory.getShort(offset).toInt() and 0xffff
            val end = (bytes.size - 22 downTo maxOf(0, bytes.size - 22 - 65535)).firstOrNull {
                directory.getInt(it) == 0x06054b50 && it + 22 + u16(it + 20) == bytes.size
            } ?: error("压缩包不完整")
            val offset = directory.getInt(end + 16)
            require(directory.getInt(end + 4) == 0 && u16(end + 8) == 1 && u16(end + 10) == 1 &&
                offset in 30..(end - 46 - FILE.length) && directory.getInt(end + 12) == end - offset &&
                directory.getInt(offset) == 0x02014b50 && directory.getInt(offset + 42) == 0 &&
                u16(offset + 28) == FILE.length && 46 + FILE.length + u16(offset + 30) + u16(offset + 32) == end - offset &&
                bytes.decodeToString(offset + 46, offset + 46 + FILE.length) == FILE) { "压缩包目录异常" }
            ZipInputStream(bytes.inputStream()).use {
                val entry = it.nextEntry
                require(entry != null && entry.name == FILE) { "缺少 backup.json" }
                val body = read(it)
                require(it.nextEntry == null && entry.crc.toInt() == directory.getInt(offset + 16) &&
                    entry.compressedSize.toInt() == directory.getInt(offset + 20) &&
                    body.size == directory.getInt(offset + 24)) { "压缩包内容异常" }
                body
            }
        } else bytes
        return data.decodeToString(throwOnInvalidSequence = true).removePrefix("\uFEFF")
    }
}

internal fun validateCiphertext(title: String, content: String) {
    require(sealedSize(title) >= 0 && sealedSize(content) >= 0) { "私密密文不完整" }
}

private fun sealedSize(value: String): Int {
    require(value.startsWith(VaultCrypto.PREFIX)) { "私密字段格式错误" }
    return Base64.getDecoder().decode(value.substringAfter(':')).size - 28
}

internal fun VaultMeta.validate() {
    require(iterations in 1..2_000_000 && recoveryIterations in 1..2_000_000)
    for (salt in listOf(saltB64, recoverySaltB64)) require(Base64.getDecoder().decode(salt).size == 16)
    require(sealedSize(wrappedKey) == 32 && sealedSize(wrappedKeyRecovery) == 32)
}

private val schema = mapOf(
    "tags" to "name color",
    "notes" to "title content isPinned isArchived deletedAt reminderAt color folderId isPrivate tagIds",
    "todos" to "title note date isDone doneAt reminderAt reminderEnabled priority sortOrder repeatRule tagIds",
    "folders" to "name sortOrder",
    "focusSessions" to "todoId startAt endAt date plannedMinutes actualMinutes completed kind"
)

private fun JsonValue?.isOrdinal(size: Int): Boolean =
    this is JsonValue.Num && value % 1.0 == 0.0 && value >= 0 && value < size

internal fun validateRows(root: JsonValue.Obj, version: Int, meta: VaultMeta?): ImportSummary {
    val counts = root.fields["counts"] as? JsonValue.Obj ?: error("缺少备份统计")
    require(!root.str("appVersion").isNullOrBlank()) { "缺少应用版本" }
    val time = root.num("exportedAt") ?: error("缺少导出时间")
    require(time in 0.0..9e15 && time % 1.0 == 0.0) { "导出时间无效" }
    val tagNames = hashSetOf<String>()
    val tagIds = hashSetOf<String>()
    var privateCount = 0
    for ((kind, fields) in schema) {
        if (version == 1 && kind == "folders" && kind !in root.fields && kind !in counts.fields) continue
        require(root.fields[kind] is JsonValue.Arr) { "缺少或损坏的 $kind" }
        val rows = root.arr(kind)
        require(counts.num(kind) == rows.size.toDouble()) { "$kind 数量不符" }
        val ids = hashSetOf<String>()
        val keys = ("id createdAt updatedAt isDeleted deletedAt " + fields).split(" ").distinct()
        for (entry in rows) {
            val row = entry as? JsonValue.Obj ?: error("备份记录格式错误")
            require(ids.add(row.str("id")?.takeIf { it.isNotBlank() } ?: error("无效 ID"))) { "$kind ID 重复" }
            if (kind == "tags") {
                tagIds.add(row.str("id")!!)
                require(tagNames.add(row.str("name") ?: error("标签缺少名称"))) { "标签名称重复" }
            }
            for (k in keys) {
                val v = row.fields[k]
                if (version == 1 && v == null && k in listOf("folderId","isPrivate","repeatRule","kind")) continue
                require(when (k) {
                    "id","name","title","content","note" -> v is JsonValue.Str
                    "folderId","todoId" -> v is JsonValue.Str || v == JsonValue.Null
                    "tagIds" -> v is JsonValue.Arr && v.items.all { it is JsonValue.Str && it.value in tagIds } &&
                        v.items.distinct().size == v.items.size
                    "priority" -> v.isOrdinal(Priority.entries.size)
                    "kind" -> v.isOrdinal(FocusKind.entries.size)
                    "repeatRule" -> v.isOrdinal(RepeatRule.entries.size)
                    "color" -> if (kind == "notes") {
                        v is JsonValue.Num && v.value % 1.0 == 0.0 &&
                            v.value >= Int.MIN_VALUE.toDouble() && v.value <= Int.MAX_VALUE.toDouble() &&
                            NoteColor.isValidRaw(v.value.toInt())
                    } else v is JsonValue.Num && v.value == v.value.toInt().toDouble()
                    "isDeleted","isPrivate","isArchived","isPinned","isDone","completed","reminderEnabled" -> v is JsonValue.Bool
                    else -> (v == JsonValue.Null && k in listOf("deletedAt","reminderAt","endAt","doneAt")) ||
                        (v is JsonValue.Num && v.value % 1.0 == 0.0 &&
                            kotlin.math.abs(v.value) <= if (k.endsWith("At") || k == "date") 9e15 else 2147483647.0)
                }) { "$kind 字段异常：$k" }
            }
            if (kind == "notes" && row.bool("isPrivate") == true) {
                require(version == 2 && meta != null) { "私密备忘缺少密钥信息" }
                validateCiphertext(row.str("title")!!, row.str("content")!!)
                privateCount++
            }
        }
    }
    if (version == 2 || "privateNotes" in counts.fields) {
        require(counts.num("privateNotes") == privateCount.toDouble()) { "私密备忘数量不符" }
    }
    return ImportSummary(root.arr("notes").size, root.arr("todos").size, root.arr("focusSessions").size,
        root.arr("tags").size, root.arr("folders").size, privateCount, exportedAt = time.toLong(),
        hasVault = meta != null)
}

internal fun verifyPrivate(root: JsonValue.Obj, meta: VaultMeta, secret: String) {
    fun unwrap(text: String, salt: String, rounds: Int, wrapped: String, aad: String): ByteArray? {
        val chars = text.toCharArray()
        val kek = try { VaultCrypto.deriveKek(chars, Base64.getDecoder().decode(salt), rounds) }
            finally { chars.fill('\u0000') }
        return try { VaultCrypto.open(kek, wrapped, aad.toByteArray()) } finally { VaultCrypto.wipe(kek) }
    }
    val key = unwrap(secret, meta.saltB64, meta.iterations, meta.wrappedKey, VaultRepository.AAD_VAULT)
        ?: unwrap(VaultCrypto.normalizeRecoveryCode(secret), meta.recoverySaltB64, meta.recoveryIterations,
            meta.wrappedKeyRecovery, VaultRepository.AAD_RECOVERY) ?: error("备份口令或恢复码错误")
    try {
        for (item in root.arr("notes")) {
            val row = item as JsonValue.Obj
            if (row.bool("isPrivate") != true) continue
            for (field in listOf("title", "content")) {
                val plain = VaultCrypto.open(key, row.str(field)!!, row.str("id")!!.toByteArray())
                    ?: error("私密备忘校验失败")
                VaultCrypto.wipe(plain)
            }
        }
    } finally { VaultCrypto.wipe(key) }
}
