package com.paab.app.data.local.di

import android.content.Context
import androidx.room.Room
import com.paab.app.data.local.PaabDatabase
import com.paab.app.data.local.PaabDatabaseMigrations
import com.paab.app.data.local.dao.AudiobookDao
import com.paab.app.data.local.dao.EpisodeDao
import com.paab.app.data.local.dao.PlaylistDao
import com.paab.app.data.local.dao.PodcastDao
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
    fun provideDatabase(@ApplicationContext context: Context): PaabDatabase {
        return Room.databaseBuilder(
            context,
            PaabDatabase::class.java,
            "paab.db"
        )
        .addMigrations(
            PaabDatabaseMigrations.MIGRATION_1_2,
            PaabDatabaseMigrations.MIGRATION_2_3,
            PaabDatabaseMigrations.MIGRATION_3_4,
            PaabDatabaseMigrations.MIGRATION_4_5
        )
        .build()
    }

    @Provides
    fun providePodcastDao(database: PaabDatabase): PodcastDao = database.podcastDao()

    @Provides
    fun provideEpisodeDao(database: PaabDatabase): EpisodeDao = database.episodeDao()

    @Provides
    fun providePlaylistDao(database: PaabDatabase): PlaylistDao = database.playlistDao()

    @Provides
    fun providePendingShareImportDao(database: PaabDatabase) = database.pendingShareImportDao()

    @Provides
    fun provideAudiobookDao(database: PaabDatabase): AudiobookDao = database.audiobookDao()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    fun providePlaylistRepository(
        playlistDao: PlaylistDao,
        audiobookDao: AudiobookDao,
        database: PaabDatabase
    ): com.paab.app.data.repository.PlaylistRepository = com.paab.app.data.repository.PlaylistRepository(
        playlistDao = playlistDao,
        audiobookDao = audiobookDao,
        database = database
    )
}
