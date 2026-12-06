package com.lumi.music.network

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AudiusApi {
    @GET("v1/tracks/trending")
    suspend fun trending(
        @Query("app_name") appName: String = "LumiMusic",
        @Query("limit") limit: Int = 25,
        @Query("genre") genre: String? = null,
        @Query("time") time: String = "week"
    ): AudiusList<AudiusTrackDto>

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("app_name") appName: String = "LumiMusic",
        @Query("limit") limit: Int = 30
    ): AudiusList<AudiusTrackDto>

    @GET("v1/users/search")
    suspend fun searchUsers(
        @Query("query") query: String,
        @Query("app_name") appName: String = "LumiMusic",
        @Query("limit") limit: Int = 12
    ): AudiusList<AudiusUser>

    @GET("v1/playlists/search")
    suspend fun searchPlaylists(
        @Query("query") query: String,
        @Query("app_name") appName: String = "LumiMusic",
        @Query("limit") limit: Int = 12
    ): AudiusList<AudiusPlaylistDto>

    @GET("v1/users/{id}")
    suspend fun user(
        @Path("id") id: String,
        @Query("app_name") appName: String = "LumiMusic"
    ): AudiusSingle<AudiusUser>

    @GET("v1/users/{id}/tracks")
    suspend fun userTracks(
        @Path("id") id: String,
        @Query("app_name") appName: String = "LumiMusic",
        @Query("limit") limit: Int = 40
    ): AudiusList<AudiusTrackDto>

    @GET("v1/playlists/{id}")
    suspend fun playlist(
        @Path("id") id: String,
        @Query("app_name") appName: String = "LumiMusic"
    ): AudiusSingle<AudiusPlaylistDto>

    @GET("v1/playlists/{id}/tracks")
    suspend fun playlistTracks(
        @Path("id") id: String,
        @Query("app_name") appName: String = "LumiMusic"
    ): AudiusList<AudiusTrackDto>

    @GET("v1/playlists/trending")
    suspend fun trendingPlaylists(
        @Query("app_name") appName: String = "LumiMusic",
        @Query("limit") limit: Int = 12
    ): AudiusList<AudiusPlaylistDto>
}

@kotlinx.serialization.Serializable
data class AudiusSingle<T>(val data: T? = null)

interface JamendoApi {
    @GET("v3.0/tracks/")
    suspend fun tracks(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 30,
        @Query("search") search: String? = null,
        @Query("tags") tags: String? = null,
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("include") include: String = "musicinfo",
        @Query("order") order: String = "popularity_week"
    ): JamendoResponse
}

interface DeezerApi {
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 30
    ): DeezerSearchResponse

    @GET("chart/0/tracks")
    suspend fun chart(@Query("limit") limit: Int = 30): DeezerSearchResponse
}

interface SpotifyTokenApi {
    @retrofit2.http.FormUrlEncoded
    @retrofit2.http.POST("api/token")
    suspend fun token(
        @retrofit2.http.Field("grant_type") grantType: String = "client_credentials"
    ): SpotifyTokenResponse
}

interface SpotifyApi {
    @GET("v1/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("type") type: String = "track",
        @Query("limit") limit: Int = 30,
        @Query("market") market: String = "ES"
    ): SpotifySearchResponse

    @GET("v1/browse/new-releases")
    suspend fun newReleases(
        @Query("limit") limit: Int = 20,
        @Query("country") country: String = "ES"
    ): SpotifyNewReleasesResponse
}

@kotlinx.serialization.Serializable
data class SpotifyNewReleasesResponse(
    val albums: SpotifyAlbumsPage? = null
)

@kotlinx.serialization.Serializable
data class SpotifyAlbumsPage(
    val items: List<SpotifyAlbumDto> = emptyList()
)

interface SoundCloudApi {
    @GET("search/tracks")
    suspend fun search(
        @Query("q") query: String,
        @Query("client_id") clientId: String,
        @Query("limit") limit: Int = 30
    ): SoundCloudSearchResponse
}

interface ArchiveApi {
    @GET("advancedsearch.php")
    suspend fun search(
        @Query("q") q: String,
        @Query("fl[]") fields: List<String> = listOf("identifier", "title", "creator", "mediatype"),
        @Query("rows") rows: Int = 20,
        @Query("page") page: Int = 1,
        @Query("output") output: String = "json"
    ): ArchiveSearchResponse

    @GET("metadata/{id}")
    suspend fun metadata(@retrofit2.http.Path("id") id: String): ArchiveMetadata
}

interface FmaApi {
    @GET("tracks/index.json")
    suspend fun search(
        @Query("api_key") apiKey: String,
        @Query("track_title") title: String? = null,
        @Query("limit") limit: Int = 30
    ): FmaResponse
}

interface RadioBrowserApi {
    @GET("json/stations/byname/{name}")
    suspend fun byName(@retrofit2.http.Path("name") name: String): List<RadioStationDto>

    @GET("json/stations/topvote/30")
    suspend fun top(): List<RadioStationDto>
}

interface LyricsApi {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("artist_name") artist: String,
        @Query("track_name") track: String,
        @Query("duration") durationSeconds: Long
    ): LrcLibLyrics

    @GET("api/search")
    suspend fun searchLyrics(
        @Query("artist_name") artist: String,
        @Query("track_name") track: String
    ): List<LrcLibSearchResult>
}
