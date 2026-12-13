package com.trippool.app.domain.port

import com.trippool.app.domain.protocol.ControlMessage
import kotlinx.coroutines.flow.Flow

/** One open connection to a friend's phone. Implemented in transport/, faked in tests. */
interface Link {
    val role: Role

    /** From Nearby; used in the AUTH proof. Never log it. */
    val rawAuthToken: ByteArray

    // ASSUMPTION: the flow completes when the connection closes, and sending after that does nothing.
    val incoming: Flow<LinkMessage>

    suspend fun send(msg: ControlMessage)

    suspend fun sendChunk(meta: ControlMessage.Chunk, data: ByteArray)

    suspend fun close()
}
