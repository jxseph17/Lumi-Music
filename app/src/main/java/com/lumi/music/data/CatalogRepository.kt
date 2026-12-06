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
import com.lumi.music.network.DeezerApi
import com.lumi.music.network.DeezerSearchResponse
import com.lumi.music.network.DeezerTrackDto
import com.lumi.music.network.JamendoApi
import com.lumi.music.network.LyricsApi
import com.lumi.music.network.SpotifyApi
import com.lumi.music.network.SpotifySearchResponse
import com.lumi.music.network.SpotifyTokenApi
import com.lumi.music.network.SpotifyTokenResponse
import com.lumi.music.network.ArchiveApi
import com.lumi.music.network.ArchiveDoc
import com.lumi.music.network.ArchiveMetadata
import com.lumi.music.network.FmaApi
import com.lumi.music.network.FmaResponse
import com.lumi.music.network.FmaTrackDto
import com.lumi.music.network.RadioBrowserApi
import com.lumi.music.network.RadioStationDto
import com.lumi.music.network.SoundCloudApi
import com.lumi.music.network.SoundCloudSearchResponse
import com.lumi.music.network.SoundCloudTrackDto
import com.lumi.music.network.SpotifyTrackDto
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
    private val deezer: DeezerApi = retrofit("https://api.deezer.com/").create(DeezerApi::class.java)
    private val spotifyTokenApi: SpotifyTokenApi = retrofit("https://accounts.spotify.com/").create(SpotifyTokenApi::class.java)
    private val spotifyClient: OkHttpClient = client.newBuilder().addInterceptor { chain ->
        val token = spotifyAccessToken
        val req = if (token.isNullOrBlank()) chain.request() else chain.request().newBuilder()
            .header("Authorization", "Bearer $token").build()
        chain.proceed(req)
    }.build()
    private val spotify: SpotifyApi = Retrofit.Builder()
        .baseUrl("https://api.spotify.com/")
        .client(spotifyClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build().create(SpotifyApi::class.java)
    private val soundcloud: SoundCloudApi = retrofit("https://api-v2.soundcloud.com/").create(SoundCloudApi::class.java)
    private val archive: ArchiveApi = retrofit("https://archive.org/").create(ArchiveApi::class.java)
    private val fma: FmaApi = retrofit("https://freemusicarchive.org/api/").create(FmaApi::class.java)
    private val radio: RadioBrowserApi = retrofit("https://de1.api.radio-browser.info/").create(RadioBrowserApi::class.java)
    private val lyricsApi: LyricsApi = retrofit("https://lrclib.net/").create(LyricsApi::class.java)

    // Spotify client-credentials token cache
    private var spotifyAccessToken: String? = null
    private var spotifyTokenExpiresAt: Long = 0L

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

    // ------------------------------------------------------------------ Deezer (comercial, previews 30s, sin clave)

    suspend fun deezerSearch(query: String): List<Track> = runCatching {
        deezer.search(query = query, limit = 30).data.mapNotNull { it.toTrack() }
    }.getOrElse { emptyList() }

    suspend fun deezerTrending(): List<Track> = runCatching {
        deezer.chart(limit = 30).data.mapNotNull { it.toTrack() }
    }.getOrElse { emptyList() }

    private fun DeezerTrackDto.toTrack(): Track? {
        val previewUrl = preview ?: return null
        val artistName = artist?.name?.ifBlank { "Unknown artist" } ?: "Unknown artist"
        val artwork = artist?.pictureBig ?: artist?.pictureMedium ?: artist?.picture
            ?: album?.coverBig ?: album?.coverMedium ?: album?.cover
        return Track(
            id = "deezer:$id",
            title = title.ifBlank { "Untitled" },
            artist = artistName,
            album = album?.title,
            durationMs = duration * 1000L,
            artworkUri = artwork,
            uri = previewUrl,
            source = TrackSource.DEEZER,
            genre = null
        )
    }

    // ------------------------------------------------------------------ Spotify (opcional, requiere client_id + client_secret)

    suspend fun spotifyEnabled(): Boolean {
        val s = settingsStore.current()
        return s.spotifyClientId.isNotBlank() && s.spotifyClientSecret.isNotBlank()
    }

    private suspend fun spotifyAccessToken(): String? {
        val now = System.currentTimeMillis()
        spotifyAccessToken?.let { if (now < spotifyTokenExpiresAt) return it }
        val s = settingsStore.current()
        if (s.spotifyClientId.isBlank() || s.spotifyClientSecret.isBlank()) return null
        return runCatching {
            val basic = android.util.Base64.encodeToString(
                "${s.spotifyClientId}:${s.spotifyClientSecret}".toByteArray(),
                android.util.Base64.NO_WRAP
            )
            // Retrofit needs a custom call; use okhttp directly
            val req = okhttp3.Request.Builder()
                .url("https://accounts.spotify.com/api/token")
                .header("Authorization", "Basic $basic")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .post(okhttp3.FormBody.Builder().add("grant_type", "client_credentials").build())
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val parsed = json.decodeFromString<SpotifyTokenResponse>(body)
                spotifyAccessToken = parsed.accessToken
                spotifyTokenExpiresAt = now + (parsed.expiresIn - 60) * 1000L
                parsed.accessToken
            }
        }.getOrNull()
    }

    suspend fun spotifySearch(query: String): List<Track> {
        val token = spotifyAccessToken() ?: return emptyList()
        return runCatching {
            spotify.search(query = query, limit = 30).tracks?.items?.mapNotNull { it.toTrack() } ?: emptyList()
        }.getOrElse { emptyList() }
    }

    private fun SpotifyTrackDto.toTrack(): Track? {
        val previewUrl = previewUrl ?: return null
        val artistName = artists.firstOrNull()?.name?.ifBlank { "Unknown artist" } ?: "Unknown artist"
        val artwork = album?.images?.firstOrNull()?.url
        return Track(
            id = "spotify:$id",
            title = name.ifBlank { "Untitled" },
            artist = artistName,
            album = album?.name,
            durationMs = durationMs.toLong(),
            artworkUri = artwork,
            uri = previewUrl,
            source = TrackSource.SPOTIFY,
            genre = null
        )
    }

    // ------------------------------------------------------------------ SoundCloud (opcional, client_id)

    suspend fun soundcloudEnabled(): Boolean = settingsStore.current().soundcloudClientId.isNotBlank()

    suspend fun soundcloudSearch(query: String): List<Track> {
        val clientId = settingsStore.current().soundcloudClientId
        if (clientId.isBlank()) return emptyList()
        return runCatching {
            soundcloud.search(query = query, clientId = clientId, limit = 30).collection.mapNotNull { it.toTrack(clientId) }
        }.getOrElse { emptyList() }
    }

    private fun SoundCloudTrackDto.toTrack(clientId: String): Track? {
        val streamUrl = media?.transcodings?.firstOrNull { it.format?.protocol == "progressive" }?.url
            ?: media?.transcodings?.firstOrNull()?.url
            ?: return null
        val resolved = "$streamUrl?client_id=$clientId"
        val art = artwork_url?.replace("large", "t500x500")
        return Track(
            id = "soundcloud:$id",
            title = title.ifBlank { "Untitled" },
            artist = user?.username?.ifBlank { "Unknown artist" } ?: "Unknown artist",
            album = null,
            durationMs = duration.toLong(),
            artworkUri = art,
            uri = resolved,
            source = TrackSource.SOUNDCLOUD,
            genre = null
        )
    }

    // ------------------------------------------------------------------ Internet Archive (dominio público / CC, sin clave)

    suspend fun archiveSearch(query: String): List<Track> = runCatching {
        val docs = archive.search(q = "mediatype:audio AND ($query)", rows = 20).response?.docs ?: emptyList()
        docs.mapNotNull { doc -> archiveTrack(doc) }
    }.getOrElse { emptyList() }

    private suspend fun archiveTrack(doc: ArchiveDoc): Track? {
        return runCatching {
            val meta = archive.metadata(doc.identifier)
            val audioFile = meta.files.firstOrNull { f ->
                val n = f.name.lowercase()
                n.endsWith(".mp3") || n.endsWith(".ogg") || n.endsWith(".flac") || n.endsWith(".m4a")
            } ?: return null
            val title = meta.metadata?.title ?: doc.title ?: audioFile.name
            val artist = meta.metadata?.creator ?: doc.creator ?: "Internet Archive"
            Track(
                id = "archive:${doc.identifier}/${audioFile.name}",
                title = title,
                artist = artist,
                album = null,
                durationMs = 0L,
                artworkUri = "https://archive.org/services/img/${doc.identifier}",
                uri = "https://archive.org/download/${doc.identifier}/${audioFile.name}",
                source = TrackSource.ARCHIVE,
                genre = null
            )
        }.getOrNull()
    }

    suspend fun archiveTrending(): List<Track> = runCatching {
        val docs = archive.search(q = "mediatype:audio", rows = 20).response?.docs ?: emptyList()
        docs.mapNotNull { archiveTrack(it) }
    }.getOrElse { emptyList() }

    // ------------------------------------------------------------------ Free Music Archive (CC, requiere api_key gratuita)

    suspend fun fmaEnabled(): Boolean = settingsStore.current().fmaApiKey.isNotBlank()

    suspend fun fmaSearch(query: String): List<Track> {
        val key = settingsStore.current().fmaApiKey
        if (key.isBlank()) return emptyList()
        return runCatching {
            fma.search(apiKey = key, title = query, limit = 30).dataset.mapNotNull { it.toTrack() }
        }.getOrElse { emptyList() }
    }

    private fun FmaTrackDto.toTrack(): Track? {
        val url = trackFile ?: track_url ?: return null
        return Track(
            id = "fma:$track_id",
            title = track_title.ifBlank { "Untitled" },
            artist = artist_name.ifBlank { "Unknown artist" },
            album = album_title,
            durationMs = parseDuration(track_duration),
            artworkUri = track_image_file,
            uri = url,
            source = TrackSource.FREEMUSIC,
            genre = null
        )
    }

    private fun parseDuration(s: String?): Long {
        if (s.isNullOrBlank()) return 0L
        val parts = s.split(":")
        return try {
            when (parts.size) {
                3 -> (parts[0].toLong() * 3600 + parts[1].toLong() * 60 + parts[2].toLong()) * 1000
                2 -> (parts[0].toLong() * 60 + parts[1].toLong()) * 1000
                else -> s.toLongOrNull()?.times(1000) ?: 0L
            }
        } catch (e: Exception) { 0L }
    }

    // ------------------------------------------------------------------ Radio Browser (emisoras en vivo, sin clave)

    suspend fun radioTop(): List<Track> = runCatching {
        radio.top().mapNotNull { it.toTrack() }
    }.getOrElse { emptyList() }

    suspend fun radioSearch(query: String): List<Track> = runCatching {
        radio.byName(query).mapNotNull { it.toTrack() }
    }.getOrElse { emptyList() }

    private fun RadioStationDto.toTrack(): Track? {
        val stream = url_resolved?.ifBlank { null } ?: url.ifBlank { null } ?: return null
        return Track(
            id = "radio:$stationuuid",
            title = name.ifBlank { "Radio" },
            artist = country?.let { "Radio · $it" } ?: "Radio",
            album = null,
            durationMs = 0L,
            artworkUri = favicon?.ifBlank { null },
            uri = stream,
            source = TrackSource.RADIO,
            genre = tags
        )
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
