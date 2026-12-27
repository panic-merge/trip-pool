package com.trippool.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trippool.app.data.db.entity.TransferEntity
import com.trippool.app.domain.model.TransferDirection
import com.trippool.app.domain.model.TransferState
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferDao {
    /** Adds the row, or replaces the existing row for the same (trip, hash, direction). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transfer: TransferEntity)

    @Query("SELECT * FROM transfer WHERE trip_id = :tripId AND hash = :hash AND direction = :direction")
    suspend fun get(tripId: String, hash: String, direction: TransferDirection): TransferEntity?

    /** Every transfer in the trip. The sync banner counts these to show "Syncing 12 of 40". */
    @Query("SELECT * FROM transfer WHERE trip_id = :tripId")
    fun observeByTrip(tripId: String): Flow<List<TransferEntity>>

    // ASSUMPTION: `offset` is written with backticks because OFFSET is also an SQL keyword.
    /** Saves how many bytes are written and the new state. Returns 1 if the row exists, 0 if not. */
    @Query(
        "UPDATE transfer SET `offset` = :offset, state = :state " +
            "WHERE trip_id = :tripId AND hash = :hash AND direction = :direction",
    )
    suspend fun updateProgress(
        tripId: String,
        hash: String,
        direction: TransferDirection,
        offset: Long,
        state: TransferState,
    ): Int
}
