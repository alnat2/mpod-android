package com.paab.app.data.local

import androidx.room.Database
import androidx.room.TypeConverters
import androidx.room.RoomDatabase
import com.paab.app.data.local.dao.AudiobookDao
import com.paab.app.data.local.dao.EpisodeDao
import com.paab.app.data.local.dao.PendingShareImportDao
import com.paab.app.data.local.dao.PlaylistDao
import com.paab.app.data.local.dao.PodcastDao
import com.paab.app.data.local.entity.AudiobookEntity
import com.paab.app.data.local.entity.AudiobookPlaylistTrackEntity
import com.paab.app.data.local.entity.AudiobookTrackEntity
import com.paab.app.data.local.entity.EpisodeEntity
import com.paab.app.data.local.entity.PendingShareImportEntity
import com.paab.app.data.local.entity.PlaylistItemEntity
import com.paab.app.data.local.entity.PodcastEntity

@Database(
    entities = [
        PodcastEntity::class,
        EpisodeEntity::class,
        PlaylistItemEntity::class,
        PendingShareImportEntity::class,
        AudiobookEntity::class,
        AudiobookTrackEntity::class,
        AudiobookPlaylistTrackEntity::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(ShareImportStatusConverter::class)
abstract class PaabDatabase : RoomDatabase() {
    abstract fun podcastDao(): PodcastDao
    abstract fun episodeDao(): EpisodeDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun pendingShareImportDao(): PendingShareImportDao
    abstract fun audiobookDao(): AudiobookDao
}
