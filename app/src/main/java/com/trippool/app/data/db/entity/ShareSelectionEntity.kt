package com.trippool.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

/** One row = one photo or video the user picked to share in a trip. */
// ASSUMPTION: no foreign keys between tables, to keep the schema simple. ARCHITECTURE.md does not ask for them.
@Entity(
    tableName = "share_selection",
    primaryKeys = ["trip_id", "media_id"],
)
data class ShareSelectionEntity(
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "media_id") val mediaId: Long,
)
