package com.trippool.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trippool.app.data.db.entity.TripEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    /** Returns the new row id, or -1 if a trip with this id already exists (nothing is changed). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(trip: TripEntity): Long

    @Query("SELECT * FROM trip ORDER BY created_at DESC")
    fun observeAll(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trip WHERE id = :tripId")
    fun observeById(tripId: String): Flow<TripEntity?>

    @Query("SELECT * FROM trip WHERE id = :tripId")
    suspend fun getById(tripId: String): TripEntity?
}
