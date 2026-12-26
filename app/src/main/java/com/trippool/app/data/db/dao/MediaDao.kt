package com.trippool.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trippool.app.data.db.entity.MediaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    /**
     * Returns the new row id, or -1 if this trip already has a file with the same hash (nothing is changed).
     * Rows whose hash is still null never clash with each other.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(media: MediaEntity): Long

    /** Everything in the trip, newest first. This feeds the combined gallery. */
    @Query("SELECT * FROM media WHERE trip_id = :tripId ORDER BY taken_at DESC, id DESC")
    fun observeByTrip(tripId: String): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media WHERE id = :mediaId")
    suspend fun getById(mediaId: Long): MediaEntity?

    @Query("SELECT * FROM media WHERE trip_id = :tripId AND hash = :hash")
    suspend fun getByHash(tripId: String, hash: String): MediaEntity?

    /** Used to skip a URI that is already listed, so a received file does not show up twice. */
    @Query("SELECT * FROM media WHERE trip_id = :tripId AND uri = :uri")
    suspend fun getByUri(tripId: String, uri: String): MediaEntity?

    /** Files that still need to be hashed. */
    @Query("SELECT * FROM media WHERE trip_id = :tripId AND hash IS NULL")
    suspend fun getUnhashed(tripId: String): List<MediaEntity>

    /**
     * Saves the hash of a file. Returns 1 if the row was updated, or 0 if the row is gone or another file in this
     * trip already has the same hash (then nothing is changed).
     */
    @Query(
        "UPDATE OR IGNORE media SET hash = :hash, hash_size = :hashSize, hash_modified = :hashModified " +
            "WHERE id = :mediaId",
    )
    suspend fun updateHash(mediaId: Long, hash: String, hashSize: Long, hashModified: Long): Int

    /** The hashes this phone already holds in the trip. Used to find which files a friend has that we do not. */
    @Query("SELECT hash FROM media WHERE trip_id = :tripId AND hash IS NOT NULL")
    suspend fun getHeldHashes(tripId: String): List<String>

    /** The files the user picked to share that already have a hash. This is what we offer to a friend. */
    @Query(
        "SELECT m.* FROM media m " +
            "INNER JOIN share_selection s ON s.media_id = m.id AND s.trip_id = m.trip_id " +
            "WHERE m.trip_id = :tripId AND m.hash IS NOT NULL " +
            "ORDER BY m.id",
    )
    suspend fun getSharedWithHash(tripId: String): List<MediaEntity>
}
