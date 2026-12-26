package com.trippool.app.domain.protocol

import com.trippool.app.domain.model.ManifestEntry
import com.trippool.app.domain.model.MediaKind
import com.trippool.app.domain.protocol.PeerDataValidator.Reason
import com.trippool.app.domain.protocol.PeerDataValidator.Validation
import com.trippool.app.domain.sync.ChunkPlanner
import org.junit.Assert.assertEquals
import org.junit.Test

class PeerDataValidationTest {
    private val hash = "a".repeat(64)
    private val entry = ManifestEntry(hash, "IMG_1.jpg", 1000, "image/jpeg", MediaKind.PHOTO, 0)

    private fun <T> ok(value: T) = Validation.Ok(value)

    private fun rejected(reason: Reason) = Validation.Rejected(reason)

    private fun cleaned(name: String): String? =
        when (val result = PeerDataValidator.checkEntry(entry.copy(name = name))) {
            is Validation.Ok -> result.value.name
            is Validation.Rejected -> null
        }

    private fun page(entries: List<ManifestEntry>) = ControlMessage.ManifestPage(0, true, entries)

    private fun bytes(page: ControlMessage.ManifestPage) =
        ControlMessageJson.encode(page).encodeToByteArray().size

    @Test
    fun `accepts only 64 lowercase hex characters as a hash`() {
        assertEquals(ok(hash), PeerDataValidator.checkHash(hash))
        val bad = listOf("", "a".repeat(63), "a".repeat(65), "A".repeat(64), "g".repeat(64), "$hash\n")
        bad.forEach { assertEquals(rejected(Reason.BAD_HASH), PeerDataValidator.checkHash(it)) }
        assertEquals(rejected(Reason.BAD_HASH), PeerDataValidator.checkEntry(entry.copy(hash = "x")))
    }

    @Test
    fun `accepts sizes from 1 byte to 8 GiB`() {
        val max = 8L * 1024 * 1024 * 1024
        listOf(1L, max).forEach {
            val sized = entry.copy(size = it)
            assertEquals(ok(sized), PeerDataValidator.checkEntry(sized))
        }
        listOf(Long.MIN_VALUE, -1L, 0L, max + 1).forEach {
            assertEquals(rejected(Reason.BAD_SIZE), PeerDataValidator.checkEntry(entry.copy(size = it)))
        }
    }

    @Test
    fun `accepts only image and video types that match the kind`() {
        val video = entry.copy(mime = "video/mp4", kind = MediaKind.VIDEO)
        assertEquals(ok(video), PeerDataValidator.checkEntry(video))
        assertEquals(rejected(Reason.BAD_MIME), PeerDataValidator.checkEntry(entry.copy(mime = "text/html")))
        assertEquals(rejected(Reason.WRONG_KIND), PeerDataValidator.checkEntry(entry.copy(mime = "video/mp4")))
        assertEquals(rejected(Reason.WRONG_KIND), PeerDataValidator.checkEntry(video.copy(mime = "image/png")))
    }

    @Test
    fun `removes slashes, dot dot and control characters from names`() {
        assertEquals("ab.jpg", cleaned("../a/b.jpg"))
        assertEquals("ab.jpg", cleaned("..\\a\\b.jpg"))
        assertEquals("ab.jpg", cleaned("a\u0000\n\u007fb.jpg"))
        assertEquals("ab", cleaned("a./.b"))
        assertEquals("ab", cleaned("a.\n.b"))
    }

    @Test
    fun `rejects a name with nothing usable left`() {
        listOf("", " ", ".", "..", "...", "/", "../..", "\n").forEach {
            assertEquals(rejected(Reason.BAD_NAME), PeerDataValidator.checkEntry(entry.copy(name = it)))
        }
    }

    @Test
    fun `cuts a long name and keeps the extension`() {
        assertEquals("a".repeat(251) + ".jpg", cleaned("a".repeat(300) + ".jpg"))
        assertEquals("a".repeat(255), cleaned("a".repeat(300)))
        assertEquals("a".repeat(255), cleaned("a".repeat(255)))
        assertEquals(255, cleaned("a." + "b".repeat(300))?.length)
    }

    @Test
    fun `cutting a name leaves no dot dot and no half character`() {
        assertEquals("a".repeat(250) + ".jpg", cleaned("a".repeat(250) + "." + "a".repeat(50) + ".jpg"))
        assertEquals("a".repeat(250) + ".jpg", cleaned("a".repeat(250) + "\uD83D\uDE00".repeat(10) + ".jpg"))
    }

