package com.trippool.app.domain.sync

import com.trippool.app.domain.sync.ChunkPlanner.Check
import com.trippool.app.domain.sync.ChunkPlanner.Range
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ChunkPlannerTest {
    private val mib = ChunkPlanner.DEFAULT_CHUNK_SIZE

    private fun allChunks(size: Long, start: Long = 0): List<Range> =
        generateSequence(ChunkPlanner.next(size, start)) {
            ChunkPlanner.next(size, it.offset + it.length)
        }.toList()

    @Test
    fun `empty file has no chunks`() {
        assertNull(ChunkPlanner.next(0, 0))
    }

    @Test
    fun `exact multiple of the chunk size gives only full chunks`() {
        assertEquals(listOf(Range(0, 0, mib), Range(1, mib.toLong(), mib)), allChunks(2L * mib))
    }

    @Test
    fun `last chunk holds the remainder`() {
        assertEquals(listOf(Range(0, 0, mib), Range(1, mib.toLong(), 10)), allChunks(mib + 10L))
    }

    @Test
    fun `resumes in the middle of a file`() {
        assertEquals(listOf(Range(2, 2L * mib, 5)), allChunks(2L * mib + 5, 2L * mib))
        assertEquals(Range(0, 100, mib), ChunkPlanner.next(3L * mib, 100))
    }

    @Test
    fun `works for files over 4 GB`() {
        val size = 5_000L * mib + 1
        assertEquals(Range(5_000, 5_000L * mib, 1), ChunkPlanner.next(size, 5_000L * mib))
    }

    @Test
    fun `rejects offsets outside the file`() {
        assertThrows(IllegalArgumentException::class.java) { ChunkPlanner.next(10, 11) }
        assertThrows(IllegalArgumentException::class.java) { ChunkPlanner.next(10, -1) }
        assertThrows(IllegalArgumentException::class.java) { ChunkPlanner.next(10, 0, 0) }
    }

    @Test
    fun `resume offset is the smaller of part length and saved offset`() {
        assertEquals(100, ChunkPlanner.resumeOffset(150, 100))
        assertEquals(80, ChunkPlanner.resumeOffset(80, 100))
        assertEquals(0, ChunkPlanner.resumeOffset(0, 100))
    }

    private fun check(offset: Long, length: Int, partLength: Long = 200): Check =
        ChunkPlanner.check(offset, length, partLength, size = 1_000, chunkSize = 100)

    @Test
    fun `sorts chunks into expected, repeated and ahead`() {
        assertEquals(Check.EXPECTED, check(200, 100))
        assertEquals(Check.REPEATED, check(100, 100))
        assertEquals(Check.REPEATED, check(150, 100))
        assertEquals(Check.AHEAD, check(300, 100))
        assertEquals(Check.EXPECTED, check(900, 100, partLength = 900))
    }

    @Test
    fun `rejects impossible chunks`() {
        assertEquals(Check.INVALID, check(-1, 100))
        assertEquals(Check.INVALID, check(200, 0))
        assertEquals(Check.INVALID, check(200, -5))
        assertEquals(Check.INVALID, check(200, 101))
        assertEquals(Check.INVALID, check(901, 100))
        assertEquals(Check.INVALID, check(Long.MAX_VALUE, 100))
    }
}
