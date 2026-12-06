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
