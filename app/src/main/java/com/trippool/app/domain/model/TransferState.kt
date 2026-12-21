package com.trippool.app.domain.model

/** How far one file transfer has got. */
enum class TransferState { QUEUED, IN_PROGRESS, INTERRUPTED, SAVED, FAILED }
