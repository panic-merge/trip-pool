package com.trippool.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** One row = one trip. The secret is stored encrypted only; this table never holds it in plaintext. */
@Entity(tableName = "trip")
data class TripEntity(
    /** The group id as hex text. */
    @PrimaryKey val id: String,
    val name: String,
    // ASSUMPTION: the encrypted secret and its IV are raw bytes (stored as BLOB). ARCHITECTURE.md gives no type.
    @ColumnInfo(name = "secret_enc") val secretEnc: ByteArray,
    @ColumnInfo(name = "secret_iv") val secretIv: ByteArray,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
