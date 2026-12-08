package com.paab.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.paab.app.data.local.PaabDatabase
import com.paab.app.data.local.preferences.AppSettingsStore
import com.paab.app.data.network.ProxyHttpClientFactory
import com.paab.app.data.repository.PlaylistRepository
import com.paab.app.playback.AutoRefreshScheduler
import com.paab.app.playback.PlaybackQueueInvalidator
import com.paab.app.playback.SmartListeningManager
import com.paab.app.share.ShareImportManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class PaabApplication : Application(), ImageLoaderFactory, Configuration.Provider {
    @Inject lateinit var okHttpClient: OkHttpClient
    @Inject lateinit var proxyHttpClientFactory: ProxyHttpClientFactory
    @Inject lateinit var appSettingsDataStore: AppSettingsStore
    @Inject lateinit var smartListeningManager: SmartListeningManager
    @Inject lateinit var autoRefreshScheduler: AutoRefreshScheduler
    @Inject lateinit var shareImportManager: ShareImportManager
    @Inject lateinit var workerFactory: HiltWorkerFactory
    // Exposed internal so androidTest suites running under AndroidJUnitRunner can inspect real Hilt instances.
    @Inject internal lateinit var database: PaabDatabase
    @Inject internal lateinit var playlistRepository: PlaylistRepository
    @Inject internal lateinit var queueInvalidator: PlaybackQueueInvalidator

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        proxyHttpClientFactory.configure(appSettingsDataStore, appScope)
        appScope.launch { smartListeningManager.startObserving() }
        shareImportManager.resumePendingImports()
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .build()
}
