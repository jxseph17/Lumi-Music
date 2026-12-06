package com.lumi.music

import android.app.Application
import android.content.Context
import com.lumi.music.data.CatalogRepository
import com.lumi.music.data.LocalMusicScanner
import com.lumi.music.data.MusicRepository
import com.lumi.music.data.SettingsStore
import com.lumi.music.data.db.LumiDao
import com.lumi.music.data.db.LumiDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val database = LumiDatabase.get(context)
    val dao: LumiDao = database.dao()
    val settingsStore = SettingsStore(context)
    val catalog = CatalogRepository(settingsStore)
    val scanner = LocalMusicScanner(context, dao)
    val repository = MusicRepository(context, dao, catalog, scanner)

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}

class LumiApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            // Downloads interrupted by process death are picked back up on launch.
            container.dao.pendingDownloads().forEach { download ->
                container.dao.updateDownload(
                    download.trackId, "QUEUED", download.progress,
                    download.bytesDownloaded, download.totalBytes, download.filePath, null
                )
                com.lumi.music.downloads.DownloadScheduler.enqueue(
                    this@LumiApplication,
                    download.trackId,
                    container.settingsStore.current().wifiOnlyDownloads
                )
            }
        }
    }
}
