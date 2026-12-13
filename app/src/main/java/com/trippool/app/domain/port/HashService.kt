package com.trippool.app.domain.port

/** Implemented in data/hash/, faked in tests. */
interface HashService {
    /**
     * SHA-256 of the file as 64 lowercase hex characters.
     * [uri] may also be a "file:" URI, used to check a finished .part file.
     */
    suspend fun sha256(uri: String): String
}
