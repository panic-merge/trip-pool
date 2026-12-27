package com.trippool.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trippool.app.data.db.entity.ShareSelectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShareSelectionDao {
    /** Marks a file as picked. Picking it twice changes nothing. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun select(selection: ShareSelectionEntity)

    /** Un-picks a file. */
    @Query("DELETE FROM share_selection WHERE trip_id = :tripId AND media_id = :mediaId")
    suspend fun deselect(tripId: String, mediaId: Long)

    /** The ids of all picked files in the trip. The Share tab uses this to tick the right photos. */
    @Query("SELECT media_id FROM share_selection WHERE trip_id = :tripId")
    fun observeSelectedMediaIds(tripId: String): Flow<List<Long>>
}
