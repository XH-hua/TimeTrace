package com.timetrace.feature.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Anything the server refused or the network could not deliver, with a readable message. */
class WebDavException(message: String, val status: Int? = null) : IOException(message)

/**
 * WebDAV client for 坚果云.
 *
 * OkHttp rather than java.net.HttpURLConnection because WebDAV is built on PROPFIND and
 * MKCOL, and HttpURLConnection refuses every method outside
 * {GET, POST, HEAD, OPTIONS, PUT, DELETE, TRACE} with a ProtocolException.
 *
 * There is deliberately no directory listing here. The sync design keeps the remote
 * state in manifest.json, so GET/PUT/DELETE/MKCOL are the whole surface it needs — and
 * dropping PROPFIND means no XML parsing and one fewer request per run against
 * 坚果云's 600-requests-per-30-minutes budget.
 */
class WebDavClient(
    baseUrl: String,
    private val username: String,
    private val password: String,
    private val client: OkHttpClient = defaultClient()
) {

    private val base = baseUrl.trim().trimEnd('/')

    private val requests = AtomicInteger()

    /** Requests issued since the last [resetRequestCount]; the sync layer budgets on it. */
    val requestCount: Int get() = requests.get()

    fun resetRequestCount() {
        requests.set(0)
    }

    /** Verifies the credentials and that the endpoint really speaks WebDAV. */
    suspend fun checkConnection(): String = withContext(Dispatchers.IO) {
        execute(
            Request.Builder()
                .url(urlOf(""))
                .method("PROPFIND", null)
                .header("Depth", "0")
                .build()
        ).use { response ->
            when (response.code) {
                207 -> "连接成功"
                401 -> throw WebDavException("账号或应用密码不正确", 401)
                403 -> throw WebDavException("这个账号没有访问权限", 403)
                else -> throw failure(response, "连接失败")
            }
        }
    }

    /** Reads [path], or returns null when the server says it does not exist. */
    suspend fun read(path: String): String? = readDocument(path)?.text

    internal data class Document(val text: String, val etag: String?)

    internal suspend fun readDocument(path: String): Document? = withContext(Dispatchers.IO) {
        execute(Request.Builder().url(urlOf(path)).get().build()).use { response ->
            when (response.code) {
                200 -> Document(requireNotNull(response.body).string(), response.header("ETag"))
                404 -> null
                else -> throw failure(response, "下载失败")
            }
        }
    }

    /** Uploads [text]; returns the new ETag when the server supplies one. */
    suspend fun write(path: String, text: String, ifMatch: String? = null): String? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(urlOf(path)).put(text.toRequestBody(JSON))
        if (ifMatch != null) request.header("If-Match", ifMatch)
        execute(request.build()).use { response ->
            if (response.code !in 200..299) throw failure(response, "上传失败")
            response.header("ETag")
        }
    }

    /** Create only, then read back the exact bytes before recording success. */
    suspend fun uploadVerified(path: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val body = bytes.toRequestBody("application/zip".toMediaType())
        execute(Request.Builder().url(urlOf(path)).header("If-None-Match", "*").put(body).build()).use {
            if (!it.isSuccessful) throw failure(it, "备份失败")
        }
        check(download(path).contentEquals(bytes)) { "云端写后校验失败" }
    }

    suspend fun download(path: String) = withContext(Dispatchers.IO) {
        execute(Request.Builder().url(urlOf(path)).get().build()).use {
            if (it.code != 200) throw failure(it, "下载失败")
            com.timetrace.core.data.backup.BackupArchive.read(requireNotNull(it.body).byteStream())
        }
    }

    suspend fun listSnapshots(folder: String) = withContext(Dispatchers.IO) {
        val body = """<propfind xmlns="DAV:"><prop><getcontentlength/></prop></propfind>"""
            .toRequestBody("application/xml".toMediaType())
        execute(Request.Builder().url(urlOf(folder) + "/").method("PROPFIND", body).header("Depth", "1").build()).use {
            when (it.code) {
                404 -> emptyList()
                207 -> snapshots(requireNotNull(it.body).string())
                else -> throw failure(it, "读取快照失败")
            }
        }
    }

    /** Deletes [path]; a path that is already gone counts as success. */
    suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        execute(Request.Builder().url(urlOf(path)).delete().build()).use { response ->
            if (response.code !in 200..299 && response.code != 404) {
                throw failure(response, "删除失败")
            }
        }
    }

    /**
     * Creates a collection. "Already exists" is not an error — servers answer 405, and
     * some answer 301 when the collection is there but written without a trailing slash.
     */
    suspend fun ensureCollection(path: String) = withContext(Dispatchers.IO) {
        execute(Request.Builder().url(urlOf(path)).method("MKCOL", null).build()).use { response ->
            if (response.code != 201 && response.code != 405 && response.code != 301) {
                throw failure(response, "创建目录失败")
            }
        }
    }

    /**
     * Every request goes out authenticated.
     *
     * This was missing at first and it cost a whole verification round: without the
     * header 坚果云 answers 401, the app reported "账号或应用密码不正确", and that looked
     * like correct behaviour for a bad password — so the bug hid behind its own error
     * message. All five WebDAV methods funnel through here, so there is one place to get
     * it right.
     */
    private fun execute(request: Request): Response {
        requests.incrementAndGet()
        val authorized = request.newBuilder()
            .header("Authorization", Credentials.basic(username, password))
            .build()
        return try {
            client.newCall(authorized).execute()
        } catch (e: IOException) {
            throw WebDavException("网络错误：" + (e.message ?: e.javaClass.simpleName))
        }
    }

    private fun failure(response: Response, what: String): WebDavException {
        val hint = when (response.code) {
            401 -> "（账号或应用密码不正确）"
            403 -> "（没有权限）"
            429 -> "（请求过于频繁，坚果云限制 30 分钟 600 次，请稍后再试）"
            507 -> "（云端空间不足）"
            else -> ""
        }
        return WebDavException(
            what + "：" + response.code + " " + response.message + hint,
            response.code
        )
    }

    /**
     * Builds a URL with every path segment percent-encoded. The default folder name is
     * 时迹, so segments routinely carry non-ASCII — encoding the whole path at once would
     * also escape the separators.
     */
    private fun urlOf(path: String): String {
        val clean = path.trim('/')
        if (clean.isEmpty()) return base + "/"
        val encoded = clean.split('/')
            .filter { it.isNotEmpty() }
            .joinToString("/") { segment ->
                URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
        return base + "/" + encoded
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        /** Timeouts are short on purpose: a manual sync should fail fast, not hang. */
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .retryOnConnectionFailure(true)
            .build()

        fun basic(username: String, password: String): String = Credentials.basic(username, password)
    }
}