    @Test
    fun `returns a page with cleaned names`() {
        val result = PeerDataValidator.checkPage(page(listOf(entry.copy(name = "../x.jpg"))))
        assertEquals(ok(page(listOf(entry.copy(name = "x.jpg")))), result)
        assertEquals(ok(page(emptyList())), PeerDataValidator.checkPage(page(emptyList())))
    }

    @Test
    fun `rejects a page with one bad entry`() {
        val result = PeerDataValidator.checkPage(page(listOf(entry, entry.copy(size = 0))))
        assertEquals(rejected(Reason.BAD_SIZE), result)
    }

    @Test
    fun `accepts 100 entries but not 101`() {
        val full = page(List(100) { entry })
        assertEquals(ok(full), PeerDataValidator.checkPage(full))
        val over = page(List(101) { entry })
        assertEquals(rejected(Reason.TOO_MANY_ENTRIES), PeerDataValidator.checkPage(over))
    }

    @Test
    fun `accepts a page of 28000 bytes but not 28001`() {
        val extra = 28_000 - bytes(page(List(100) { entry }))
        val entries = List(100) {
            val pad = extra / 100 + if (it < extra % 100) 1 else 0
            entry.copy(name = "a".repeat(pad) + entry.name)
        }
        val exact = page(entries)
        assertEquals(28_000, bytes(exact))
        assertEquals(ok(exact), PeerDataValidator.checkPage(exact))

        val over = page(entries.dropLast(1) + entries.last().let { it.copy(name = "a" + it.name) })
        assertEquals(rejected(Reason.PAGE_TOO_BIG), PeerDataValidator.checkPage(over))
    }

    @Test
    fun `accepts at most 50000 entries in total`() {
        assertEquals(ok(50_000), PeerDataValidator.checkManifestTotal(50_000))
        assertEquals(rejected(Reason.TOO_MANY_ENTRIES), PeerDataValidator.checkManifestTotal(50_001))
    }

    @Test
    fun `checks FILE_BEGIN against what was asked`() {
        val begin = ControlMessage.FileBegin(hash, 1000, 200, 1_048_576)
        fun check(message: ControlMessage.FileBegin) = PeerDataValidator.checkFileBegin(message, entry, 200)

        assertEquals(ok(begin), check(begin))
        assertEquals(rejected(Reason.DIFFERENT_HASH), check(begin.copy(hash = "b".repeat(64))))
        assertEquals(rejected(Reason.DIFFERENT_SIZE), check(begin.copy(size = 999)))
        assertEquals(rejected(Reason.DIFFERENT_OFFSET), check(begin.copy(offset = 0)))
        listOf(65_536, 4_194_304).forEach {
            assertEquals(ok(begin.copy(chunkSize = it)), check(begin.copy(chunkSize = it)))
        }
        listOf(-1, 0, 65_535, 4_194_305).forEach {
            assertEquals(rejected(Reason.BAD_CHUNK_SIZE), check(begin.copy(chunkSize = it)))
        }
    }

    @Test
    fun `accepts a FETCH offset from 0 to the size`() {
        listOf(0L, 1000L).forEach { assertEquals(ok(it), PeerDataValidator.checkFetchOffset(it, 1000)) }
        listOf(-1L, 1001L).forEach {
            assertEquals(rejected(Reason.BAD_OFFSET), PeerDataValidator.checkFetchOffset(it, 1000))
        }
    }

    @Test
    fun `checks chunk data length and then uses the chunk planner`() {
        val chunk = ControlMessage.Chunk(hash, 0, 0, 100, 1)
        fun check(dataLength: Int, partLength: Long, message: ControlMessage.Chunk = chunk) =
            PeerDataValidator.checkChunk(message, dataLength, partLength, 1000, 65_536)

        assertEquals(ok(ChunkPlanner.Check.EXPECTED), check(100, 0))
        assertEquals(ok(ChunkPlanner.Check.REPEATED), check(100, 100))
        assertEquals(ok(ChunkPlanner.Check.AHEAD), check(100, 0, chunk.copy(offset = 100)))
        assertEquals(rejected(Reason.WRONG_DATA_LENGTH), check(99, 0))
        assertEquals(rejected(Reason.BAD_CHUNK), check(100, 0, chunk.copy(offset = 901)))
    }
}
