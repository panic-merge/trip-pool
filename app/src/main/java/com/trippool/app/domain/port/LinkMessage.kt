package com.trippool.app.domain.port

import com.trippool.app.domain.protocol.ControlMessage

/** Something that arrived from the other phone. */
sealed class LinkMessage {
    data class Control(val message: ControlMessage) : LinkMessage()

    /** A CHUNK message together with its data. The Link pairs the two before handing them over. */
    class Chunk(val meta: ControlMessage.Chunk, val data: ByteArray) : LinkMessage()
}
