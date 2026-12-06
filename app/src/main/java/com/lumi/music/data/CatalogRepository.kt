package com.lumi.music.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.lumi.music.domain.Album
import com.lumi.music.domain.Artist
import com.lumi.music.domain.Lyrics
import com.lumi.music.domain.RemotePlaylist
import com.lumi.music.domain.Track
import com.lumi.music.domain.TrackSource
import com.lumi.music.network.AudiusApi
import com.lumi.music.network.AudiusPlaylistDto
import com.lumi.music.network.AudiusTrackDto
import com.lumi.music.network.AudiusUser
import com.lumi.music.network.JamendoApi
import com.lumi.music.network.LyricsApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Read-only access to authorized catalogs.
 *
 * - Audius: public streaming API, no key required, artists publish their own audio.
 * - Jamendo: free/CC catalog, requires a free client id from devportal.jamendo.com (optional).
 * - LRCLIB: open lyrics database used for synced lyrics when a match exists.
 *
 * No audio is extracted from YouTube or Spotify. Providers only hand back URLs the
 * catalog itself publishes for public streaming.
 */
class CatalogRepository(private val settingsStore: SettingsStore) {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "LumiMusic/1.0 (Android)")
                    .build()
            )
        }
        .build()

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val audius: AudiusApi = retrofit("https://api.audius.co/").create(AudiusApi::class.java)
    private val jamendo: JamendoApi = retrofit("https://api.jamendo.com/").create(JamendoApi::class.java)
    private val lyricsApi: LyricsApi = retrofit("https://lrclib.net/").create(LyricsApi::class.java)

    // ------------------------------------------------------------------ Audius

    suspend fun trending(genre: String? = null, limit: Int = 25): List<Track> = runCatching {
        audius.trending(limit = limit, genre = genre).data.map { it.toTrack() }
    }.getOrElse { emptyList() }

    suspend fun searchTracks(query: String): List<Track> = runCatching {
        audius.searchTracks(query = query).data.map { it.toTrack() }
    }.getOrElse { emptyList() }

    suspend fun searchArtists(query: String): List<Artist> = runCatching {
        audius.searchUsers(query = query).data.map { it.toArtist() }
    }.getOrElse { emptyList() }

    suspend fun searchPlaylists(query: String): List<RemotePlaylist> = runCatching {
        audius.searchPlaylists(query = query).data.map { it.toRemotePlaylist() }
    }.getOrElse { emptyList() }

    suspend fun trendingPlaylists(): List<RemotePlaylist> = runCatching {
        audius.trendingPlaylists().data.map { it.toRemotePlaylist() }
    }.getOrElse { emptyList() }

    suspend fun artist(id: String): Artist? = runCatching {
        audius.user(id).data?.toArtist()
    }.getOrNull()

    suspend fun artistTracks(id: String): List<Track> = runCatching {
        audius.userTracks(id).data.map { it.toTrack() }
    }.getOrElse { emptyList() }

    suspend fun playlist(id: String): RemotePlaylist? = runCatching {
        audius.playlist(id).data?.toRemotePlaylist()
    }.getOrNull()

    suspend fun playlistTracks(id: String): List<Track> = runCatching {
        audius.playlistTracks(id).data.map { it.toTrack() }
    }.getOrElse { emptyList() }

    /** Radio: tracks that share the seed artist's sound. */
    suspend fun radioFor(track: Track): List<Track> = runCatching {
        val sameArtist = searchTracks(track.artist).filter { it.id != track.id }
        val genreSeed = sameArtist.firstOrNull()?.genre ?: track.genre
        val more = if (genreSeed != null) searchTracks(genreSeed) else emptyList()
        (listOf(track) + sameArtist + more).distinctBy { it.id }.take(30)
    }.getOrElse { listOf(track) }

    suspend fun moodTracks(mood: String): List<Track> = searchTracks(mood).ifEmpty { trending(limit = 20) }

    /** Audius publishes album records as playlists; expose them as albums for browsing. */
    suspend fun albums(query: String): List<Album> = searchPlaylists(query).map {
        Album(id = it.id, title = it.name, artist = it.artistName ?: "", artworkUri = it.artworkUri)
    }

    // ------------------------------------------------------------------ Jamendo

    suspend fun jamendoEnabled(): Boolean = settingsStore.current().jamendoClientId.isNotBlank()

    suspend fun jamendoSearch(query: String): List<Track> {
        val current = settingsStore.current()
        val clientId = current.jamendoClientId
        if (clientId.isBlank()) return emptyList()
        val format = if (current.audioQuality == "data") "mp31" else "mp32"
        return runCatching {
            jamendo.tracks(clientId = clientId, search = query, audioFormat = format).results.mapNotNull { dto ->
                val audio = dto.audio ?: return@mapNotNull null
                Track(
                    id = "jamendo:${dto.id}",
                    title = dto.name.ifBlank { "Untitled" },
                    artist = dto.artistName.ifBlank { "Unknown artist" },
                    album = dto.albumName,
                    durationMs = dto.duration * 1000L,
                    artworkUri = dto.image,
                    uri = audio,
                    source = TrackSource.JAMENDO,
                    genre = dto.musicInfo?.tags?.genres?.firstOrNull()
                )
            }
        }.getOrElse { emptyList() }
    }

    suspend fun jamendoTrending(): List<Track> {
        val current = settingsStore.current()
        val clientId = current.jamendoClientId
        if (clientId.isBlank()) return emptyList()
        val format = if (current.audioQuality == "data") "mp31" else "mp32"
        return runCatching {
            jamendo.tracks(clientId = clientId, limit = 25, audioFormat = format).results.mapNotNull { dto ->
                val audio = dto.audio ?: return@mapNotNull null
                Track(
                    id = "jamendo:${dto.id}",
                    title = dto.name.ifBlank { "Untitled" },
                    artist = dto.artistName.ifBlank { "Unknown artist" },
                    album = dto.albumName,
                    durationMs = dto.duration * 1000L,
                    artworkUri = dto.image,
                    uri = audio,
                    source = TrackSource.JAMENDO,
                    genre = dto.musicInfo?.tags?.genres?.firstOrNull()
                )
            }
        }.getOrElse { emptyList() }
    }

    // ------------------------------------------------------------------ Lyrics

    private val lyricsCache = mutableMapOf<String, Lyrics?>()

    suspend fun lyrics(track: Track): Lyrics? {
        val key = "${track.artist}|${track.title}|${track.durationMs}"
        if (lyricsCache.containsKey(key)) return lyricsCache[key]
        val result = runCatching {
            val direct = lyricsApi.getLyrics(
                artist = track.artist,
                track = track.title,
                durationSeconds = track.durationMs / 1000
            )
            Lyrics(plain = direct.plainLyrics, synced = direct.syncedLyrics, source = "LRCLIB")
        }.getOrElse {
            runCatching {
                val matches = lyricsApi.searchLyrics(artist = track.artist, track = track.title)
                val best = matches.firstOrNull { it.syncedLyrics != null } ?: matches.firstOrNull()
                best?.let {
                    Lyrics(plain = it.plainLyrics, synced = it.syncedLyrics, source = "LRCLIB")
                }
            }.getOrNull()
        }
        lyricsCache[key] = result
        return result
    }

    // ------------------------------------------------------------------ mapping

    private fun AudiusTrackDto.toTrack(): Track {
        val stream = "https://api.audius.co/v1/tracks/$id/stream?app_name=LumiMusic"
        return Track(
            id = "audius:$id",
            title = title.ifBlank { "Untitled" },
            artist = user?.name?.ifBlank { user.handle } ?: "Audius artist",
            album = null,
            durationMs = duration * 1000L,
            artworkUri = stableArtwork(artwork?.medium ?: artwork?.large ?: artwork?.small),
            uri = stream,
            source = TrackSource.AUDIUS,
            genre = genre,
            artistId = user?.id
        )
    }

    private fun AudiusUser.toArtist(): Artist = Artist(
        id = id,
        name = name.ifBlank { handle },
        imageUrl = stableArtwork(profile_picture?.medium ?: profile_picture?.small),
        bio = bio,
        followerCount = followerCount,
        trackCount = trackCount
    )

    private fun AudiusPlaylistDto.toRemotePlaylist(): RemotePlaylist = RemotePlaylist(
        id = id,
        name = displayName,
        description = description,
        artworkUri = stableArtwork(artwork?.medium ?: artwork?.small),
        artistName = user?.name,
        trackCount = trackCount
    )

    /**
     * Audius artwork URLs point at whichever creator node answered the API call; some of
     * those hosts are unreachable. Rebuild the URL against the stable public gateway.
     */
    private fun stableArtwork(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val cid = Regex("/content/([^/]+)/").find(url)?.groupValues?.getOrNull(1)
        return if (cid != null) "https://creatornode.audius.co/content/$cid/480x480.jpg" else url
    }
}
