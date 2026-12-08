package com.paab.app.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.paab.app.data.local.entity.AudiobookEntity
import com.paab.app.data.local.entity.EpisodeEntity
import com.paab.app.data.local.entity.PodcastEntity

data class EpisodeWithPodcast(
    @Embedded val episode: EpisodeEntity,
    @Relation(
        parentColumn = "podcastId",
        entityColumn = "id"
    )
    val podcast: PodcastEntity?
)

data class PlaylistItemWithEpisode(
    val playlistItemId: Long,
    val position: Int,
    @Embedded val episode: EpisodeEntity,
    val podcastTitle: String,
    val podcastArtworkUrl: String
)

data class PlaylistItemWithAudiobook(
    val playlistItemId: Long,
    val position: Int,
    @Embedded val audiobook: AudiobookEntity
)
