package com.example.mpod.playback

import androidx.media3.common.Player
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackQueueReconciliationTest {
    @Test
    fun identicalQueueAndCurrentEpisodeDoNotRebuildPlayer() {
        assertFalse(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(1L, 2L, 3L),
                currentEpisodeId = 2L,
                targetEpisodeId = 2L,
                preferredEpisodeId = null
            )
        )
    }

    @Test
    fun changedQueueDoesNotRebuildPlayerWhenActiveEpisodeUnchanged() {
        assertFalse(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(1L, 3L),
                currentEpisodeId = 1L,
                targetEpisodeId = 1L,
                preferredEpisodeId = null
            )
        )
    }

    @Test
    fun removingActiveEpisodeFromQueueRebuildsPlayer() {
        assertTrue(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(2L, 3L),
                currentEpisodeId = 1L,
                targetEpisodeId = 2L,
                preferredEpisodeId = null
            )
        )
    }

    @Test
    fun explicitEpisodeSelectionRebuildsPlayerEvenWhenQueueMatches() {
        assertTrue(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(1L, 2L, 3L),
                currentEpisodeId = 2L,
                targetEpisodeId = 2L,
                preferredEpisodeId = 2L
            )
        )
    }

    @Test
    fun changedMediaUriRebuildsPlayerEvenWhenQueueAndEpisodeMatch() {
        assertTrue(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(1L, 2L, 3L),
                currentEpisodeId = 2L,
                targetEpisodeId = 2L,
                preferredEpisodeId = null,
                currentMediaUri = "https://cdn.example.com/audio.mp3",
                targetMediaUri = "file:///data/user/0/com.prod.mpod/files/podcasts/ep_2.mp3"
            )
        )
    }

    @Test
    fun matchingMediaUriDoesNotRebuildPlayer() {
        assertFalse(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(1L, 2L, 3L),
                currentEpisodeId = 2L,
                targetEpisodeId = 2L,
                preferredEpisodeId = null,
                currentMediaUri = "file:///data/user/0/com.prod.mpod/files/podcasts/ep_2.mp3",
                targetMediaUri = "file:///data/user/0/com.prod.mpod/files/podcasts/ep_2.mp3"
            )
        )
    }

    @Test
    fun nullVsNonNullMediaUriRebuildsPlayer() {
        assertTrue(
            requiresPlayerQueueRebuild(
                currentQueueEpisodeIds = listOf(1L, 2L, 3L),
                roomQueueEpisodeIds = listOf(1L, 2L, 3L),
                currentEpisodeId = 2L,
                targetEpisodeId = 2L,
                preferredEpisodeId = null,
                currentMediaUri = null,
                targetMediaUri = "file:///data/user/0/com.prod.mpod/files/podcasts/ep_2.mp3"
            )
        )
    }

    @Test
    fun emptyQueueHasNoPlaybackTarget() {
        assertNull(
            resolveQueuePlaybackTarget(
                queue = emptyList(),
                savedActiveEpisodeId = null,
                currentEpisodeId = 1L,
                currentPositionMs = 10_000,
                currentPlayWhenReady = true
            )
        )
    }

    @Test
    fun reorderPreservesCurrentEpisodePositionAndPlayingState() {
        val target = resolveQueuePlaybackTarget(
            queue = queue(3L to 0L, 1L to 20_000L, 2L to 0L),
            savedActiveEpisodeId = 1L,
            currentEpisodeId = 1L,
            currentPositionMs = 42_000,
            currentPlayWhenReady = true
        )

        assertEquals(1L, target?.episodeId)
        assertEquals(42_000L, target?.positionMs)
        assertTrue(target?.playWhenReady == true)
    }

    @Test
    fun removingInactiveEpisodeDoesNotInterruptPlayback() {
        val target = resolveQueuePlaybackTarget(
            queue = queue(1L to 20_000L, 3L to 0L),
            savedActiveEpisodeId = 1L,
            currentEpisodeId = 1L,
            currentPositionMs = 45_000,
            currentPlayWhenReady = true
        )

        assertEquals(1L, target?.episodeId)
        assertEquals(45_000L, target?.positionMs)
        assertTrue(target?.playWhenReady == true)
    }

    @Test
    fun removingActiveEpisodeSelectsSavedTargetWithoutAutoplay() {
        val target = resolveQueuePlaybackTarget(
            queue = queue(2L to 12_000L, 3L to 0L),
            savedActiveEpisodeId = 2L,
            currentEpisodeId = 1L,
            currentPositionMs = 45_000,
            currentPlayWhenReady = true
        )

        assertEquals(2L, target?.episodeId)
        assertEquals(12_000L, target?.positionMs)
        assertFalse(target?.playWhenReady == true)
    }

    @Test
    fun initialLoadUsesSavedActivePositionWithoutAutoplay() {
        val target = resolveQueuePlaybackTarget(
            queue = queue(1L to 2_000L, 2L to 32_000L),
            savedActiveEpisodeId = 2L,
            currentEpisodeId = null,
            currentPositionMs = 0,
            currentPlayWhenReady = false
        )

        assertEquals(2L, target?.episodeId)
        assertEquals(32_000L, target?.positionMs)
        assertFalse(target?.playWhenReady == true)
    }

    @Test
    fun syncActions_emptyDiffWhenQueuesIdentical() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L, 3L),
            roomQueueIds = listOf(1L, 2L, 3L),
            currentUris = listOf("uri1", "uri2", "uri3"),
            targetUris = listOf("uri1", "uri2", "uri3"),
            currentPlayingIndex = 0
        )
        assertTrue(actions.isEmpty())
    }

    @Test
    fun syncActions_removesItemsNotInRoomQueue() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L, 3L),
            roomQueueIds = listOf(1L, 3L),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.Remove(1)), actions)
    }

    @Test
    fun syncActions_movesReorderedItems() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L, 3L),
            roomQueueIds = listOf(1L, 3L, 2L),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.Move(fromIndex = 2, toIndex = 1)), actions)
    }

    @Test
    fun syncActions_addsNewItemAtEnd() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L),
            roomQueueIds = listOf(1L, 2L, 3L),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.Add(index = 2, episodeId = 3L)), actions)
    }

    @Test
    fun syncActions_addsNewItemInMiddle() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 3L),
            roomQueueIds = listOf(1L, 2L, 3L),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.Add(index = 1, episodeId = 2L)), actions)
    }

    @Test
    fun syncActions_replacesUriForUpcomingItem() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L),
            roomQueueIds = listOf(1L, 2L),
            currentUris = listOf("uri1", "old_uri2"),
            targetUris = listOf("uri1", "new_uri2"),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.ReplaceUri(index = 1, episodeId = 2L)), actions)
    }

    @Test
    fun syncActions_doesNotReplaceUriForActivePlayingItem() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L),
            roomQueueIds = listOf(1L, 2L),
            currentUris = listOf("old_uri1", "uri2"),
            targetUris = listOf("new_uri1", "uri2"),
            currentPlayingIndex = 0
        )
        // Active item URI change is handled at rebuild level, not via hot replacement
        assertTrue(actions.isEmpty())
    }

    @Test
    fun syncActions_combinedRemoveMoveAndAdd() {
        // Current: [1, 2, 3, 4]
        // Target:  [4, 1, 5] (2 and 3 removed, 4 moved to front, 5 added at end)
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L, 3L, 4L),
            roomQueueIds = listOf(4L, 1L, 5L),
            currentPlayingIndex = 0
        )
        // Removals from end: 3 (index 2), then 2 (index 1) -> leaves [1, 4]
        // Move 4 to index 0 -> leaves [4, 1]
        // Add 5 at index 2 -> leaves [4, 1, 5]
        assertEquals(
            listOf(
                QueueAction.Remove(2),
                QueueAction.Remove(1),
                QueueAction.Move(fromIndex = 1, toIndex = 0),
                QueueAction.Add(index = 2, episodeId = 5L)
            ),
            actions
        )
    }

    @Test
    fun syncActions_replacesUriWhenCurrentUriWasNull() {
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L),
            roomQueueIds = listOf(1L, 2L),
            currentUris = listOf("uri1", null),
            targetUris = listOf("uri1", "new_uri2"),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.ReplaceUri(index = 1, episodeId = 2L)), actions)
    }

    @Test
    fun syncActions_removesDuplicateOrTailItems() {
        // Player somehow has duplicate id 1: [1, 2, 1], while room queue is [1, 2]
        val actions = calculateQueueSyncActions(
            currentQueueIds = listOf(1L, 2L, 1L),
            roomQueueIds = listOf(1L, 2L),
            currentPlayingIndex = 0
        )
        assertEquals(listOf(QueueAction.Remove(2)), actions)
    }

    @Test
    fun resolveEffectiveQueueTargetItemId_fallsBackToAudiobookWhenActiveEpisodeStale() {
        val audiobook = com.example.mpod.data.local.model.PlayableItem.AudiobookItem(
            playlistItemId = 10L,
            position = 0,
            audiobook = com.example.mpod.data.local.entity.AudiobookEntity(
                id = 7L,
                title = "Book",
                folderUri = "content://book"
            ),
            selectedTracks = emptyList(),
            currentTrack = null
        )

        val resolved = resolveEffectiveQueueTargetItemId(
            playableItems = listOf(audiobook),
            targetQueueItemId = null,
            preferFirstItem = false,
            currentMediaQueueId = null,
            activeEpisodeId = 999L
        )

        assertEquals("audiobook:7", resolved)
    }

    @Test
    fun resolveEffectiveQueueTargetItemId_keepsActiveEpisodeWhenStillInQueue() {
        val episode = com.example.mpod.data.local.model.PlayableItem.EpisodeItem(
            playlistItemId = 11L,
            position = 0,
            episode = com.example.mpod.data.local.entity.EpisodeEntity(
                id = 42L,
                podcastId = 1L,
                guid = "guid-42",
                title = "Ep 42",
                audioUrl = "https://example.com/42.mp3"
            ),
            podcastTitle = "Pod",
            podcastArtworkUrl = ""
        )

        val resolved = resolveEffectiveQueueTargetItemId(
            playableItems = listOf(episode),
            targetQueueItemId = null,
            preferFirstItem = false,
            currentMediaQueueId = null,
            activeEpisodeId = 42L
        )

        assertEquals("episode:42", resolved)
    }

    @Test
    fun resolveEffectiveQueueTargetItemId_keepsActiveAudiobookInMixedQueue() {
        val episode = episodeItem(episodeId = 10L, position = 0)
        val audiobook = audiobookItem(audiobookId = 7L, position = 1)

        val resolved = resolveEffectiveQueueTargetItemId(
            playableItems = listOf(episode, audiobook),
            targetQueueItemId = null,
            preferFirstItem = false,
            currentMediaQueueId = null,
            activeEpisodeId = null,
            activeQueueItemId = "audiobook:7"
        )

        assertEquals("audiobook:7", resolved)
    }

    @Test
    fun resolveEffectiveQueueTargetItemId_respectsPrecedenceAndNullWhenAlreadyLoaded() {
        val episode1 = episodeItem(episodeId = 1L, position = 0)
        val episode2 = episodeItem(episodeId = 2L, position = 1)
        val audiobook = audiobookItem(audiobookId = 7L, position = 2)
        val items = listOf(episode1, episode2, audiobook)

        // Explicit targetQueueItemId wins over preferFirstItem, currentMediaQueueId, and stored active id
        assertEquals(
            "audiobook:7",
            resolveEffectiveQueueTargetItemId(
                playableItems = items,
                targetQueueItemId = "audiobook:7",
                preferFirstItem = true,
                currentMediaQueueId = MediaQueueId.Episode(2L),
                activeEpisodeId = 1L,
                activeQueueItemId = "episode:1"
            )
        )

        // preferFirstItem wins over currentMediaQueueId and stored active id
        assertEquals(
            "episode:1",
            resolveEffectiveQueueTargetItemId(
                playableItems = items,
                targetQueueItemId = null,
                preferFirstItem = true,
                currentMediaQueueId = MediaQueueId.Episode(2L),
                activeEpisodeId = 2L,
                activeQueueItemId = "audiobook:7"
            )
        )

        // Non-null currentMediaQueueId keeps SlidingWindowResolver bound to currently loaded track
        assertNull(
            resolveEffectiveQueueTargetItemId(
                playableItems = items,
                targetQueueItemId = null,
                preferFirstItem = false,
                currentMediaQueueId = MediaQueueId.Audiobook(audiobookId = 7L, trackId = 70L),
                activeEpisodeId = 1L,
                activeQueueItemId = "episode:1"
            )
        )

        // Null stored state falls back to first item; stale activeQueueItemId also falls back to first
        assertEquals(
            "episode:1",
            resolveEffectiveQueueTargetItemId(
                playableItems = items,
                targetQueueItemId = null,
                preferFirstItem = false,
                currentMediaQueueId = null,
                activeEpisodeId = null,
                activeQueueItemId = null
            )
        )
        assertEquals(
            "episode:1",
            resolveEffectiveQueueTargetItemId(
                playableItems = items,
                targetQueueItemId = null,
                preferFirstItem = false,
                currentMediaQueueId = null,
                activeEpisodeId = null,
                activeQueueItemId = "audiobook:999"
            )
        )
    }

    @Test
    fun shouldSavePositionBeforeQueueRebuild_skipsEndedAndIdleStates() {
        assertFalse(
            shouldSavePositionBeforeQueueRebuild(
                hasCurrentItem = true,
                playbackState = Player.STATE_ENDED,
                isPlaying = false,
                currentPositionMs = 120_000L
            )
        )
        assertFalse(
            shouldSavePositionBeforeQueueRebuild(
                hasCurrentItem = true,
                playbackState = Player.STATE_IDLE,
                isPlaying = false,
                currentPositionMs = 120_000L
            )
        )
        assertFalse(
            shouldSavePositionBeforeQueueRebuild(
                hasCurrentItem = false,
                playbackState = Player.STATE_READY,
                isPlaying = true,
                currentPositionMs = 120_000L
            )
        )
        assertFalse(
            shouldSavePositionBeforeQueueRebuild(
                hasCurrentItem = true,
                playbackState = Player.STATE_READY,
                isPlaying = false,
                currentPositionMs = 0L
            )
        )
        assertTrue(
            shouldSavePositionBeforeQueueRebuild(
                hasCurrentItem = true,
                playbackState = Player.STATE_READY,
                isPlaying = false,
                currentPositionMs = 5_000L
            )
        )
        assertTrue(
            shouldSavePositionBeforeQueueRebuild(
                hasCurrentItem = true,
                playbackState = Player.STATE_BUFFERING,
                isPlaying = true,
                currentPositionMs = 0L
            )
        )
    }

    @Test
    fun persistSerializedQueueItemId_serializesConcurrentWritesAndResolvesLatestInsideLock() = kotlinx.coroutines.runBlocking {
        val mutex = kotlinx.coroutines.sync.Mutex()
        val firstStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
        val allowFirstFinish = kotlinx.coroutines.CompletableDeferred<Unit>()
        val written = mutableListOf<String?>()

        val fakeStore = object : com.example.mpod.data.local.preferences.FakeAppSettingsStore() {
            override suspend fun setActiveQueueItemId(queueItemId: String?) {
                if (queueItemId == "episode:1") {
                    firstStarted.complete(Unit)
                    allowFirstFinish.await()
                }
                written += queueItemId
                super.setActiveQueueItemId(queueItemId)
            }
        }

        val firstJob = launch {
            persistSerializedQueueItemId(mutex, fakeStore) { "episode:1" }
        }
        firstStarted.await()

        var currentItem = "audiobook:2"
        // UNDISPATCHED starts immediately and parks on mutex.withLock before currentItem mutates.
        val secondJob = launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            persistSerializedQueueItemId(mutex, fakeStore) { currentItem }
        }
        currentItem = "audiobook:3"
        kotlinx.coroutines.yield()
        assertEquals(listOf<String?>(), written)

        allowFirstFinish.complete(Unit)
        firstJob.join()
        secondJob.join()

        assertEquals(listOf("episode:1", "audiobook:3"), written)
        assertEquals("audiobook:3", fakeStore.getActiveQueueItemId())
    }

    @Test
    fun shouldAutoPlayAfterQueueRebuild_respectsPrePrepareEndedState() {
        assertFalse(shouldAutoPlayAfterQueueRebuild(forcePlayPreferred = false, playWhenReady = true, wasEnded = true))
        assertTrue(shouldAutoPlayAfterQueueRebuild(forcePlayPreferred = true, playWhenReady = false, wasEnded = true))
        assertTrue(shouldAutoPlayAfterQueueRebuild(forcePlayPreferred = false, playWhenReady = true, wasEnded = false))
        assertFalse(shouldAutoPlayAfterQueueRebuild(forcePlayPreferred = false, playWhenReady = false, wasEnded = false))
    }

    private fun episodeItem(episodeId: Long, position: Int) =
        com.example.mpod.data.local.model.PlayableItem.EpisodeItem(
            playlistItemId = 100L + episodeId,
            position = position,
            episode = com.example.mpod.data.local.entity.EpisodeEntity(
                id = episodeId,
                podcastId = 1L,
                guid = "guid-$episodeId",
                title = "Ep $episodeId",
                audioUrl = "https://example.com/$episodeId.mp3"
            ),
            podcastTitle = "Pod",
            podcastArtworkUrl = ""
        )

    private fun audiobookItem(audiobookId: Long, position: Int) =
        com.example.mpod.data.local.model.PlayableItem.AudiobookItem(
            playlistItemId = 200L + audiobookId,
            position = position,
            audiobook = com.example.mpod.data.local.entity.AudiobookEntity(
                id = audiobookId,
                title = "Book $audiobookId",
                folderUri = "content://book/$audiobookId"
            ),
            selectedTracks = emptyList(),
            currentTrack = null
        )

    private fun queue(vararg entries: Pair<Long, Long>): List<QueueEpisodeState> {
        return entries.map { (episodeId, positionMs) ->
            QueueEpisodeState(episodeId = episodeId, savedPositionMs = positionMs)
        }
    }
}
