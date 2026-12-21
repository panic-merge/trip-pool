package com.trippool.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.trippool.app.data.db.dao.MediaDao
import com.trippool.app.data.db.dao.ShareSelectionDao
import com.trippool.app.data.db.dao.TransferDao
import com.trippool.app.data.db.dao.TripDao
import com.trippool.app.data.db.entity.MediaEntity
import com.trippool.app.data.db.entity.ShareSelectionEntity
import com.trippool.app.data.db.entity.TransferEntity
import com.trippool.app.data.db.entity.TripEntity

/**
 * The app's one Room database (version 1). Four tables: trip, media, share_selection, transfer.
 * Only the repositories in data/repository/ should use the DAOs.
 */
@Database(
    entities = [
        TripEntity::class,
        MediaEntity::class,
        ShareSelectionEntity::class,
        TransferEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TripPoolDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    abstract fun mediaDao(): MediaDao

    abstract fun shareSelectionDao(): ShareSelectionDao

    abstract fun transferDao(): TransferDao
}
