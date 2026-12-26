package com.trippool.app.domain.port

/** Reads the file being sent, one piece at a time. Implemented in data/, faked in tests. */
interface SourceReader {
    /**
     * Up to [maxBytes] bytes of [uri] starting at [offset], without loading the whole file.
     * Shorter at the end of the file, and empty when [offset] is at or past the end.
     */
    // ASSUMPTION: null means the file cannot be opened or read (deleted, or access was removed).
    suspend fun read(uri: String, offset: Long, maxBytes: Int): ByteArray?
}
