package com.trippool.app.domain.port

import com.trippool.app.domain.model.ManifestEntry
import java.io.File

/** Saves a received file to the gallery. Implemented in data/media/, faked in tests. */
interface MediaSaver {
    /** Call only after the size and SHA-256 of [part] match [entry]. */
    suspend fun save(part: File, entry: ManifestEntry): SaveResult
}
