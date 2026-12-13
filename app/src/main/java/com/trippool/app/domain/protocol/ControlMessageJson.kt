package com.trippool.app.domain.protocol

import kotlinx.serialization.json.Json

/** Turns a [ControlMessage] into JSON text and back. */
object ControlMessageJson {
    private val json = Json {
        classDiscriminator = "t"
        ignoreUnknownKeys = true
    }

    fun encode(message: ControlMessage): String =
        json.encodeToString(ControlMessage.serializer(), message)

    /** Returns null if the text is not a message we understand. */
    fun decode(text: String): ControlMessage? =
        try {
            json.decodeFromString(ControlMessage.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // SerializationException is a kind of IllegalArgumentException.
            null
        }
}
