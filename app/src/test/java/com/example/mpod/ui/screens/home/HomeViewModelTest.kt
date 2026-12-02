package com.example.mpod.ui.screens.home

import com.example.mpod.data.local.dao.EpisodeDao
import com.example.mpod.data.local.dao.PlaylistDao
import com.example.mpod.data.local.dao.PodcastDao
import com.example.mpod.data.local.preferences.AppSettings
import com.example.mpod.data.local.preferences.AppSettingsStore
import com.example.mpod.data.repository.AudiobookRepository
import com.example.mpod.data.repository.PlaylistRepository
import com.example.mpod.data.repository.PodcastRepository
import com.example.mpod.playback.PlaybackQueueInvalidator
import com.example.mpod.playback.PlaybackStatusEvents
import com.example.mpod.playback.SmartListeningManager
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
        val playableFlow = MutableStateFlow(emptyList<com.example.mpod.data.local.model.PlayableItem>())
        val podcastsFlow = MutableStateFlow(emptyList<com.example.mpod.data.local.entity.PodcastEntity>())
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
}
