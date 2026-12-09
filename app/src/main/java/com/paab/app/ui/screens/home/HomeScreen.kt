package com.paab.app.ui.screens.home

import android.content.ComponentName
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.paab.app.R
import com.paab.app.playback.PlaybackService
import com.paab.app.ui.components.ModalScreenMobile
import com.paab.app.ui.components.PaabButton
import com.paab.app.ui.components.PaabStatusBanner
import com.paab.app.ui.components.PageHeader
import com.paab.app.ui.components.PlayerPlaylistItem
import com.paab.app.ui.components.PlayerView
import com.paab.app.ui.components.ShowNotesMobile
import com.paab.app.ui.components.StatusBannerType
import com.paab.app.ui.components.figmaDropShadow
import com.paab.app.ui.util.formatAudiobookChapterLabel
import com.paab.app.ui.util.formatAudiobookProgressDuration
import com.paab.app.ui.util.formatEpisodeDuration
import com.paab.app.ui.util.formatProgressTime
import com.paab.app.ui.util.formatRemainingTime
import com.paab.app.ui.util.formatTotalDuration
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun HomeRoute(
    refreshKey: Int = 0,
    onAddRssFeed: () -> Unit = {},
    onImportOpml: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var playbackState by remember { mutableStateOf(HomePlaybackUiState()) }
    var playbackSummary by remember { mutableStateOf(HomePlaybackSummaryUiState()) }
    val playbackStateProvider = remember { { playbackState } }
    val latestActiveEpisodeId by rememberUpdatedState(state.activeEpisodeId)
    val latestActiveQueueItemId by rememberUpdatedState(state.activeQueueItemId)
    val latestQueue by rememberUpdatedState(state.queue)
    val controllerFuture = remember(context) {
        MediaController.Builder(
            context,
            SessionToken(context, ComponentName(context, PlaybackService::class.java))
        ).buildAsync()
    }

    fun updatePlaybackSnapshot() {
        val nextState = controller.toHomePlaybackUiState(
            activeEpisodeId = latestActiveEpisodeId,
            queue = latestQueue,
            activeQueueItemId = latestActiveQueueItemId
        )
        playbackState = nextState

        val nextSummary = nextState.toSummary()
        if (playbackSummary != nextSummary) {
            playbackSummary = nextSummary
        }
    }



    DisposableEffect(controllerFuture) {
        controllerFuture.addListener(
            { runCatching { controllerFuture.get() }.onSuccess { controller = it } },
            ContextCompat.getMainExecutor(context)
        )
        onDispose {
            controller = null
            if (controllerFuture.isDone) {
                runCatching { controllerFuture.get().release() }
            } else {
                controllerFuture.cancel(true)
            }
        }
    }

    LaunchedEffect(refreshKey) {
        if (refreshKey > 0) viewModel.refresh()
    }

    LaunchedEffect(controller, state.activeQueueItemId, state.activeEpisodeId, state.queue) {
        updatePlaybackSnapshot()
    }

    DisposableEffect(controller) {
        val player = controller
        if (player == null) {
            onDispose {}
        } else {
            val listener = object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    updatePlaybackSnapshot()
                }
            }
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
    }

    LaunchedEffect(controller) {
        while (true) {
            updatePlaybackSnapshot()
            val player = controller
            delay(
                if (player?.isPlaying == true) {
                    PLAYING_PLAYBACK_SNAPSHOT_INTERVAL_MS
                } else {
                    IDLE_PLAYBACK_SNAPSHOT_INTERVAL_MS
                }
            )
        }
    }

    LaunchedEffect(playbackSummary.currentEpisodeId) {
        val episodeId = playbackSummary.currentEpisodeId ?: return@LaunchedEffect
        if (episodeId > 0 && episodeId != state.activeEpisodeId) {
            delay(PLAYBACK_ROUTE_REFRESH_DELAY_MS)
            viewModel.refresh(invalidatePlaybackQueue = false)
        }
    }

    var showTimeInputDialog by remember { mutableStateOf(false) }
    var showChaptersModal by remember { mutableStateOf(false) }

    val currentPlayingEpisode = state.queue.firstOrNull { it.id == playbackSummary.currentEpisodeId }
        ?: state.queue.firstOrNull()

    val currentAudiobookId = currentPlayingEpisode?.audiobookId
    val bookTracks by remember(currentAudiobookId) {
        if (currentAudiobookId != null) {
            viewModel.getTracksForAudiobook(currentAudiobookId)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(emptyList())

    HomeScreen(
        state = state,
        playbackSummary = playbackSummary,
        playbackStateProvider = playbackStateProvider,
        onPlayToggle = {
            controller?.let { player ->
                if (playbackIntentActive(player.playWhenReady, player.playerError != null)) {
                    player.pause()
                } else {
                    viewModel.dismissActionError()
                    if (player.mediaItemCount == 0 && currentPlayingEpisode != null) {
                        sendPlayItemCommand(player, currentPlayingEpisode.id)
                    } else {
                        player.prepareIfNeededAndPlay()
                    }
                }
            }
        },
        onSeekBy = { seconds ->
            controller?.let { player ->
                val durationMs = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                val nextPosition = (player.currentPosition + seconds * 1_000L)
                    .coerceIn(0L, durationMs)
                player.seekTo(nextPosition)
            }
        },
        onSeekTo = { progress ->
            controller?.let { player ->
                val durationMs = player.duration.takeIf { it > 0 }
                    ?: playbackStateProvider().durationSeconds.takeIf { it > 0 }?.times(1_000L)
                if (durationMs != null) {
                    player.seekTo((durationMs * progress.coerceIn(0f, 1f)).toLong())
                }
            }
        },
        onSpeedChange = { speed ->
            speed.toFloatOrNull()?.let { speedValue ->
                controller?.setPlaybackSpeed(speedValue)
            }
        },
        onPlayEpisode = { episodeId ->
            controller?.let { player ->
                viewModel.dismissActionError()
                val index = (0 until player.mediaItemCount)
                    .firstOrNull {
                        val mId = player.getMediaItemAt(it).mediaId
                        val qId = com.paab.app.playback.MediaQueueId.fromMediaId(mId)
                        when (qId) {
                            is com.paab.app.playback.MediaQueueId.Episode -> qId.episodeId == episodeId
                            is com.paab.app.playback.MediaQueueId.Audiobook -> -qId.audiobookId == episodeId
                            null -> mId == episodeId.toString()
                        }
                    }
                if (index != null) {
                    val seekPosMs = resolveEpisodeSeekPositionMs(
                        episodeId = episodeId,
                        queue = state.queue,
                        currentMediaItemIndex = player.currentMediaItemIndex,
                        targetMediaItemIndex = index,
                        isPlayerIdle = player.playbackState == Player.STATE_IDLE
                    )
                    if (seekPosMs != null) {
                        player.seekTo(index, seekPosMs)
                    }
                    player.prepareIfNeededAndPlay()
                } else {
                    sendPlayItemCommand(player, episodeId)
                }
            }
        },
        onAddRssFeed = onAddRssFeed,
        onImportOpml = onImportOpml,
        onRetryLoad = viewModel::refresh,
        onMoveEpisode = viewModel::moveEpisode,
        onRemoveEpisodeFromPlaylist = viewModel::removeEpisodeFromPlaylist,
        onElapsedTimeClick = { showTimeInputDialog = true },
        onShowChaptersClick = { showChaptersModal = true },
        onDismissActionError = viewModel::dismissActionError
    )

    if (showTimeInputDialog) {
        com.paab.app.ui.components.PlayerMobileTimeInput(
            onDismiss = { showTimeInputDialog = false },
            onDone = { seekMs ->
                showTimeInputDialog = false
                controller?.seekTo(seekMs)
            }
        )
    }

    if (showChaptersModal && currentPlayingEpisode != null) {
        val activeTrackId = if (playbackState.currentEpisodeId == currentPlayingEpisode.id && playbackState.currentTrackId != null) {
            playbackState.currentTrackId
        } else {
            currentPlayingEpisode.currentTrackId
        }
        com.paab.app.ui.components.ChaptersModal(
            title = currentPlayingEpisode.title,
            author = currentPlayingEpisode.podcastTitle,
            coverUri = currentPlayingEpisode.coverUri,
            tracks = bookTracks,
            currentTrackId = activeTrackId,
            isPlaying = playbackState.isPlaying,
            mode = com.paab.app.ui.components.ChaptersModalMode.Player,
            onDismiss = { showChaptersModal = false },
            onSelectChapter = { track ->
                showChaptersModal = false
                controller?.let { player ->
                    viewModel.dismissActionError()
                    val targetMediaId = "audiobook:${currentPlayingEpisode.audiobookId}:${track.id}"
                    val existingIndex = (0 until player.mediaItemCount).firstOrNull {
                        player.getMediaItemAt(it).mediaId == targetMediaId
                    }
                    if (existingIndex != null) {
                        player.seekTo(existingIndex, track.playbackPositionMs)
                        player.prepareIfNeededAndPlay()
                    } else {
                        val targetId = "audiobook:${currentPlayingEpisode.audiobookId}:${track.id}"
                        val command = androidx.media3.session.SessionCommand(
                            com.paab.app.playback.PlaybackService.CUSTOM_COMMAND_PLAY_ITEM,
                            android.os.Bundle.EMPTY
                        )
                        val args = android.os.Bundle().apply {
                            putString(com.paab.app.playback.PlaybackService.EXTRA_TARGET_ITEM_ID, targetId)
                            putLong(com.paab.app.playback.PlaybackService.EXTRA_PREFERRED_TRACK_ID, track.id)
                        }
                        player.sendCustomCommand(command, args)
                    }
                }
            }
        )
    }
}

internal fun resolveEpisodeSeekPositionMs(
    episodeId: Long,
    queue: List<HomeEpisodeUi>,
    currentMediaItemIndex: Int,
    targetMediaItemIndex: Int,
    isPlayerIdle: Boolean
): Long? {
    if (currentMediaItemIndex == targetMediaItemIndex && !isPlayerIdle) {
        return null
    }
    val targetEpisode = queue.find { it.id == episodeId }
    val positionSeconds = targetEpisode?.playbackPositionSeconds?.takeIf { it > 0 }?.toLong() ?: 0L
    return positionSeconds * 1_000L
}

private fun sendPlayItemCommand(player: MediaController, itemId: Long) {
    val targetId = if (itemId < 0) "audiobook:${-itemId}" else "episode:$itemId"
    val command = androidx.media3.session.SessionCommand(
        PlaybackService.CUSTOM_COMMAND_PLAY_ITEM,
        android.os.Bundle.EMPTY
    )
    val args = android.os.Bundle().apply {
        putString(PlaybackService.EXTRA_TARGET_ITEM_ID, targetId)
    }
    player.sendCustomCommand(command, args)
}

@Composable
fun HomeScreen(
    state: HomeUiState = HomeUiState(),
    playbackSummary: HomePlaybackSummaryUiState = HomePlaybackSummaryUiState(),
    playbackStateProvider: () -> HomePlaybackUiState = { HomePlaybackUiState() },
    onPlayToggle: () -> Unit = {},
    onSeekBy: (Int) -> Unit = {},
    onSeekTo: (Float) -> Unit = {},
    onSpeedChange: (String) -> Unit = {},
    onPlayEpisode: (Long) -> Unit = {},
    onAddRssFeed: () -> Unit = {},
    onImportOpml: () -> Unit = {},
    onRetryLoad: () -> Unit = {},
    onMoveEpisode: (episodeId: Long, offset: Int) -> Unit = { _, _ -> },
    onRemoveEpisodeFromPlaylist: (Long) -> Unit = {},
    onElapsedTimeClick: () -> Unit = {},
    onShowChaptersClick: () -> Unit = {},
    onDismissActionError: () -> Unit = {}
) {
    var showNotesEpisode by remember { mutableStateOf<HomeEpisodeUi?>(null) }
    var draggedEpisodeId by remember { mutableStateOf<Long?>(null) }
    var dragAccumulatorPx by remember { mutableStateOf(0f) }
    val reorderStepPx = with(LocalDensity.current) { 80.dp.toPx() }
    val currentEpisode = state.queue.firstOrNull { it.id == playbackSummary.currentEpisodeId }
        ?: state.queue.firstOrNull()
    var dismissedPlaybackError by remember(playbackSummary.errorMessage) { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            when {
                state.isLoading -> {
                    item {
                        PageHeader(
                            title = "Now playing",
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    item {
                        PaabStatusBanner(
                            message = "Loading playlist",
                            type = StatusBannerType.Loading,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                }

                state.errorMessage != null -> {
                    item {
                        PageHeader(
                            title = "Now playing",
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    item {
                        PaabStatusBanner(
                            message = state.errorMessage,
                            type = StatusBannerType.Error,
                            actionLabel = "Retry",
                            onAction = onRetryLoad,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                }

                !state.hasPodcasts && state.queue.isEmpty() -> {
                    item {
                        PageHeader(
                            title = "No podcasts",
                            subtitle = "Start with one RSS feed or import subscriptions from another app.",
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    item {
                        NoPodcastsEmptyState(
                            onAddRssFeed = onAddRssFeed,
                            onImportOpml = onImportOpml,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                currentEpisode == null -> {
                    item {
                        PageHeader(
                            title = "Now playing",
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    item { PlaylistEmptyState() }
                }

                else -> {
                    item {
                        PageHeader(
                            title = "Now playing",
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }

                    state.actionErrorMessage?.let { message ->
                        item {
                            PaabStatusBanner(
                                message = message,
                                type = StatusBannerType.Error,
                                onDismiss = onDismissActionError,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }
                    }

                    val activePlaybackError = playbackSummary.errorMessage?.takeIf { it != dismissedPlaybackError }
                    activePlaybackError?.let { message ->
                        item {
                            PaabStatusBanner(
                                message = message,
                                type = StatusBannerType.Error,
                                onDismiss = { dismissedPlaybackError = message },
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }
                    }

                    item {
                        val latestPlayerEpisode = rememberUpdatedState(currentEpisode)
                        val playerNotesClick = remember {
                            { showNotesEpisode = latestPlayerEpisode.value }
                        }
                        HomePlayerCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            episode = currentEpisode,
                            playbackStateProvider = playbackStateProvider,
                            onSpeedChange = onSpeedChange,
                            onPlayClick = onPlayToggle,
                            onSeekBackward = { onSeekBy(-15) },
                            onSeekForward = { onSeekBy(30) },
                            onSeekTo = onSeekTo,
                            onNotesClick = playerNotesClick,
                            onElapsedTimeClick = onElapsedTimeClick,
                            onShowChaptersClick = onShowChaptersClick
                        )
                    }

                    item {
                        QueueSummaryCard(
                            text = queueSummary(state.queue),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    itemsIndexed(
                        items = state.queue,
                        key = { _, episode -> episode.id },
                        contentType = { _, _ -> "episode_row" }
                    ) { index, episode ->
                        val isDragging = draggedEpisodeId == episode.id
                        val latestCurrentEpisodeId = rememberUpdatedState(currentEpisode.id)
                        val latestOnPlayToggle = rememberUpdatedState(onPlayToggle)
                        val latestOnPlayEpisode = rememberUpdatedState(onPlayEpisode)
                        val latestOnRemoveEpisodeFromPlaylist = rememberUpdatedState(onRemoveEpisodeFromPlaylist)
                        val latestOnMoveEpisode = rememberUpdatedState(onMoveEpisode)
                        val latestReorderStepPx by rememberUpdatedState(reorderStepPx)
                        val rowClick = remember(episode.id) {
                            { latestOnPlayEpisode.value(episode.id) }
                        }
                        val playToggleClick = remember(episode.id) {
                            {
                                if (episode.id == latestCurrentEpisodeId.value) {
                                    latestOnPlayToggle.value()
                                } else {
                                    latestOnPlayEpisode.value(episode.id)
                                }
                            }
                        }
                        val removeClick = remember(episode.id) {
                            { latestOnRemoveEpisodeFromPlaylist.value(episode.id) }
                        }
                        val effectiveDuration = if (episode.id == currentEpisode.id && (episode.durationSeconds ?: 0) <= 0) {
                            playbackStateProvider().durationSeconds.takeIf { it > 0 }
                        } else {
                            episode.durationSeconds
                        }
                        val isCurrentItem = episode.id == currentEpisode.id
                        val currentPlaybackState = playbackStateProvider()
                        val effectivePodcastName = if (isCurrentItem && episode.isAudiobook && currentPlaybackState.currentChapterTitle != null) {
                            currentPlaybackState.currentChapterTitle
                        } else {
                            episode.podcastTitle
                        }
                        val effectiveChapterLabel = if (
                            isCurrentItem &&
                            episode.isAudiobook &&
                            currentPlaybackState.currentChapterIndex != null &&
                            currentPlaybackState.totalChapters != null
                        ) {
                            formatAudiobookChapterLabel(
                                currentChapterIndex = currentPlaybackState.currentChapterIndex,
                                totalChapters = currentPlaybackState.totalChapters,
                                isSingleFile = episode.isSingleFile
                            )
                        } else {
                            episode.chapterLabel
                        }
                        val effectiveFormattedDuration = if (
                            isCurrentItem &&
                            episode.isAudiobook &&
                            (currentPlaybackState.currentTrackId != null ||
                                (currentPlaybackState.currentChapterIndex != null && currentPlaybackState.totalChapters != null))
                        ) {
                            formatAudiobookProgressDuration(
                                positionSeconds = currentPlaybackState.positionSeconds,
                                durationSeconds = currentPlaybackState.durationSeconds.takeIf { it > 0 } ?: effectiveDuration
                            )
                        } else {
                            episode.formattedDuration ?: formatEpisodeDuration(effectiveDuration)
                        }
                        PlayerPlaylistItem(
                            title = episode.title,
                            podcastName = effectivePodcastName ?: "",
                            chapterInfo = effectiveChapterLabel,
                            duration = effectiveFormattedDuration,
                            isCurrent = isCurrentItem,
                            isPlaying = isCurrentItem && playbackSummary.isPlaying,
                            downloaded = episode.downloaded,
                            actionsEnabled = episode.id !in state.busyEpisodeIds,
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .alpha(if (isDragging) 0.82f else 1f)
                                .then(
                                    if (episode.id in state.busyEpisodeIds || state.queue.size < 2) {
                                        Modifier
                                    } else {
                                        Modifier.pointerInput(episode.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedEpisodeId = episode.id
                                                    dragAccumulatorPx = 0f
                                                },
                                                onDragCancel = {
                                                    draggedEpisodeId = null
                                                    dragAccumulatorPx = 0f
                                                },
                                                onDragEnd = {
                                                    draggedEpisodeId = null
                                                    dragAccumulatorPx = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragAccumulatorPx += dragAmount.y
                                                    if (abs(dragAccumulatorPx) >= latestReorderStepPx) {
                                                        val offset = if (dragAccumulatorPx < 0f) -1 else 1
                                                        latestOnMoveEpisode.value(episode.id, offset)
                                                        dragAccumulatorPx -= latestReorderStepPx * offset
                                                    }
                                                }
                                            )
                                        }
                                    }
                                ),
                            onClick = rowClick,
                            onRemoveFromPlaylist = removeClick,
                            onPlayToggle = playToggleClick
                        )
                    }
                }
            }
        }

        showNotesEpisode?.let { episode ->
            ModalScreenMobile {
                ShowNotesMobile(
                    podcastTitle = "${episode.podcastTitle} - ${episode.title}",
                    notes = episode.summary?.takeIf { it.isNotBlank() } ?: "No show notes for this episode.",
                    onClose = { showNotesEpisode = null }
                )
            }
        }
    }
}

@Composable
private fun QueueSummaryCard(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomePlayerCard(
    episode: HomeEpisodeUi,
    playbackStateProvider: () -> HomePlaybackUiState,
    onSpeedChange: (String) -> Unit,
    onPlayClick: () -> Unit,
    onSeekBackward: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onNotesClick: () -> Unit,
    onElapsedTimeClick: (() -> Unit)? = null,
    onShowChaptersClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val playbackState = playbackStateProvider()
    val effectivePodcastTitle = if (episode.isAudiobook && playbackState.currentChapterTitle != null) {
        playbackState.currentChapterTitle
    } else {
        episode.podcastTitle
    }

    PlayerView(
        modifier = modifier,
        title = episode.title,
        podcastTitle = effectivePodcastTitle,
        elapsedLabel = formatProgressTime(playbackState.positionSeconds),
        durationLabel = formatRemainingTime(
            durationSeconds = playbackState.durationSeconds,
            positionSeconds = playbackState.positionSeconds
        ),
        progress = playbackState.progress,
        isPlaying = playbackState.isPlaying,
        speedLabel = playbackState.speedLabel,
        onSpeedChange = onSpeedChange,
        onPlayClick = onPlayClick,
        onSeekBackward = onSeekBackward,
        onSeekForward = onSeekForward,
        onSeekTo = onSeekTo,
        onNotesClick = onNotesClick,
        isAudiobook = episode.isAudiobook,
        hasChapters = episode.hasChapters,
        onShowChaptersClick = onShowChaptersClick,
        onElapsedTimeClick = onElapsedTimeClick
    )
}

@Composable
private fun PlaylistEmptyState(modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 228.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 228.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Playlist is empty",
                fontSize = 18.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Add episodes from Subscriptions to start listening.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }
}

private fun queueSummary(episodes: List<HomeEpisodeUi>): String {
    val totalSeconds = episodes.sumOf { it.durationSeconds ?: 0 }
    val episodeLabel = if (episodes.size == 1) "episode" else "episodes"
    val durationText = formatTotalDuration(totalSeconds)
    return if (durationText.isNotBlank()) {
        "${episodes.size} $episodeLabel · $durationText"
    } else {
        "${episodes.size} $episodeLabel"
    }
}

data class HomePlaybackSummaryUiState(
    val currentEpisodeId: Long? = null,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null
)

data class HomePlaybackUiState(
    val currentEpisodeId: Long? = null,
    val positionSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isPlaying: Boolean = false,
    val speedLabel: String = "1.0",
    val errorMessage: String? = null,
    val currentTrackId: Long? = null,
    val currentChapterTitle: String? = null,
    val currentChapterIndex: Int? = null,
    val totalChapters: Int? = null
) {
    val remainingSeconds: Int
        get() = (durationSeconds - positionSeconds).coerceAtLeast(0)

    val progress: Float
        get() = if (durationSeconds > 0) {
            (positionSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

private fun HomePlaybackUiState.toSummary(): HomePlaybackSummaryUiState {
    return HomePlaybackSummaryUiState(
        currentEpisodeId = currentEpisodeId,
        isPlaying = isPlaying,
        errorMessage = errorMessage
    )
}

internal fun Player?.toHomePlaybackUiState(
    activeEpisodeId: Long?,
    queue: List<HomeEpisodeUi>,
    activeQueueItemId: String? = null
): HomePlaybackUiState {
    val storedUiId = (activeQueueItemId?.let { stored ->
        when {
            stored.startsWith("episode:") -> stored.removePrefix("episode:").toLongOrNull()
            stored.startsWith("audiobook:") -> stored.removePrefix("audiobook:").toLongOrNull()?.let { -it }
            else -> null
        }
    } ?: activeEpisodeId)?.takeIf { candidate -> queue.any { it.id == candidate } }
    val currentQueueId = com.paab.app.playback.MediaQueueId.fromMediaId(this?.currentMediaItem?.mediaId)
    val episodeId = when (currentQueueId) {
        is com.paab.app.playback.MediaQueueId.Episode -> currentQueueId.episodeId
        is com.paab.app.playback.MediaQueueId.Audiobook -> -currentQueueId.audiobookId
        null -> this?.currentMediaItem?.mediaId?.toLongOrNull()
    } ?: storedUiId ?: queue.firstOrNull()?.id
    val episode = queue.firstOrNull { it.id == episodeId }
    val durationMs = this?.duration?.takeIf { it > 0 }
        ?: ((episode?.durationSeconds ?: 0) * 1_000L)
    val savedPositionMs = episode?.playbackPositionSeconds?.toLong()?.times(1_000L) ?: 0L
    val positionMs = if (this?.playerError != null) {
        savedPositionMs
    } else {
        this?.currentPosition ?: savedPositionMs
    }

    val currentTrackId = when (currentQueueId) {
        is com.paab.app.playback.MediaQueueId.Audiobook -> currentQueueId.trackId
        else -> null
    }
    val extras = this?.currentMediaItem?.mediaMetadata?.extras
    val chapterTitle = when (currentQueueId) {
        is com.paab.app.playback.MediaQueueId.Audiobook -> this?.currentMediaItem?.mediaMetadata?.title?.toString()
        else -> null
    }
    val chapterIdx = extras?.getInt(com.paab.app.playback.PlaybackTrack.EXTRA_CHAPTER_INDEX)?.takeIf { it > 0 }
    val totalChapters = extras?.getInt(com.paab.app.playback.PlaybackTrack.EXTRA_TOTAL_CHAPTERS)?.takeIf { it > 0 }

    return HomePlaybackUiState(
        currentEpisodeId = episodeId,
        positionSeconds = (positionMs / 1_000L).toInt().coerceAtLeast(0),
        durationSeconds = (durationMs / 1_000L).toInt().coerceAtLeast(0),
        isPlaying = playbackIntentActive(this?.playWhenReady == true, this?.playerError != null),
        speedLabel = this?.playbackParameters?.speed.toSpeedLabel(),
        errorMessage = this?.playerError?.let {
            "Could not play this episode. Check its audio source and try again."
        },
        currentTrackId = currentTrackId,
        currentChapterTitle = chapterTitle,
        currentChapterIndex = chapterIdx,
        totalChapters = totalChapters
    )
}

internal fun playbackIntentActive(playWhenReady: Boolean, hasError: Boolean = false): Boolean =
    playWhenReady && !hasError

/** Prepares an idle or errored player before starting playback (shared by Home and MiniPlayer controls). */
internal fun Player.prepareIfNeededAndPlay() {
    if (playerError != null || playbackState == Player.STATE_IDLE) {
        prepare()
    }
    play()
}

private fun Float?.toSpeedLabel(): String = when (this) {
    0.5f -> "0.5"
    0.75f -> "0.75"
    1f -> "1.0"
    1.3f -> "1.3"
    1.5f -> "1.5"
    2f -> "2.0"
    else -> "1.0"
}

private const val PLAYING_PLAYBACK_SNAPSHOT_INTERVAL_MS = 500L
private const val IDLE_PLAYBACK_SNAPSHOT_INTERVAL_MS = 1_500L
private const val PLAYBACK_ROUTE_REFRESH_DELAY_MS = 500L

@Composable
private fun NoPodcastsEmptyState(
    onAddRssFeed: () -> Unit = {},
    onImportOpml: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_huge_podcast),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "No podcasts yet",
                    fontSize = 18.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Add one RSS feed or bring subscriptions from another podcast app with OPML.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaabButton(
                    text = "Add RSS feed",
                    height = 32.dp,
                    radius = 6.dp,
                    modifier = Modifier.weight(1f),
                    onClick = onAddRssFeed
                )
                PaabButton(
                    text = "Import OPML",
                    primary = false,
                    outlined = true,
                    height = 32.dp,
                    radius = 6.dp,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    onClick = onImportOpml
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Home Screen Playback Error / 360",
    widthDp = 360,
    heightDp = 800,
    showBackground = true
)
@Composable
private fun HomeScreenPlaybackErrorPreview() {
    com.paab.app.ui.theme.PaabTheme {
        HomeScreen(
            state = HomeUiState(
                queue = listOf(
                    HomeEpisodeUi(
                        id = 1L,
                        title = "id262026947",
                        podcastTitle = "Audio",
                        durationSeconds = 0,
                        playbackPositionSeconds = 0,
                        isListened = false,
                        downloaded = false,
                        summary = null
                    )
                ),
                activeEpisodeId = 1L,
                hasPodcasts = true
            ),
            playbackSummary = HomePlaybackSummaryUiState(
                currentEpisodeId = 1L,
                isPlaying = false,
                errorMessage = "Could not play this episode. Check its audio source and try again."
            ),
            playbackStateProvider = {
                HomePlaybackUiState(
                    currentEpisodeId = 1L,
                    errorMessage = "Could not play this episode. Check its audio source and try again."
                )
            }
        )
    }
}
