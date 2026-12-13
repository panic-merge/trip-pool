package com.trippool.app.domain.protocol

import com.trippool.app.domain.model.ManifestEntry
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val PROTOCOL_VERSION = 1

/**
 * The messages two phones send each other. See docs/API_CONTRACT.md.
 *
 * The @SerialName of each class is written as the "t" field. "v" is @Required, so it is
 * always written and a message without it is rejected.
 */
@Serializable
sealed class ControlMessage {
    abstract val v: Int

    @Serializable
    @SerialName("HELLO")
    data class Hello(
        val deviceId: String,
        val name: String,
        val nonce: String,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage() {
        // The nonce must never end up in a log.
        override fun toString() = "Hello(v=$v)"
    }

    @Serializable
    @SerialName("AUTH")
    data class Auth(
        val proof: String,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage() {
        // The proof must never end up in a log.
        override fun toString() = "Auth(v=$v)"
    }

    @Serializable
    @SerialName("MANIFEST_PAGE")
    data class ManifestPage(
        val page: Int,
        val last: Boolean,
        val entries: List<ManifestEntry>,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("FETCH")
    data class Fetch(
        val hash: String,
        val offset: Long,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("FETCH_REJECT")
    data class FetchReject(
        val hash: String,
        val reason: Reason,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage() {
        @Serializable
        enum class Reason { NOT_FOUND, BAD_OFFSET }
    }

    @Serializable
    @SerialName("FILE_BEGIN")
    data class FileBegin(
        val hash: String,
        val size: Long,
        val offset: Long,
        val chunkSize: Int,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("CHUNK")
    data class Chunk(
        val hash: String,
        val index: Int,
        val offset: Long,
        val length: Int,
        val payloadId: Long,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("CHUNK_ACK")
    data class ChunkAck(
        val hash: String,
        val nextOffset: Long,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("FILE_END")
    data class FileEnd(
        val hash: String,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("FILE_RESULT")
    data class FileResult(
        val hash: String,
        val ok: Boolean,
        /** Only set when ok is false. Left out of the JSON when null. */
        val reason: Reason? = null,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage() {
        @Serializable
        enum class Reason { HASH_MISMATCH, SIZE_MISMATCH, NO_SPACE, SAVE_FAILED }
    }

    @Serializable
    @SerialName("SYNC_DONE")
    data class SyncDone(
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()

    @Serializable
    @SerialName("ERROR")
    data class Error(
        val code: String,
        @Required override val v: Int = PROTOCOL_VERSION,
    ) : ControlMessage()
}
