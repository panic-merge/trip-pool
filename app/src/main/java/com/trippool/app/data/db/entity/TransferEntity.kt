package com.trippool.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.trippool.app.domain.model.TransferDirection
import com.trippool.app.domain.model.TransferState

/** One row = the progress of one file being received (IN) or sent (OUT) in a trip. */
// ASSUMPTION: the primary key is (trip_id, hash, direction). ARCHITECTURE.md does not name a key.
@Entity(
    tableName = "transfer",
    primaryKeys = ["trip_id", "hash", "direction"],
)
data class TransferEntity(
    @ColumnInfo(name = "trip_id") val tripId: String,
    val hash: String,
    val direction: TransferDirection,
    val size: Long,
    /** Bytes written so far. Used to resume after a dropped connection. */
    val offset: Long,
    val state: TransferState,
    val attempts: Int,
)
