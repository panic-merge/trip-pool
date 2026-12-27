package com.trippool.app.data.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trippool.app.data.db.entity.MediaEntity
import com.trippool.app.data.db.entity.ShareSelectionEntity
import com.trippool.app.data.db.entity.TransferEntity
import com.trippool.app.data.db.entity.TripEntity
import com.trippool.app.domain.model.MediaKind
import com.trippool.app.domain.model.MediaSource
import com.trippool.app.domain.model.TransferDirection
import com.trippool.app.domain.model.TransferState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs on a phone or emulator. Uses a database that lives only in memory, so nothing real is touched.
 *
 * Test names use camelCase on purpose: names with spaces in backticks are not allowed in on-device tests
 * when the minimum Android version is below 11 (our minSdk is 29).
 */
@RunWith(AndroidJUnit4::class)
class TripPoolDatabaseTest {
    private lateinit var db: TripPoolDatabase

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, TripPoolDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    // The bytes below are dummy test values, not a real secret.
    private fun trip(id: String = "trip1") =
        TripEntity(id = id, name = "Pokhara", secretEnc = byteArrayOf(1, 2, 3), secretIv = byteArrayOf(4, 5), createdAt = 1000L)

    private fun media(hash: String?, tripId: String = "trip1", name: String = "photo.jpg", takenAt: Long = 1L) =
        MediaEntity(
            tripId = tripId,
            hash = hash,
            name = name,
            size = 100L,
            mime = "image/jpeg",
            kind = MediaKind.PHOTO,
            takenAt = takenAt,
            uri = "content://test/$name/$takenAt",
            source = MediaSource.LOCAL,
            hashSize = null,
            hashModified = null,
        )

    // ---- trip ----

    @Test
    fun tripCanBeSavedAndReadBack() = runBlocking {
        db.tripDao().insert(trip())

        val saved = db.tripDao().getById("trip1")

        assertNotNull(saved)
        assertEquals("Pokhara", saved?.name)
        assertEquals(1, db.tripDao().observeAll().first().size)
    }

    @Test
    fun savingTheSameTripTwiceKeepsOneRow() = runBlocking {
        val first = db.tripDao().insert(trip())
        val second = db.tripDao().insert(trip())

        assertNotEquals(-1L, first)
        assertEquals(-1L, second)
        assertEquals(1, db.tripDao().observeAll().first().size)
    }

    // ---- media ----

    @Test
    fun sameHashInTheSameTripIsSkipped() = runBlocking {
        val first = db.mediaDao().insert(media(hash = "aaa", name = "one.jpg"))
        val second = db.mediaDao().insert(media(hash = "aaa", name = "two.jpg"))

        assertNotEquals(-1L, first)
        assertEquals(-1L, second)
        assertEquals(1, db.mediaDao().observeByTrip("trip1").first().size)
    }

    @Test
    fun sameHashInAnotherTripIsAllowed() = runBlocking {
        val first = db.mediaDao().insert(media(hash = "aaa", tripId = "trip1"))
        val second = db.mediaDao().insert(media(hash = "aaa", tripId = "trip2"))

        assertNotEquals(-1L, first)
        assertNotEquals(-1L, second)
    }

    @Test
    fun manyFilesWithoutAHashYetAreAllowed() = runBlocking {
        db.mediaDao().insert(media(hash = null, name = "a.jpg"))
        db.mediaDao().insert(media(hash = null, name = "b.jpg"))

        assertEquals(2, db.mediaDao().getUnhashed("trip1").size)
    }

    @Test
    fun updateHashFillsInTheHash() = runBlocking {
        val id = db.mediaDao().insert(media(hash = null))

        val changed = db.mediaDao().updateHash(id, hash = "bbb", hashSize = 100L, hashModified = 5L)

        assertEquals(1, changed)
        assertEquals("bbb", db.mediaDao().getById(id)?.hash)
        assertEquals(0, db.mediaDao().getUnhashed("trip1").size)
    }

