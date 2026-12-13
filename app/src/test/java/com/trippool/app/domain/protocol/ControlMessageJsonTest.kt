package com.trippool.app.domain.protocol

import com.trippool.app.domain.model.ManifestEntry
import com.trippool.app.domain.model.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlMessageJsonTest {
    private val hash = "ab".repeat(32)
    private val entry = ManifestEntry(hash, "IMG_2031.jpg", 4182034, "image/jpeg", MediaKind.PHOTO, 1767000000000)

    private fun assertRoundTrip(message: ControlMessage, type: String) {
        val text = ControlMessageJson.encode(message)
        assertTrue(text, text.contains("\"t\":\"$type\""))
        assertTrue(text, text.contains("\"v\":1"))
        assertEquals(message, ControlMessageJson.decode(text))
    }

    @Test
    fun `hello and auth survive a round trip`() {
        assertRoundTrip(ControlMessage.Hello("device-1", "Asha", "bm9uY2U"), "HELLO")
        assertRoundTrip(ControlMessage.Auth("cHJvb2Y"), "AUTH")
    }

    @Test
    fun `manifest page survives a round trip`() {
        assertRoundTrip(ControlMessage.ManifestPage(0, true, listOf(entry)), "MANIFEST_PAGE")
        assertRoundTrip(ControlMessage.ManifestPage(0, true, emptyList()), "MANIFEST_PAGE")
    }

    @Test
    fun `fetch messages survive a round trip`() {
        assertRoundTrip(ControlMessage.Fetch(hash, 0), "FETCH")
        ControlMessage.FetchReject.Reason.entries.forEach {
            assertRoundTrip(ControlMessage.FetchReject(hash, it), "FETCH_REJECT")
        }
    }

    @Test
    fun `file transfer messages survive a round trip`() {
        val big = 5_000_000_000L
        assertRoundTrip(ControlMessage.FileBegin(hash, big, 0, 1_048_576), "FILE_BEGIN")
        assertRoundTrip(ControlMessage.Chunk(hash, 4096, big - 100, 100, Long.MAX_VALUE), "CHUNK")
        assertRoundTrip(ControlMessage.ChunkAck(hash, big), "CHUNK_ACK")
        assertRoundTrip(ControlMessage.FileEnd(hash), "FILE_END")
    }

    @Test
    fun `results, done and error survive a round trip`() {
        assertRoundTrip(ControlMessage.FileResult(hash, true), "FILE_RESULT")
        ControlMessage.FileResult.Reason.entries.forEach {
            assertRoundTrip(ControlMessage.FileResult(hash, false, it), "FILE_RESULT")
        }
        assertRoundTrip(ControlMessage.SyncDone(), "SYNC_DONE")
        assertRoundTrip(ControlMessage.Error("UNSUPPORTED_VERSION"), "ERROR")
    }

    @Test
    fun `successful file result has no reason field`() {
        val text = ControlMessageJson.encode(ControlMessage.FileResult(hash, true))
        assertTrue(text, !text.contains("reason"))
    }

    @Test
    fun `reads the manifest example from the API contract`() {
        val text = """{"v":1,"t":"MANIFEST_PAGE","page":0,"last":true,"entries":[
            {"hash":"$hash","name":"IMG_2031.jpg","size":4182034,"mime":"image/jpeg","kind":"PHOTO","takenAt":1767000000000}]}"""
        assertEquals(ControlMessage.ManifestPage(0, true, listOf(entry)), ControlMessageJson.decode(text))
    }

    @Test
    fun `ignores unknown fields`() {
        val text = """{"v":1,"t":"FETCH","hash":"$hash","offset":7,"extra":true}"""
        assertEquals(ControlMessage.Fetch(hash, 7), ControlMessageJson.decode(text))
    }

    @Test
    fun `keeps a different version so the caller can reject it`() {
        val message = ControlMessageJson.decode("""{"v":2,"t":"SYNC_DONE"}""")
        assertEquals(2, message?.v)
    }

    @Test
    fun `returns null for bad input`() {
        assertNull(ControlMessageJson.decode("not json"))
        assertNull(ControlMessageJson.decode("""{"v":1,"t":"DANCE"}"""))
        assertNull(ControlMessageJson.decode("""{"t":"SYNC_DONE"}"""))
        assertNull(ControlMessageJson.decode("""{"v":1,"t":"FETCH","offset":0}"""))
    }

    @Test
    fun `toString hides nonce and proof`() {
        assertEquals("Hello(v=1)", ControlMessage.Hello("device-1", "Asha", "secretnonce").toString())
        assertEquals("Auth(v=1)", ControlMessage.Auth("secretproof").toString())
    }
}
