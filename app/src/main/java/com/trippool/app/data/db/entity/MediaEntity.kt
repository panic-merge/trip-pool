package com.trippool.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.trippool.app.domain.model.MediaKind
import com.trippool.app.domain.model.MediaSource

/**
 * One row = one photo or video in a trip, either from this phone or received from a friend.
 *
 * The same file can only be listed once per trip: (trip_id, hash) is unique. While [hash] is still null
 * (not hashed yet) SQLite allows many such rows, so unhashed local files do not clash.
 */
@Entity(
    tableName = "media",
    indices = [Index(value = ["trip_id", "hash"], unique = true)],
)
data class MediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "trip_id") val tripId: String,
    /** SHA-256 as 64 lowercase hex characters. Null until the file has been hashed. */
    val hash: String?,
    val name: String,
    val size: Long,
    val mime: String,
    val kind: MediaKind,
    @ColumnInfo(name = "taken_at") val takenAt: Long,
    /** A content: or file: URI as text. */
    val uri: String,
    val source: MediaSource,
    /** File size and modified time when [hash] was computed. If either changes, the hash must be redone. */
    @ColumnInfo(name = "hash_size") val hashSize: Long?,
    @ColumnInfo(name = "hash_modified") val hashModified: Long?,
)
