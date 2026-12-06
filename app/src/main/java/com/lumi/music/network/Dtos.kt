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
data class DeezerTrackDto(
    val id: Long = 0,
    val title: String = "",
    val duration: Int = 0,
    val preview: String? = null,
    val link: String? = null,
    val artist: DeezerArtistDto? = null,
    val album: DeezerAlbumDto? = null,
    @SerialName("album_cover") val albumCover: String? = null
)

@Serializable
data class DeezerArtistDto(
    val id: Long = 0,
    val name: String = "",
    val picture: String? = null,
    @SerialName("picture_medium") val pictureMedium: String? = null,
    @SerialName("picture_big") val pictureBig: String? = null
)

@Serializable
data class DeezerAlbumDto(
    val id: Long = 0,
    val title: String = "",
    val cover: String? = null,
    @SerialName("cover_medium") val coverMedium: String? = null,
    @SerialName("cover_big") val coverBig: String? = null
)

@Serializable
data class DeezerSearchResponse(
    val data: List<DeezerTrackDto> = emptyList(),
    val total: Int = 0,
    val next: String? = null
)

@Serializable
data class SpotifyTokenResponse(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("token_type") val tokenType: String = "",
    @SerialName("expires_in") val expiresIn: Int = 0
)

@Serializable
data class SpotifySearchResponse(
    val tracks: SpotifyTracksPage? = null
)

@Serializable
data class SpotifyTracksPage(
    val items: List<SpotifyTrackDto> = emptyList(),
    val total: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0
)

@Serializable
data class SpotifyTrackDto(
    val id: String = "",
    val name: String = "",
    @SerialName("duration_ms") val durationMs: Int = 0,
    @SerialName("preview_url") val previewUrl: String? = null,
    val artists: List<SpotifyArtistDto> = emptyList(),
    val album: SpotifyAlbumDto? = null,
    @SerialName("external_urls") val externalUrls: SpotifyExternalUrls? = null
)

@Serializable
data class SpotifyArtistDto(val id: String = "", val name: String = "")

@Serializable
data class SpotifyAlbumDto(
    val name: String = "",
    val images: List<SpotifyImageDto> = emptyList()
)

@Serializable
data class SpotifyImageDto(val url: String = "", val height: Int? = null, val width: Int? = null)

@Serializable
data class SpotifyExternalUrls(val spotify: String? = null)

@Serializable
data class LrcLibSearchResult(
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
    val instrumental: Boolean = false
)
