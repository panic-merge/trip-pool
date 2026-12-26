package com.trippool.app.domain.protocol

import com.trippool.app.domain.model.ManifestEntry
import com.trippool.app.domain.model.MediaKind
import com.trippool.app.domain.sync.ChunkPlanner

/** Checks what the other phone sends. See docs/API_CONTRACT.md, Validate what you receive. */
object PeerDataValidator {
    // ASSUMPTION: the name, size, chunkSize and offset limits are "proposed, needs team OK" in the docs.
    // ASSUMPTION: "255 characters" means Kotlin String length, not bytes.
    const val MAX_NAME_LENGTH = 255
    const val MAX_FILE_SIZE = 8L * 1024 * 1024 * 1024
    const val MIN_CHUNK_SIZE = 64 * 1024
    const val MAX_CHUNK_SIZE = 4 * 1024 * 1024
    const val MAX_PAGE_ENTRIES = 100
    const val MAX_PAGE_BYTES = 28_000
    const val MAX_MANIFEST_ENTRIES = 50_000

    private val HASH = Regex("[0-9a-f]{64}")

    /** Why something from the other phone was rejected. */
    enum class Reason {
        BAD_HASH,
        BAD_SIZE,
        BAD_MIME,
        WRONG_KIND,
        BAD_NAME,
        TOO_MANY_ENTRIES,
        PAGE_TOO_BIG,
        DIFFERENT_HASH,
        DIFFERENT_SIZE,
        DIFFERENT_OFFSET,
        BAD_OFFSET,
        BAD_CHUNK_SIZE,
        WRONG_DATA_LENGTH,
        BAD_CHUNK,
    }

    /** The result of a check: the value to use, or the reason it was rejected. */
    sealed class Validation<out T> {
        data class Ok<T>(val value: T) : Validation<T>()

        data class Rejected(val reason: Reason) : Validation<Nothing>()
    }

    /** A hash must be exactly 64 lowercase hex characters. */
    fun checkHash(hash: String): Validation<String> =
        if (HASH.matches(hash)) Validation.Ok(hash) else Validation.Rejected(Reason.BAD_HASH)

    /** Checks one manifest entry. Ok holds the entry with its name cleaned, so use that one. */
    fun checkEntry(entry: ManifestEntry): Validation<ManifestEntry> {
        val kind = kindOf(entry.mime)
        val name = cleanName(entry.name)
        return when {
            !HASH.matches(entry.hash) -> Validation.Rejected(Reason.BAD_HASH)
            entry.size !in 1..MAX_FILE_SIZE -> Validation.Rejected(Reason.BAD_SIZE)
            kind == null -> Validation.Rejected(Reason.BAD_MIME)
            kind != entry.kind -> Validation.Rejected(Reason.WRONG_KIND)
            name == null -> Validation.Rejected(Reason.BAD_NAME)
            else -> Validation.Ok(entry.copy(name = name))
        }
    }

    /** Checks a manifest page and every entry in it. One bad entry rejects the whole page. */
    fun checkPage(page: ControlMessage.ManifestPage): Validation<ControlMessage.ManifestPage> {
        if (page.entries.size > MAX_PAGE_ENTRIES) return Validation.Rejected(Reason.TOO_MANY_ENTRIES)
        // Measures our own encoding of the page, so unknown fields the peer sent are not counted.
        val bytes = ControlMessageJson.encode(page).encodeToByteArray().size
        if (bytes > MAX_PAGE_BYTES) return Validation.Rejected(Reason.PAGE_TOO_BIG)

        val entries = page.entries.map { entry ->
            when (val result = checkEntry(entry)) {
                is Validation.Ok -> result.value
                is Validation.Rejected -> return result
            }
        }
        return Validation.Ok(page.copy(entries = entries))
    }

    /** Checks the number of entries received so far, counting all pages. */
    fun checkManifestTotal(count: Int): Validation<Int> =
        if (count <= MAX_MANIFEST_ENTRIES) {
            Validation.Ok(count)
        } else {
            Validation.Rejected(Reason.TOO_MANY_ENTRIES)
        }

    /** Checks FILE_BEGIN against the file and offset we asked for. */
    fun checkFileBegin(
        message: ControlMessage.FileBegin,
        asked: ManifestEntry,
        askedOffset: Long,
    ): Validation<ControlMessage.FileBegin> = when {
        message.hash != asked.hash -> Validation.Rejected(Reason.DIFFERENT_HASH)
        message.size != asked.size -> Validation.Rejected(Reason.DIFFERENT_SIZE)
        message.offset != askedOffset -> Validation.Rejected(Reason.DIFFERENT_OFFSET)
        message.chunkSize !in MIN_CHUNK_SIZE..MAX_CHUNK_SIZE -> Validation.Rejected(Reason.BAD_CHUNK_SIZE)
        else -> Validation.Ok(message)
    }

    /** The offset in a FETCH must be from 0 to the file size. */
    fun checkFetchOffset(offset: Long, size: Long): Validation<Long> =
        if (offset in 0..size) Validation.Ok(offset) else Validation.Rejected(Reason.BAD_OFFSET)

    /**
     * Checks a chunk and its data. Ok still needs a look: only EXPECTED is written,
     * REPEATED and AHEAD are answered with an ack.
     */
    fun checkChunk(
        chunk: ControlMessage.Chunk,
        dataLength: Int,
        partLength: Long,
        size: Long,
        chunkSize: Int,
    ): Validation<ChunkPlanner.Check> {
        if (dataLength != chunk.length) return Validation.Rejected(Reason.WRONG_DATA_LENGTH)
        val check = ChunkPlanner.check(chunk.offset, chunk.length, partLength, size, chunkSize)
        return if (check == ChunkPlanner.Check.INVALID) {
            Validation.Rejected(Reason.BAD_CHUNK)
        } else {
            Validation.Ok(check)
        }
    }

    /** PHOTO for image types, VIDEO for video types, null for anything else. */
    private fun kindOf(mime: String): MediaKind? = when {
        mime.startsWith("image/") -> MediaKind.PHOTO
        mime.startsWith("video/") -> MediaKind.VIDEO
        else -> null
    }

    /** Removes slashes, ".." and control characters and caps the length. Null if no name is left. */
    private fun cleanName(raw: String): String? {
        var name = raw.filterNot { it == '/' || it == '\\' || it.isISOControl() }
        // Repeated because removing one ".." can leave another behind.
        while (".." in name) name = name.replace("..", "")
        name = shorten(name)
        return name.takeUnless { it.isBlank() || it == "." }
    }

    /** Cuts a long name down to the limit, keeping its extension. */
    private fun shorten(name: String): String {
        if (name.length <= MAX_NAME_LENGTH) return name
        val dot = name.lastIndexOf('.')
        val extension = if (dot > 0 && name.length - dot < MAX_NAME_LENGTH) name.substring(dot) else ""
        // A trailing dot would make ".." with the extension, and half an emoji is not a character.
        val start = name.take(MAX_NAME_LENGTH - extension.length)
            .dropLastWhile { it == '.' || it.isHighSurrogate() }
        return start + extension
    }
}
