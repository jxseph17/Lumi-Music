package com.lumi.music.playback

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.lumi.music.domain.Track
import com.lumi.music.domain.TrackSource
import java.util.concurrent.ConcurrentHashMap

/** Remembers Track objects for ids currently in the player queue. */
object TrackRegistry {
    private val tracks = ConcurrentHashMap<String, Track>()

    fun put(track: Track) {
        tracks[track.id] = track
    }

    fun putAll(list: List<Track>) {
        list.forEach { tracks[it.id] = it }
    }

    fun get(id: String): Track? = tracks[id]
}

/** Live playback preferences the service feeds from DataStore. */
object PlaybackPrefs {
    @Volatile var showNotificationArtwork: Boolean = true
}

fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(playableUri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(if (PlaybackPrefs.showNotificationArtwork) artworkUri?.toUri() else null)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
    )
    .build()

fun MediaItem.toTrack(): Track {
    TrackRegistry.get(mediaId)?.let { return it }
    val metadata = mediaMetadata
    return Track(
        id = mediaId,
        title = metadata.title?.toString() ?: "Unknown track",
        artist = metadata.artist?.toString() ?: "Unknown artist",
        album = metadata.albumTitle?.toString(),
        durationMs = 0,
        artworkUri = metadata.artworkUri?.toString(),
        uri = localConfiguration?.uri?.toString() ?: requestMetadata.mediaUri?.toString() ?: "",
        source = TrackSource.LOCAL
    )
}
