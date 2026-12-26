package com.trippool.app.domain.port

import java.io.File

/**
 * The partial files of incoming transfers, one per trip and hash, kept in
 * filesDir/incoming/<tripId>/<hash>.part. Implemented in data/media/, faked in tests.
 */
interface PartStore {
    /** Bytes in the partial file, or 0 if there is none. */
    suspend fun length(tripId: String, hash: String): Long

    /** Adds [data] to the end, creating the file if needed. */
    // ASSUMPTION: false means the write failed, for example because the phone is full.
    suspend fun append(tripId: String, hash: String, data: ByteArray): Boolean

    /** Cuts the file down to [length] bytes. */
    // ASSUMPTION: false means it failed, or the file is shorter than [length].
    suspend fun truncate(tripId: String, hash: String, length: Long): Boolean

    /** Removes the partial file. Does nothing if there is none. */
    suspend fun delete(tripId: String, hash: String)

    /** The partial file itself, to hand to MediaSaver once it is complete and checked. */
    suspend fun file(tripId: String, hash: String): File

    /** Bytes still free where the partial files are kept. */
    suspend fun freeSpace(): Long
}
