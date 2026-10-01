package com.timetrace.feature.sync

import kotlinx.coroutines.test.runTest
import okhttp3.Credentials
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The client is exercised against a real HTTP server rather than a fake, because the bug
 * that got past the first review was exactly the kind a fake would have papered over: the
 * Authorization header was never attached, every request came back 401, and 401 looked
 * like a sensible answer for a bad password.
 */
class WebDavClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client() = WebDavClient(server.url("/dav/").toString(), "user", "pass")

    @Test
    fun sendsBasicAuthOnEveryRequest() = runTest {
        server.enqueue(MockResponse().setResponseCode(207))

        client().checkConnection()

        val recorded = server.takeRequest()
        assertEquals(Credentials.basic("user", "pass"), recorded.getHeader("Authorization"))
        assertEquals("PROPFIND", recorded.method)
    }

    @Test
    fun badCredentialsAreReportedAsSuch() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))

        val error = try {
            client().checkConnection(); null
        } catch (e: WebDavException) {
            e
        }
        assertEquals(401, error?.status)
        assertTrue(error!!.message!!.contains("账号或应用密码不正确"))
    }

    @Test
    fun readReturnsNullWhenTheDocumentIsMissing() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        assertNull(client().read("时迹/notes.json"))
    }

    @Test
    fun writeReturnsTheEtag() = runTest {
        server.enqueue(MockResponse().setResponseCode(201).setHeader("ETag", "\"abc\""))
        assertEquals("\"abc\"", client().write("时迹/notes.json", "{}"))
    }

    @Test
    fun nonAsciiPathSegmentsArePercentEncoded() = runTest {
        server.enqueue(MockResponse().setResponseCode(201))

        client().write("时迹/notes.json", "{}")

        val path = server.takeRequest().path!!
        // 时迹 must travel as its UTF-8 escape, and the separators must stay separators.
        assertTrue("was: " + path, path.contains("%E6%97%B6%E8%BF%B9"))
        assertTrue("was: " + path, path.endsWith("/notes.json"))
    }

    @Test
    fun ensureCollectionTreatsAlreadyExistingAsSuccess() = runTest {
        server.enqueue(MockResponse().setResponseCode(405))
        client().ensureCollection("时迹")
        assertEquals("MKCOL", server.takeRequest().method)
    }

    @Test
    fun rateLimitingProducesAReadableMessage() = runTest {
        server.enqueue(MockResponse().setResponseCode(429))

        val error = try {
            client().read("时迹/notes.json"); null
        } catch (e: WebDavException) {
            e
        }
        assertTrue(error!!.message!!.contains("请求过于频繁"))
    }
}
