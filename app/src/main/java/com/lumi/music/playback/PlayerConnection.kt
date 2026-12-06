package com.lumi.music.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import androidx.core.content.getSystemService
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.lumi.music.data.MusicRepository
import com.lumi.music.domain.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val current: Track? = null,
    val queue: List<Track> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val bufferedMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isFavorite: Boolean = false,
    val error: String? = null
) {
    val hasNext: Boolean get() = index < queue.lastIndex
    val hasPrevious: Boolean get() = index > 0
}

/**
 * UI-side handle to the playback service through a MediaController.
 * Survives activity recreation, so playback state and queue stay in sync.
 */
object PlayerConnection {

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()
    val events = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private var repository: MusicRepository? = null
    private var appContext: Context? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var ticker: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var favoriteRequestId: String? = null
    private var shuffleRequested = false

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refresh(player)
            val error = player.playerError
            if (error != null) {
                _state.update { it.copy(error = error.message ?: "Error de reproducción") }
            }
        }
    }

    fun init(context: Context, repo: MusicRepository) {
        if (controllerFuture != null) return
        appContext = context.applicationContext
        repository = repo
        val token = SessionToken(
            context.applicationContext,
            ComponentName(context.applicationContext, LumiPlaybackService::class.java)
        )
        val future = MediaController.Builder(context.applicationContext, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mediaController = future.get()
                controller = mediaController
                mediaController.addListener(listener)
                _state.update { it.copy(connected = true) }
                refresh(mediaController)
                startTicker()
                pendingAction?.invoke(mediaController)
                pendingAction = null
            }.onFailure {
                events.tryEmit("No se pudo conectar con el reproductor")
            }
        }, MoreExecutors.directExecutor())
    }

    private fun startTicker() {
        if (ticker != null) return
        ticker = mainScope.launch {
            while (isActive) {
                controller?.let { c ->
                    _state.update {
                        it.copy(
                            positionMs = c.currentPosition.coerceAtLeast(0),
                            durationMs = c.duration.coerceAtLeast(0),
                            bufferedMs = c.bufferedPosition.coerceAtLeast(0)
                        )
                    }
                }
                delay(400)
            }
        }
    }

    private fun refresh(player: Player) {
        val mediaId = player.currentMediaItem?.mediaId
        val queue = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toTrack() }
        val cached = mediaId?.let { TrackRegistry.get(it) }
        val index = player.currentMediaItemIndex.coerceAtLeast(0)
        _state.update { old ->
            old.copy(
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                current = cached ?: old.current.takeIf { it?.id == mediaId },
                queue = queue,
                index = index,
                shuffle = shuffleRequested,
                repeatMode = player.repeatMode,
                durationMs = player.duration.coerceAtLeast(0)
            )
        }
        if (mediaId != null && mediaId != favoriteRequestId) {
            favoriteRequestId = mediaId
            mainScope.launch {
                val local = cached ?: repository?.track(mediaId)
                if (local != null) TrackRegistry.put(local)
                val favorite = repository?.isFavorite(mediaId) ?: false
                _state.update {
                    it.copy(current = local ?: it.current, isFavorite = favorite)
                }
            }
        }
    }

    fun withController(action: (MediaController) -> Unit) {
        val c = controller
        if (c != null) {
            runCatching { action(c) }.onFailure { events.tryEmit(it.message ?: "Acción no disponible") }
        } else {
            pendingAction = action
            val ctx = appContext ?: return
            repository?.let { init(ctx, it) }
        }
    }

    // ------------------------------------------------------------------ playback

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        TrackRegistry.putAll(tracks)
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val list = if (_state.value.shuffle) smartShuffle(tracks, safeIndex) else tracks
        val start = list.indexOfFirst { it.id == tracks[safeIndex].id }.coerceAtLeast(0)
        withController { c ->
            c.setMediaItems(list.map { it.toMediaItem() }, start, 0L)
            c.prepare()
            c.play()
        }
        _state.update { it.copy(current = list[start], queue = list, index = start) }
    }

    fun playNext(track: Track) {
        TrackRegistry.put(track)
        withController { c ->
            val insertAt = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
            c.addMediaItem(insertAt, track.toMediaItem())
        }
    }

    fun addToQueue(track: Track) {
        TrackRegistry.put(track)
        withController { c -> c.addMediaItem(track.toMediaItem()) }
    }

    fun togglePlayPause() = withController { if (it.isPlaying) it.pause() else {
        if (it.playbackState == Player.STATE_IDLE) it.prepare()
        it.play()
    } }

    fun next() = withController { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
    fun previous() = withController {
        if (it.currentPosition > 3_000) it.seekTo(0) else it.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs.coerceAtLeast(0)) }
    fun seekBy(deltaMs: Long) = withController {
        it.seekTo((it.currentPosition + deltaMs).coerceIn(0, it.duration.coerceAtLeast(0)))
    }

    /** Smart shuffle: reorders upcoming tracks so the same artist rarely repeats back to back. */
    fun setShuffle(enabled: Boolean) = withController { c ->
        shuffleRequested = enabled
        c.shuffleModeEnabled = false
        if (enabled) {
            val current = c.currentMediaItemIndex
            val upcoming = (current until c.mediaItemCount).map { c.getMediaItemAt(it).toTrack() }
            if (upcoming.size > 1) {
                val ordered = spacedShuffle(upcoming)
                ordered.forEachIndexed { offset, track ->
                    val target = current + offset
                    var from = -1
                    for (i in target until c.mediaItemCount) {
                        if (c.getMediaItemAt(i).mediaId == track.id) { from = i; break }
                    }
                    if (from > target) c.moveMediaItem(from, target)
                }
            }
            _state.update { it.copy(shuffle = true) }
        } else {
            _state.update { it.copy(shuffle = false) }
        }
        refresh(c)
    }

    fun cycleRepeat() = withController { c ->
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        refresh(c)
    }

    fun removeFromQueue(index: Int) = withController { c ->
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) = withController { c ->
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
            c.moveMediaItem(from, to)
        }
    }

    fun playQueueItem(index: Int) = withController { c ->
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
        }
    }

    // ------------------------------------------------------------------ favorites

    fun toggleFavorite(context: Context, repo: MusicRepository) {
        val track = _state.value.current ?: return
        mainScope.launch {
            val next = repo.toggleFavorite(track)
            _state.update { it.copy(isFavorite = next) }
            events.tryEmit(if (next) "Añadido a favoritos" else "Eliminado de favoritos")
        }
    }

    fun refreshFavorite() {
        val id = _state.value.current?.id ?: return
        mainScope.launch {
            val favorite = repository?.isFavorite(id) ?: false
            _state.update { it.copy(isFavorite = favorite) }
        }
    }

    // ------------------------------------------------------------------ volume / timer

    fun systemVolume(): Pair<Int, Int> {
        val audio = appContext?.getSystemService<AudioManager>() ?: return 0 to 0
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC) to
            audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    }

    fun setSystemVolume(volume: Int) {
        val audio = appContext?.getSystemService<AudioManager>() ?: return
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceIn(0, max), 0)
        }
    }

    fun setSleepTimer(minutes: Int) {
        LumiPlaybackService.instance?.startSleepTimer(minutes)
        SleepTimer.selectedMinutes.value = minutes
        if (minutes <= 0) SleepTimer.remainingMs.value = 0
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun smartShuffle(tracks: List<Track>, startIndex: Int): List<Track> {
        val current = tracks[startIndex]
        val rest = spacedShuffle(tracks.filterIndexed { index, _ -> index != startIndex })
        return listOf(current) + rest
    }

    private fun spacedShuffle(tracks: List<Track>): List<Track> {
        val remaining = tracks.shuffled().toMutableList()
        val result = mutableListOf<Track>()
        var lastArtist: String? = null
        while (remaining.isNotEmpty()) {
            val candidate = remaining.firstOrNull { it.artist != lastArtist } ?: remaining.first()
            result += candidate
            lastArtist = candidate.artist
            remaining.remove(candidate)
        }
        return result
    }
}