    @Test
    fun updateHashDoesNothingWhenAnotherFileHasThatHash() = runBlocking {
        db.mediaDao().insert(media(hash = "ccc", name = "one.jpg"))
        val id = db.mediaDao().insert(media(hash = null, name = "two.jpg"))

        val changed = db.mediaDao().updateHash(id, hash = "ccc", hashSize = 100L, hashModified = 5L)

        assertEquals(0, changed)
        assertNull(db.mediaDao().getById(id)?.hash)
    }

    @Test
    fun heldHashesListsOnlyHashedFilesOfThatTrip() = runBlocking {
        db.mediaDao().insert(media(hash = "aaa", name = "one.jpg"))
        db.mediaDao().insert(media(hash = null, name = "two.jpg"))
        db.mediaDao().insert(media(hash = "zzz", tripId = "trip2", name = "three.jpg"))

        assertEquals(listOf("aaa"), db.mediaDao().getHeldHashes("trip1"))
    }

    @Test
    fun findByUriFindsAnAlreadyListedFile() = runBlocking {
        val item = media(hash = "aaa")
        db.mediaDao().insert(item)

        assertNotNull(db.mediaDao().getByUri("trip1", item.uri))
        assertNull(db.mediaDao().getByUri("trip1", "content://test/other"))
    }

    // ---- share_selection ----

    @Test
    fun sharedListHasOnlyPickedFilesThatHaveAHash() = runBlocking {
        val pickedAndHashed = db.mediaDao().insert(media(hash = "aaa", name = "one.jpg"))
        val pickedNotHashed = db.mediaDao().insert(media(hash = null, name = "two.jpg"))
        db.mediaDao().insert(media(hash = "bbb", name = "three.jpg")) // hashed but not picked
        db.shareSelectionDao().select(ShareSelectionEntity("trip1", pickedAndHashed))
        db.shareSelectionDao().select(ShareSelectionEntity("trip1", pickedNotHashed))

        val shared = db.mediaDao().getSharedWithHash("trip1")

        assertEquals(listOf("aaa"), shared.map { it.hash })
    }

    @Test
    fun pickingTwiceKeepsOneRowAndUnpickingRemovesIt() = runBlocking {
        val id = db.mediaDao().insert(media(hash = "aaa"))
        db.shareSelectionDao().select(ShareSelectionEntity("trip1", id))
        db.shareSelectionDao().select(ShareSelectionEntity("trip1", id))

        assertEquals(listOf(id), db.shareSelectionDao().observeSelectedMediaIds("trip1").first())

        db.shareSelectionDao().deselect("trip1", id)

        assertEquals(emptyList<Long>(), db.shareSelectionDao().observeSelectedMediaIds("trip1").first())
    }

    // ---- transfer ----

    @Test
    fun transferProgressCanBeSavedUpdatedAndReadBack() = runBlocking {
        val row = TransferEntity(
            tripId = "trip1",
            hash = "aaa",
            direction = TransferDirection.IN,
            size = 1000L,
            offset = 0L,
            state = TransferState.QUEUED,
            attempts = 0,
        )
        db.transferDao().upsert(row)

        val changed = db.transferDao().updateProgress(
            tripId = "trip1",
            hash = "aaa",
            direction = TransferDirection.IN,
            offset = 400L,
            state = TransferState.IN_PROGRESS,
        )

        val saved = db.transferDao().get("trip1", "aaa", TransferDirection.IN)
        assertEquals(1, changed)
        assertEquals(400L, saved?.offset)
        assertEquals(TransferState.IN_PROGRESS, saved?.state)
        assertEquals(1, db.transferDao().observeByTrip("trip1").first().size)
    }

    @Test
    fun updatingProgressOfAMissingTransferChangesNothing() = runBlocking {
        val changed = db.transferDao().updateProgress(
            tripId = "trip1",
            hash = "nope",
            direction = TransferDirection.OUT,
            offset = 1L,
            state = TransferState.FAILED,
        )

        assertEquals(0, changed)
    }
}
