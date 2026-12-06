package com.lumi.music.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AudiusList<T>(val data: List<T> = emptyList())

@Serializable
data class AudiusArtwork(
    @SerialName("150x150") val small: String? = null,
    @SerialName("480x480") val medium: String? = null,
    @SerialName("1000x1000") val large: String? = null
)

@Serializable
data class AudiusUser(
    val id: String = "",
    val name: String = "",
    val handle: String = "",
    val bio: String? = null,
    val profile_picture: AudiusArtwork? = null,
    @SerialName("follower_count") val followerCount: Long? = null,
    @SerialName("track_count") val trackCount: Int? = null
)

@Serializable
data class AudiusTrackDto(
    val id: String = "",
    val title: String = "",
    val duration: Int = 0,
    val genre: String? = null,
    val mood: String? = null,
    val artwork: AudiusArtwork? = null,
    val user: AudiusUser? = null,
    val description: String? = null,
    @SerialName("is_downloadable") val isDownloadable: Boolean = false,
    @SerialName("release_date") val releaseDate: String? = null
)

@Serializable
data class AudiusPlaylistDto(
    val id: String = "",
    @SerialName("playlist_name") val playlistName: String = "",
    val description: String? = null,
    val artwork: AudiusArtwork? = null,
    val user: AudiusUser? = null,
    @SerialName("track_count") val trackCount: Int = 0
) {
    val displayName: String get() = playlistName.ifBlank { "Playlist" }
}

@Serializable
data class AudiusPlaylistTracksDto(val data: List<AudiusTrackDto> = emptyList())

@Serializable
data class JamendoResponse(
    val headers: JamendoHeaders? = null,
    val results: List<JamendoTrackDto> = emptyList()
)

@Serializable
data class JamendoHeaders(val status: String? = null, val code: Int? = null, val error_message: String? = null)

@Serializable
data class JamendoTrackDto(
    val id: String = "",
    val name: String = "",
    val duration: Int = 0,
    @SerialName("artist_name") val artistName: String = "",
    @SerialName("album_name") val albumName: String? = null,
    val image: String? = null,
    val audio: String? = null,
    @SerialName("audiodownload") val audioDownload: String? = null,
    @SerialName("audiodownload_allowed") val downloadAllowed: Boolean = false,
    @SerialName("musicinfo") val musicInfo: JamendoMusicInfo? = null
)

@Serializable
data class JamendoMusicInfo(
    val tags: JamendoTags? = null
)

@Serializable
data class JamendoTags(val genres: List<String> = emptyList())

@Serializable
data class LrcLibLyrics(
    val id: Int = 0,
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
    val instrumental: Boolean = false
)

@Serializable
data class LrcLibSearchResult(
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
    val instrumental: Boolean = false
)
