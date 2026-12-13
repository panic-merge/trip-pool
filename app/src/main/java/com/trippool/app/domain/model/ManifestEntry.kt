package com.trippool.app.domain.model

import kotlinx.serialization.Serializable

/** One shared file as described to a friend's phone. See docs/API_CONTRACT.md, MANIFEST_PAGE. */
@Serializable
data class ManifestEntry(
    val hash: String,
    val name: String,
    val size: Long,
    val mime: String,
    val kind: MediaKind,
    val takenAt: Long,
)
