package com.timetrace.feature.sync

import com.timetrace.core.data.sync.CloudFiles
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test

class SnapshotsTest {
    private val today = LocalDate.of(2026, 12, 29)
    private fun sample(age: Long, hour: Int = 8): Snapshot {
        val time = today.minusDays(age).atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        return Snapshot(snapshotName(time, 4), time, 4, 200)
    }

    @Test fun cleanupKeepsDailyThenWeeklyAndNeverTheOnlyCopy() {
        val records = (0L..30).flatMap { listOf(sample(it), sample(it, 18)) }
        val drop = cleanupCandidates(records.reversed(), today, ZoneOffset.UTC)
        val keep = records - drop.toSet()
        assertEquals((0L..6).toList() + listOf(7L, 14L, 21L),
            keep.map { today.toEpochDay() - it.time / 86_400_000 })
        assertTrue(keep.all { it.time % 86_400_000 == 18 * 3_600_000L })
        assertTrue(cleanupCandidates(listOf(sample(99)), today, ZoneOffset.UTC).isEmpty())
        val future = sample(-1)
        assertFalse(cleanupCandidates(records + future, today, ZoneOffset.UTC).contains(future))
    }

    @Test fun backupNamesAreUniqueAndArchiveUsesSingleCreateOnlyPut() = runTest {
        val copy = sample(0)
        assertNotEquals(copy.name, sample(0).name)
        val bytes = com.timetrace.core.data.backup.BackupArchive.pack("""{"synthetic":true}""")
        val path = "时迹/backups/" + copy.name
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setResponseCode(201))
            server.enqueue(MockResponse().setBody(Buffer().write(bytes)))
            val dav = WebDavClient(server.url("/dav").toString(), "synthetic", "synthetic")
            dav.uploadVerified(path, bytes)
            val write = server.takeRequest()
            assertEquals("PUT", write.method)
            assertEquals("*", write.getHeader("If-None-Match"))
            assertEquals("application/zip", write.getHeader("Content-Type"))
            assertArrayEquals(bytes, write.body.readByteArray())
            assertEquals("GET", server.takeRequest().method)
            assertEquals(2, server.requestCount)
        }
    }

    @Test fun listingOnlyIncludesRecognizedFilesAndNeverDeletes() = runTest {
        val item = sample(1)
        val xml = """<D:multistatus xmlns:D="DAV:">
          <D:response><D:href>/dav/backups/</D:href></D:response>
          <D:response><D:href>/dav/backups/other.zip</D:href></D:response>
          <D:response><D:href>/dav/backups/${item.name}</D:href><D:propstat><D:prop>
             <D:getcontentlength>200</D:getcontentlength>
          </D:prop></D:propstat></D:response>
        </D:multistatus>"""
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setResponseCode(207).setBody(xml))
            val dav = WebDavClient(server.url("/dav").toString(), "test", "test")
            assertEquals(listOf(item), dav.listSnapshots("backups"))
            val request = server.takeRequest()
            assertEquals("PROPFIND", request.method)
            assertEquals("1", request.getHeader("Depth"))
            assertEquals(1, server.requestCount)
        }
        assertTrue(runCatching { snapshots("<!DOCTYPE doc>$xml") }.isFailure)
    }

    @Test fun mismatchedReadbackAndCollisionAreFailures() = runTest {
        MockWebServer().use { server ->
            server.start()
            val dav = WebDavClient(server.url("/dav").toString(), "synthetic", "synthetic")
            server.enqueue(MockResponse().setResponseCode(201))
            server.enqueue(MockResponse().setBody("truncated"))
            assertTrue(runCatching { dav.uploadVerified("a.zip", byteArrayOf(1)) }.isFailure)
            server.enqueue(MockResponse().setResponseCode(412))
            assertTrue(runCatching { dav.uploadVerified("a.zip", byteArrayOf(2)) }.isFailure)
            assertEquals(3, server.requestCount)
        }
    }

    @Test fun withdrawalOnlyTouchesPublicNotesAndManifest() = runTest {
        MockWebServer().use { server ->
            server.start()
            val dav = WebDavClient(server.url("/dav").toString(), "test", "test")
            val original = CloudFiles.encode("notes", listOf(
                """{"id":"a","content":"remove-this","isPrivate":false}""",
                """{"id":"b","content":"keep-this","futureField":[123,null]}""",
                """{"id":"c","content":"hidden","isPrivate":true}"""
            ), 1)
            val others = mapOf("todos" to CloudFiles.KindSummary(12, 3))
            server.enqueue(MockResponse().setBody(original).addHeader("ETag", "\"r1\""))
            server.enqueue(MockResponse().setBody(CloudFiles.encodeManifest(others, 2)).addHeader("ETag", "\"m1\""))
            server.enqueue(MockResponse().setResponseCode(204))
            server.enqueue(MockResponse().setResponseCode(204))
            dav.withdrawNote("test", "a")
            assertEquals(4, server.requestCount)
            assertEquals("GET", server.takeRequest().method)
            assertEquals("GET", server.takeRequest().method)
            val notes = server.takeRequest()
            assertEquals("/dav/test/notes.json", notes.path)
            assertEquals("\"r1\"", notes.getHeader("If-Match"))
            val modified = notes.body.readUtf8()
            assertEquals(1, CloudFiles.decode(modified, "notes").size)
            assertTrue(modified.contains("keep-this") && modified.contains("futureField"))
            assertFalse(modified.contains("hidden") || modified.contains("remove-this"))
            val manifest = server.takeRequest()
            assertEquals("\"m1\"", manifest.getHeader("If-Match"))
            val kinds = CloudFiles.decodeManifest(manifest.body.readUtf8()).kinds
            assertEquals(others["todos"], kinds["todos"])
            assertEquals(1, kinds["notes"]?.count)
            server.enqueue(MockResponse().setBody(modified))
            dav.withdrawNote("test", "a")
            assertEquals(5, server.requestCount)
            server.enqueue(MockResponse().setBody(original))
            server.enqueue(MockResponse().setResponseCode(404))
            server.enqueue(MockResponse().setResponseCode(412))
            assertTrue(runCatching { dav.withdrawNote("test", "a") }.isFailure)
            assertEquals(8, server.requestCount)
        }
    }

    @Test fun credentialsMustStayOnTheChosenHttpsTarget() {
        validateConnection("https://synthetic.invalid/dav", "test", "目录/子目录")
        for (url in listOf("http://synthetic.invalid", "https://a@b.invalid", "https://example.invalid/?test")) {
            assertTrue(runCatching { validateConnection(url, "test", "folders") }.isFailure)
        }
        assertTrue(runCatching { validateConnection("https://test.invalid", "test", "a/..") }.isFailure)
    }

}
