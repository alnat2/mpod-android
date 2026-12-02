package com.example.mpod.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mpod.MpodApplication
import com.example.mpod.data.local.MpodDatabase
import com.example.mpod.data.local.entity.AudiobookEntity
import com.example.mpod.data.local.entity.AudiobookTrackEntity
import com.example.mpod.data.local.model.PlayableItem
import com.example.mpod.data.repository.PlaylistRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AudiobookDaoIntegrationTest {

    private lateinit var database: MpodDatabase
    private lateinit var audiobookDao: AudiobookDao
    private lateinit var playlistDao: PlaylistDao
    private lateinit var playlistRepository: PlaylistRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<MpodApplication>()
        database = Room.inMemoryDatabaseBuilder(context, MpodDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        audiobookDao = database.audiobookDao()
        playlistDao = database.playlistDao()
        playlistRepository = PlaylistRepository(playlistDao, audiobookDao, database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun isAvailableFiltering_hidesUnavailableTracksInRealSqlite() = runBlocking {
        val bookId = audiobookDao.insertAudiobook(
            AudiobookEntity(
                title = "Room Book",
                author = "Author",
                folderUri = "content://tree/book",
                durationSeconds = 300L
            )
        )
        val availableTrackId = audiobookDao.insertTrack(
            AudiobookTrackEntity(
                audiobookId = bookId,
                title = "Chapter 1",
                fileUri = "content://tree/ch1.mp3",
                trackNumber = 1,
                durationSeconds = 120L,
                isAvailable = true
            )
        )
        val unavailableTrackId = audiobookDao.insertTrack(
            AudiobookTrackEntity(
                audiobookId = bookId,
                title = "Chapter 2",
                fileUri = "content://tree/ch2.mp3",
                trackNumber = 2,
                durationSeconds = 180L,
                isAvailable = false
            )
        )

        val visibleTracks = audiobookDao.getTracksForAudiobook(bookId)
        assertEquals(listOf(availableTrackId), visibleTracks.map { it.id })

        val allTracks = audiobookDao.getAllTracksForAudiobook(bookId)
        assertEquals(listOf(availableTrackId, unavailableTrackId), allTracks.map { it.id })

        assertTrue(playlistRepository.addAudiobookToPlaylist(bookId))
        val selectedBefore = audiobookDao.getSelectedTracksForAudiobook(bookId)
        assertEquals(listOf(availableTrackId), selectedBefore.map { it.id })
        assertEquals(availableTrackId, audiobookDao.getCurrentTrackForAudiobook(bookId)?.id)

        audiobookDao.updateTrackAvailability(availableTrackId, isAvailable = false)
        assertTrue(audiobookDao.getSelectedTracksForAudiobook(bookId).isEmpty())
        assertNull(audiobookDao.getCurrentTrackForAudiobook(bookId))

        val playable = playlistRepository.getPlayableItems().single() as PlayableItem.AudiobookItem
        assertTrue(playable.selectedTracks.isEmpty())
    }

    @Test
    fun deletingTracks_cascadesPlaylistTracksAndCleansOrphanPlaylistItem() = runBlocking {
        val bookId = audiobookDao.insertAudiobook(
            AudiobookEntity(
                title = "Cascade Book",
                author = "Author",
                folderUri = "content://tree/cascade",
                durationSeconds = 200L
            )
        )
        val track1 = audiobookDao.insertTrack(
            AudiobookTrackEntity(
                audiobookId = bookId,
                title = "Ch 1",
                fileUri = "content://tree/c1.mp3",
                trackNumber = 1,
                durationSeconds = 100L,
                isAvailable = true
            )
        )
        val track2 = audiobookDao.insertTrack(
            AudiobookTrackEntity(
                audiobookId = bookId,
                title = "Ch 2",
                fileUri = "content://tree/c2.mp3",
                trackNumber = 2,
                durationSeconds = 100L,
                isAvailable = true
            )
        )

        assertTrue(playlistRepository.addAudiobookToPlaylist(bookId))
        assertTrue(playlistDao.isAudiobookInPlaylist(bookId))

        // Non-existent track ID must be filtered out instead of triggering SQLite FK violation
        playlistRepository.syncAudiobookSelection(bookId, listOf(track1, 999_999L))
        assertEquals(listOf(track1), audiobookDao.getSelectedTrackIdsForAudiobook(bookId))

        // Delete remaining selected track -> SQLite ON DELETE CASCADE removes playlist_track link
        audiobookDao.deleteTracksByIds(listOf(track1))
        assertTrue(audiobookDao.getSelectedTrackIdsForAudiobook(bookId).isEmpty())
        assertTrue(playlistDao.isAudiobookInPlaylist(bookId))

        audiobookDao.deleteEmptyAudiobookPlaylistItems()
        assertEquals(false, playlistDao.isAudiobookInPlaylist(bookId))
        assertEquals(listOf(track2), audiobookDao.getAllTracksForAudiobook(bookId).map { it.id })
    }
}
