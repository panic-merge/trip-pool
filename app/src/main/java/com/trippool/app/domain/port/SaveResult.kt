package com.trippool.app.domain.port

/** What happened when a received file was saved to the gallery. */
sealed class SaveResult {
    data class Saved(val uri: String) : SaveResult()

    data object NoSpace : SaveResult()

    data object Failed : SaveResult()
}
