package com.example.mpod.data.local.di

import android.content.Context
import androidx.room.Room
import com.example.mpod.data.local.MpodDatabase
import com.example.mpod.data.local.MpodDatabaseMigrations
import com.example.mpod.data.local.dao.AudiobookDao
import com.example.mpod.data.local.dao.EpisodeDao
import com.example.mpod.data.local.dao.PlaylistDao
import com.example.mpod.data.local.dao.PodcastDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MpodDatabase {
        return Room.databaseBuilder(
            context,
            MpodDatabase::class.java,
            "mpoddy.db"
        )
        .addMigrations(
            MpodDatabaseMigrations.MIGRATION_1_2,
            MpodDatabaseMigrations.MIGRATION_2_3,
            MpodDatabaseMigrations.MIGRATION_3_4,
            MpodDatabaseMigrations.MIGRATION_4_5
        )
        .build()
    }

    @Provides
    fun providePodcastDao(database: MpodDatabase): PodcastDao = database.podcastDao()

    @Provides
    fun provideEpisodeDao(database: MpodDatabase): EpisodeDao = database.episodeDao()

    @Provides
    fun providePlaylistDao(database: MpodDatabase): PlaylistDao = database.playlistDao()

    @Provides
    fun providePendingShareImportDao(database: MpodDatabase) = database.pendingShareImportDao()

    @Provides
    fun provideAudiobookDao(database: MpodDatabase): AudiobookDao = database.audiobookDao()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    fun providePlaylistRepository(
        playlistDao: PlaylistDao,
        audiobookDao: AudiobookDao,
        database: MpodDatabase
    ): com.example.mpod.data.repository.PlaylistRepository = com.example.mpod.data.repository.PlaylistRepository(
        playlistDao = playlistDao,
        audiobookDao = audiobookDao,
        database = database
    )
}
