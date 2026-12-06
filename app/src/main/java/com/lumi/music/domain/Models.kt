package com.lumi.music.domain

import com.lumi.music.data.db.TrackEntity

enum class TrackSource { LOCAL, AUDIUS, JAMENDO, DEEZER, SPOTIFY, SOUNDCLOUD, ARCHIVE, FREEMUSIC, RADIO }

/** The single track model used across UI, playback and storage. */
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    val artworkUri: String?,
    val uri: String,
    val source: TrackSource,
    val genre: String? = null,
    val artistId: String? = null,
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = false,
    val localPath: String? = null,
    val sizeBytes: Long? = null,
    val addedAt: Long = 0L
) {
    /** URI that should actually be handed to the player: the local file wins when present. */
    val playableUri: String
        get() = localPath?.takeIf { it.isNotBlank() } ?: uri
}

data class Playlist(
    val id: Long,
    val name: String,
    val description: String?,
    val coverUri: String?,
    val trackCount: Int,
    val isAuto: Boolean = false
)

data class Artist(
    val id: String,
    val name: String,
    val imageUrl: String?,
    val bio: String? = null,
    val followerCount: Long? = null,
    val trackCount: Int? = null,
    val isFollowed: Boolean = false
)

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUri: String?
)

data class RemotePlaylist(
    val id: String,
    val name: String,
    val description: String?,
    val artworkUri: String?,
    val artistName: String?,
    val trackCount: Int
)

data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<RemotePlaylist> = emptyList()
)

data class Lyrics(
    val plain: String?,
    val synced: String?,
    val source: String
) {
    val isEmpty: Boolean get() = plain.isNullOrBlank() && synced.isNullOrBlank()

    /** Parses LRC lines into (timeMs, text) pairs. */
    fun syncedLines(): List<Pair<Long, String>> {
        val raw = synced ?: return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val close = line.indexOf(']')
            if (!line.startsWith("[") || close <= 0) return@mapNotNull null
            val stamp = line.substring(1, close)
            val parts = stamp.split(":")
            if (parts.size < 2) return@mapNotNull null
            val minutes = parts[0].toLongOrNull() ?: return@mapNotNull null
            val seconds = parts[1].toDoubleOrNull() ?: return@mapNotNull null
            val text = line.substring(close + 1).trim()
            if (text.isEmpty()) null else (minutes * 60_000L + (seconds * 1000).toLong()) to text
        }.sortedBy { it.first }.toList()
    }
}

fun TrackEntity.toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    artworkUri = artworkUri,
    uri = uri,
    source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.LOCAL),
    genre = genre,
    artistId = artistId,
    isFavorite = isFavorite,
    isDownloaded = downloadState == "COMPLETED" || source == "LOCAL",
    localPath = localPath,
    sizeBytes = sizeBytes,
    addedAt = if (addedAt > 0) addedAt else System.currentTimeMillis()
)

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    artworkUri = artworkUri,
    uri = uri,
    source = source.name,
    genre = genre,
    artistId = artistId,
    isFavorite = isFavorite,
    downloadState = if (isDownloaded) "COMPLETED" else "NONE",
    localPath = localPath,
    sizeBytes = sizeBytes,
    addedAt = if (addedAt > 0) addedAt else System.currentTimeMillis()
)
