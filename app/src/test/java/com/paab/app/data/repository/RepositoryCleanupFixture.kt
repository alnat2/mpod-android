package com.paab.app.data.repository

import android.content.ContextWrapper
import com.paab.app.data.local.dao.EpisodeDao
import com.paab.app.data.local.dao.PlaylistDao
import com.paab.app.data.local.entity.PlaylistItemEntity
import com.paab.app.data.local.model.PlaylistItemWithAudiobook
import com.paab.app.data.local.model.PlaylistItemWithEpisode
import com.paab.app.data.network.ProxyHttpClientFactory
import com.paab.app.playback.SmartListeningManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Mandatory concrete cleanup dependency for refresh/OPML fixtures, which never download. */
internal fun repositoryCleanupManager(episodes: EpisodeDao, client: ProxyHttpClientFactory) =
    SmartListeningManager(object : ContextWrapper(null) {}, object : PlaylistDao {
        override fun getPlaylistItemsWithEpisodesFlow(): Flow<List<PlaylistItemWithEpisode>> = emptyFlow()
        override fun getPlaylistItemsWithEpisodes(): List<PlaylistItemWithEpisode> = emptyList()
        override fun getAllPlaylistItems(): List<PlaylistItemEntity> = emptyList()
        override fun getMaxPosition(): Int? = null
        override fun isEpisodeInPlaylist(episodeId: Long) = false
        override fun insertPlaylistItem(item: PlaylistItemEntity): Long = error("Refresh/OPML does not mutate playlist")
        override fun insertPlaylistItems(items: List<PlaylistItemEntity>): List<Long> = error("Refresh/OPML does not mutate playlist")
        override fun removeFromPlaylist(episodeId: Long) = error("Refresh/OPML does not mutate playlist")
        override fun clearPlaylist() = error("Refresh/OPML does not mutate playlist")
        override fun updatePosition(episodeId: Long, position: Int): Int = error("Refresh/OPML does not mutate playlist")
        override fun getPlaylistItemsWithAudiobooksFlow(): Flow<List<PlaylistItemWithAudiobook>> = emptyFlow()
        override fun getPlaylistItemsWithAudiobooks(): List<PlaylistItemWithAudiobook> = emptyList()
        override fun getAllPlaylistItemsFlow(): Flow<List<PlaylistItemEntity>> = emptyFlow()
        override fun isAudiobookInPlaylist(audiobookId: Long): Boolean = false
        override fun removeAudiobookFromPlaylist(audiobookId: Long) = error("Refresh/OPML does not mutate playlist")
        override fun updateAudiobookPosition(audiobookId: Long, position: Int): Int = error("Refresh/OPML does not mutate playlist")
        override fun deleteEpisodesNotIn(episodeIds: List<Long>) = error("Refresh/OPML does not mutate playlist")
        override fun deleteEpisodeItems() = error("Refresh/OPML does not mutate playlist")
        override fun deleteAudiobooksNotIn(audiobookIds: List<Long>) = error("Refresh/OPML does not mutate playlist")
        override fun deleteAudiobookItems() = error("Refresh/OPML does not mutate playlist")
    }, episodes, client)
