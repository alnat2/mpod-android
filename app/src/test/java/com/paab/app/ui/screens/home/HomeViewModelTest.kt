package com.paab.app.ui.screens.home

import com.paab.app.data.local.dao.EpisodeDao
import com.paab.app.data.local.dao.PlaylistDao
import com.paab.app.data.local.dao.PodcastDao
import com.paab.app.data.local.entity.AudiobookEntity
import com.paab.app.data.local.entity.AudiobookTrackEntity
import com.paab.app.data.local.model.PlayableItem
import com.paab.app.data.local.preferences.AppSettings
import com.paab.app.data.local.preferences.AppSettingsStore
import com.paab.app.data.repository.AudiobookRepository
import com.paab.app.data.repository.PlaylistRepository
import com.paab.app.data.repository.PodcastRepository
import com.paab.app.playback.PlaybackQueueInvalidator
import com.paab.app.playback.PlaybackStatusEvents
import com.paab.app.playback.SmartListeningManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun actionErrorMessage_persistsAcrossQueueEmissionsUntilDismissed() = runTest(testDispatcher) {
        val podcastDao = mock(PodcastDao::class.java)
        val playlistDao = mock(PlaylistDao::class.java)
        val episodeDao = mock(EpisodeDao::class.java)
        val playlistRepository = mock(PlaylistRepository::class.java)
        val podcastRepository = mock(PodcastRepository::class.java)
        val settingsStore = mock(AppSettingsStore::class.java)
        val smartListeningManager = mock(SmartListeningManager::class.java)
        val audiobookRepository = mock(AudiobookRepository::class.java)

        val settingsFlow = MutableStateFlow(AppSettings())
        val playableFlow = MutableStateFlow(emptyList<com.paab.app.data.local.model.PlayableItem>())
        val podcastsFlow = MutableStateFlow(emptyList<com.paab.app.data.local.entity.PodcastEntity>())
        `when`(podcastDao.getAllPodcastsFlow()).thenReturn(podcastsFlow)
        `when`(playlistRepository.getPlayableItemsFlow()).thenReturn(playableFlow)
        `when`(settingsStore.settingsFlow).thenReturn(settingsFlow)

        val statusEvents = PlaybackStatusEvents()
        val viewModel = HomeViewModel(
            podcastDao = podcastDao,
            playlistDao = playlistDao,
            episodeDao = episodeDao,
            playlistRepository = playlistRepository,
            podcastRepository = podcastRepository,
            appSettingsDataStore = settingsStore,
            queueInvalidator = PlaybackQueueInvalidator(),
            smartListeningManager = smartListeningManager,
            playbackStatusEvents = statusEvents,
            audiobookRepository = audiobookRepository,
            ioDispatcher = testDispatcher
        )

        advanceUntilIdle()
        assertFalse(viewModel.state.value.isLoading)
        statusEvents.postError("File not found: ch1.mp3")
        advanceUntilIdle()
        assertEquals("File not found: ch1.mp3", viewModel.state.value.actionErrorMessage)

        // Room/settings emission (e.g. after updateTrackAvailability or switching to audiobook) preserves banner.
        settingsFlow.value = AppSettings(activeEpisodeId = null, activeQueueItemId = "audiobook:7")
        advanceUntilIdle()
        assertNull(viewModel.state.value.activeEpisodeId)
        assertEquals("audiobook:7", viewModel.state.value.activeQueueItemId)
        assertEquals("File not found: ch1.mp3", viewModel.state.value.actionErrorMessage)

        settingsFlow.value = AppSettings(activeEpisodeId = 10L)
        advanceUntilIdle()
        assertEquals(10L, viewModel.state.value.activeEpisodeId)
        assertEquals("episode:10", viewModel.state.value.activeQueueItemId)
        assertEquals("File not found: ch1.mp3", viewModel.state.value.actionErrorMessage)

        viewModel.dismissActionError()
        assertNull(viewModel.state.value.actionErrorMessage)
    }

    @Test
    fun audiobookItemMapping_formatsMultiChapterSeparatelyAndOmitsChapterForSingleBook() = runTest(testDispatcher) {
        val podcastDao = mock(PodcastDao::class.java)
        val playlistDao = mock(PlaylistDao::class.java)
        val episodeDao = mock(EpisodeDao::class.java)
        val playlistRepository = mock(PlaylistRepository::class.java)
        val podcastRepository = mock(PodcastRepository::class.java)
        val settingsStore = mock(AppSettingsStore::class.java)
        val smartListeningManager = mock(SmartListeningManager::class.java)
        val audiobookRepository = mock(AudiobookRepository::class.java)

        val multiBook = AudiobookEntity(
            id = 1L,
            title = "Marsianin",
            author = "Andy Weir",
            folderUri = "content://abooks/1",
            isSingleFile = false
        )
        val multiTrack1 = AudiobookTrackEntity(
            id = 11L,
            audiobookId = 1L,
            title = "Ch 1",
            fileUri = "content://abooks/1/1.mp3",
            trackNumber = 1,
            durationSeconds = 300L,
            isListened = true
        )
        val multiTrack2 = AudiobookTrackEntity(
            id = 12L,
            audiobookId = 1L,
            title = "Ch 2",
            fileUri = "content://abooks/1/2.mp3",
            trackNumber = 2,
            durationSeconds = 361L,
            playbackPositionMs = 10_000L
        )

        val singleBook = AudiobookEntity(
            id = 2L,
            title = "Mir kotorogo ne moglo byt",
            author = "Clifford Simak",
            folderUri = "content://abooks/2.mp3",
            isSingleFile = true
        )
        val singleTrack = AudiobookTrackEntity(
            id = 21L,
            audiobookId = 2L,
            title = "Mir kotorogo ne moglo byt",
            fileUri = "content://abooks/2.mp3",
            trackNumber = 1,
            durationSeconds = 5285L,
            playbackPositionMs = 8_000L
        )

        val singleSelectedFolderBook = AudiobookEntity(
            id = 3L,
            title = "Selected Single Chapter",
            author = "Author",
            folderUri = "content://abooks/3",
            isSingleFile = false
        )
        val singleSelectedTrack = AudiobookTrackEntity(
            id = 31L,
            audiobookId = 3L,
            title = "Only Selected",
            fileUri = "content://abooks/3/1.mp3",
            trackNumber = 1,
            durationSeconds = 120L,
            playbackPositionMs = 5_000L
        )

        `when`(podcastDao.getAllPodcastsFlow()).thenReturn(MutableStateFlow(emptyList()))
        `when`(settingsStore.settingsFlow).thenReturn(MutableStateFlow(AppSettings()))
        `when`(playlistRepository.getPlayableItemsFlow()).thenReturn(
            MutableStateFlow(
                listOf(
                    PlayableItem.AudiobookItem(
                        playlistItemId = 100L,
                        position = 0,
                        audiobook = multiBook,
                        selectedTracks = listOf(multiTrack1, multiTrack2),
                        currentTrack = multiTrack2
                    ),
                    PlayableItem.AudiobookItem(
                        playlistItemId = 101L,
                        position = 1,
                        audiobook = singleBook,
                        selectedTracks = listOf(singleTrack),
                        currentTrack = singleTrack
                    ),
                    PlayableItem.AudiobookItem(
                        playlistItemId = 102L,
                        position = 2,
                        audiobook = singleSelectedFolderBook,
                        selectedTracks = listOf(singleSelectedTrack),
                        currentTrack = singleSelectedTrack
                    )
                )
            )
        )

        val viewModel = HomeViewModel(
            podcastDao = podcastDao,
            playlistDao = playlistDao,
            episodeDao = episodeDao,
            playlistRepository = playlistRepository,
            podcastRepository = podcastRepository,
            appSettingsDataStore = settingsStore,
            queueInvalidator = PlaybackQueueInvalidator(),
            smartListeningManager = smartListeningManager,
            playbackStatusEvents = PlaybackStatusEvents(),
            audiobookRepository = audiobookRepository,
            ioDispatcher = testDispatcher
        )

        advanceUntilIdle()
        val queue = viewModel.state.value.queue
        assertEquals(3, queue.size)

        assertEquals("Chapter 2 / 2", queue[0].chapterLabel)
        assertEquals("00:10 / 06:01", queue[0].formattedDuration)

        assertNull(queue[1].chapterLabel)
        assertEquals("00:08 / 1:28:05", queue[1].formattedDuration)

        assertNull(queue[2].chapterLabel)
        assertEquals("00:05 / 02:00", queue[2].formattedDuration)
    }
}
