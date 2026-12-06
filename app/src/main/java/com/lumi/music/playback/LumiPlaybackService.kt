package com.lumi.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import android.os.SystemClock
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
import com.lumi.music.AppContainer
import com.lumi.music.LumiApplication
import com.lumi.music.R
import com.lumi.music.data.LumiSettings
import com.lumi.music.domain.Track
import com.lumi.music.domain.toDomain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground Media3 service: owns ExoPlayer + MediaLibrarySession, which gives us the
 * lock-screen notification, headset/Bluetooth buttons and Android Auto browsing.
 */
@UnstableApi
class LumiPlaybackService : MediaSessionService() {

    private lateinit var container: AppContainer
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaLibrarySession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var settings = LumiSettings()
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var sleepJob: Job? = null
    private var currentHistoryTrack: Track? = null
    private var listenedMs = 0L
    private var lastTickAt = 0L

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = (application as LumiApplication).container

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(OkHttpDataSource.Factory(container.okHttpClient))
            )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(15_000, 60_000, 2_000, 5_000)
                    .build()
            )
            .build()

        AudioEffects.attach(player.audioSessionId)
        player.addListener(playerListener)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { player.volume = 0.18f }
                    override fun onDone(utteranceId: String?) { player.volume = 1f }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { player.volume = 1f }
                })
                ttsReady = true
            }
        }

        mediaSession = MediaLibrarySession.Builder(this, player, libraryCallback)
            .setSessionActivity(openAppIntent())
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_notification)
                }
        )

        scope.launch {
            container.settingsStore.settings.collect { latest ->
                settings = latest
                PlaybackPrefs.showNotificationArtwork = latest.notificationArtwork
                AudioEffects.apply(latest)
                player.setSkipSilenceEnabled(latest.skipSilence)
                player.setPlaybackSpeed(latest.playbackSpeed.coerceIn(0.5f, 2.0f))
                player.pauseAtEndOfMediaItems = !latest.gapless
            }
        }

        scope.launch {
            while (isActive) {
                tick()
                delay(500)
            }
        }
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, com.lumi.music.MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            LumiWidget.update(this@LumiPlaybackService, currentTrack(), isPlaying)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            lastTickAt = SystemClock.elapsedRealtime()
            LumiWidget.update(this@LumiPlaybackService, currentTrack(), player.isPlaying)
            if (settings.djMode && ttsReady && player.isPlaying) {
                val t = currentTrack()
                if (t != null) {
                    val msg = "DJ Livi. Ahora suena ${t.title}, de ${t.artist}."
                    tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "dj")
                }
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            AudioEffects.attach(audioSessionId)
            AudioEffects.apply(settings)
        }

        override fun onPlayerError(error: PlaybackException) {
            // A broken stream should not stop the session: skip to the next item.
            if (player.hasNextMediaItem()) {
                scope.launch {
                    delay(600)
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }
            LumiWidget.update(this@LumiPlaybackService, currentTrack(), player.isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && settings.autoPlay) {
                continueWithRadio()
            }
        }
    }

    /** Real autoplay: appends catalog tracks related to the last one played. */
    private fun continueWithRadio() {
        scope.launch {
            val seed = player.currentMediaItem?.toTrack() ?: return@launch
            if (seed.source == com.lumi.music.domain.TrackSource.LOCAL && seed.uri.isBlank()) return@launch
            val related = runCatching { container.repository.catalog.radioFor(seed) }.getOrNull().orEmpty()
            val existing = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }.toSet()
            val fresh = related.filter { it.id !in existing }.take(15)
            if (fresh.isNotEmpty()) {
                fresh.forEach { TrackRegistry.put(it) }
                player.addMediaItems(fresh.map { it.toMediaItem() })
                player.seekTo(player.mediaItemCount - fresh.size, 0L)
                player.play()
            }
        }
    }

    private fun currentTrack(): Track? = player.currentMediaItem?.toTrack()

    /** Position loop: crossfade, listening statistics and resume bookkeeping. */
    private fun tick() {
        val track = currentTrack()
        if (track?.id != currentHistoryTrack?.id) {
            finalizeHistory()
            currentHistoryTrack = track
            listenedMs = 0
            lastTickAt = SystemClock.elapsedRealtime()
        }
        val now = SystemClock.elapsedRealtime()
        if (player.isPlaying) {
            if (lastTickAt > 0) listenedMs += (now - lastTickAt).coerceAtMost(2_000)
            lastTickAt = now
        } else {
            lastTickAt = now
        }
        applyCrossfade()
    }

    private fun finalizeHistory() {
        val track = currentHistoryTrack ?: return
        val listened = listenedMs
        if (listened > 5_000) {
            val duration = player.duration.takeIf { it > 0 } ?: track.durationMs
            scope.launch {
                runCatching {
                    container.repository.recordHistory(
                        track, listened,
                        duration > 0 && listened > duration * 0.8
                    )
                }
            }
        }
        listenedMs = 0
    }

    private fun applyCrossfade() {
        val fadeSeconds = settings.crossfadeSeconds
        if (fadeSeconds <= 0) {
            if (player.volume != 1f) player.volume = 1f
            return
        }
        if (!player.isPlaying) return
        val duration = player.duration
        val position = player.currentPosition
        if (duration <= 0 || position < 0) return
        val fadeMs = fadeSeconds * 1000L
        val remaining = duration - position
        player.volume = when {
            remaining in 0..fadeMs -> (remaining.toFloat() / fadeMs).coerceIn(0f, 1f)
            position < 900 -> (position / 900f).coerceIn(0f, 1f)
            else -> 1f
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            SleepTimer.reset()
            return
        }
        SleepTimer.selectedMinutes.value = minutes
        val end = System.currentTimeMillis() + minutes * 60_000L
        sleepJob = scope.launch {
            while (isActive) {
                val left = end - System.currentTimeMillis()
                SleepTimer.remainingMs.value = left.coerceAtLeast(0)
                if (left <= 0) {
                    player.pause()
                    SleepTimer.reset()
                    break
                }
                delay(1000)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            LumiWidget.ACTION_TOGGLE -> if (player.isPlaying) player.pause() else player.play()
            LumiWidget.ACTION_NEXT -> if (player.hasNextMediaItem()) player.seekToNextMediaItem()
            LumiWidget.ACTION_PREVIOUS -> player.seekToPreviousMediaItem()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep playing in the background; the system calls onDestroy when it stops us.
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        finalizeHistory()
        instance = null
        scope.cancel()
        mediaSession?.release()
        player.release()
        tts?.stop()
        tts?.shutdown()
        tts = null
        AudioEffects.release()
        SleepTimer.reset()
        super.onDestroy()
    }

    // ------------------------------------------------------------- library tree

    private val libraryCallback = object : MediaLibrarySession.Callback {
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId(ROOT_ID)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("Lumi Music")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .build()
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = onIo { childrenOf(parentId) }
            return Futures.transform(
                future,
                { children -> LibraryResult.ofItemList(ImmutableList.copyOf(children), params) },
                MoreExecutors.directExecutor()
            )
        }
    }

    private suspend fun childrenOf(parentId: String): List<MediaItem> = when {
        parentId == ROOT_ID -> listOf(
            browseItem(CAT_RECENT, "Escuchado recientemente", "Tu historial"),
            browseItem(CAT_FAVORITES, "Favoritos", "Tus canciones"),
            browseItem(CAT_PLAYLISTS, "Listas de reproducción", "Tus listas"),
            browseItem(CAT_DOWNLOADS, "Descargas", "Música sin conexión"),
            browseItem(CAT_LOCAL, "Música local", "Archivos del dispositivo")
        )

        parentId == CAT_RECENT -> container.repository.recentlyPlayed.first().map { it.toMediaItem() }
        parentId == CAT_FAVORITES -> container.repository.favorites.first().map { it.toMediaItem() }
        parentId == CAT_DOWNLOADS -> container.repository.offlineTracks.first().map { it.toMediaItem() }
        parentId == CAT_LOCAL -> container.repository.localTracks.first().map { it.toMediaItem() }
        parentId == CAT_PLAYLISTS -> container.repository.playlists.first().map { playlist ->
            MediaItem.Builder()
                .setMediaId("playlist:${playlist.id}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(playlist.name)
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setArtworkUri(playlist.coverUri?.toUri())
                        .build()
                )
                .build()
        }

        parentId.startsWith("playlist:") -> {
            val id = parentId.removePrefix("playlist:").toLongOrNull()
            if (id == null) emptyList() else container.repository.tracksForPlaylistOnce(id).map { it.toMediaItem() }
        }

        else -> emptyList()
    }

    private fun browseItem(id: String, title: String, subtitle: String? = null): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .build()
            )
            .build()

    private fun <T> onIo(block: suspend () -> T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        scope.launch {
            try {
                future.set(block())
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    companion object {
        private const val ROOT_ID = "lumi:root"
        private const val CAT_RECENT = "lumi:recent"
        private const val CAT_FAVORITES = "lumi:favorites"
        private const val CAT_PLAYLISTS = "lumi:playlists"
        private const val CAT_DOWNLOADS = "lumi:downloads"
        private const val CAT_LOCAL = "lumi:local"

        @Volatile
        var instance: LumiPlaybackService? = null
            private set
    }
}
