package com.trippool.app.domain.sync

/** The chunk and resume math for one file transfer. See docs/API_CONTRACT.md, CHUNK and Resume. */
object ChunkPlanner {
    const val DEFAULT_CHUNK_SIZE = 1_048_576

    /** One piece of a file. */
    data class Range(val index: Int, val offset: Long, val length: Int)

    enum class Check {
        /** Starts exactly where the .part file ends: write it. */
        EXPECTED,

        /** Starts before the end of the .part file: do not write it, send the ack again. */
        REPEATED,

        /** Starts after the end of the .part file: do not write it, send the ack again. */
        AHEAD,

        /** Cannot be part of this file: close the connection. */
        INVALID,
    }

    /**
     * The chunk the sender should send from [offset], or null when nothing is left.
     * The caller must first reject an offset from the other phone that is outside 0..size.
     */
    fun next(size: Long, offset: Long, chunkSize: Int = DEFAULT_CHUNK_SIZE): Range? {
        require(chunkSize > 0) { "chunkSize must be positive" }
        require(offset in 0..size) { "offset is outside the file" }
        if (offset == size) return null
        val length = minOf(chunkSize.toLong(), size - offset).toInt()
        return Range((offset / chunkSize).toInt(), offset, length)
    }

    /** Where to resume. The caller cuts the .part file to this length before asking for more. */
    fun resumeOffset(partLength: Long, savedOffset: Long): Long = minOf(partLength, savedOffset)

    /** What the receiver should do with a chunk. [offset] and [length] come from the other phone. */
    fun check(offset: Long, length: Int, partLength: Long, size: Long, chunkSize: Int): Check = when {
        offset < 0 || length <= 0 || length > chunkSize -> Check.INVALID
        // Written as a subtraction so that a huge offset cannot overflow.
        offset > size - length -> Check.INVALID
        offset < partLength -> Check.REPEATED
        offset > partLength -> Check.AHEAD
        else -> Check.EXPECTED
    }
}
