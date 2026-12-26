package com.trippool.app.domain.port

import com.trippool.app.domain.model.TransferDirection
import com.trippool.app.domain.model.TransferState

/** Remembers how far each transfer got, so it can resume. Implemented in data/, faked in tests. */
interface TransferProgressStore {
    /** The saved part of one row of the transfer table. */
    data class Progress(
        val size: Long,
        val offset: Long,
        val state: TransferState,
        val attempts: Int,
    )

    /** The saved progress, or null if this transfer was never saved. */
    suspend fun load(tripId: String, hash: String, direction: TransferDirection): Progress?

    /** Adds the progress for this trip, hash and direction, or replaces what was there. */
    suspend fun save(tripId: String, hash: String, direction: TransferDirection, progress: Progress)
}
