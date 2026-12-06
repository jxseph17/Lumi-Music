package com.lumi.music.data

import android.content.Context
import android.net.Uri
import com.lumi.music.data.db.AlbumEntity
import com.lumi.music.data.db.ArtistEntity
import com.lumi.music.data.db.DownloadEntity
import com.lumi.music.data.db.HistoryEntity
import com.lumi.music.data.db.LumiDao
import com.lumi.music.data.db.PlaylistEntity
import com.lumi.music.data.db.PlaylistTrackEntity
import com.lumi.music.data.db.SearchQueryEntity
import com.lumi.music.data.db.TrackEntity
import com.lumi.music.data.db.ArtistPlayCount
import com.lumi.music.domain.Album
import com.lumi.music.domain.Artist
import com.lumi.music.domain.Lyrics
import com.lumi.music.domain.Playlist
import com.lumi.music.domain.RemotePlaylist
import com.lumi.music.domain.Track
import com.lumi.music.domain.TrackSource
import com.lumi.music.domain.toDomain
import com.lumi.music.domain.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MusicRepository(
    val context: Context,
    private val dao: LumiDao,
    val catalog: CatalogRepository,
    val scanner: LocalMusicScanner
) {
    // ---------------- library streams ----------------

    val allTracks: Flow<List<Track>> = dao.observeAllTracks().map { list -> list.map { it.toDomain() } }
    val favorites: Flow<List<Track>> = dao.observeFavorites().map { list -> list.map { it.toDomain() } }
    val offlineTracks: Flow<List<Track>> = dao.observeOfflineTracks().map { list -> list.map { it.toDomain() } }
    val localTracks: Flow<List<Track>> = dao.observeLocalTracks().map { list -> list.map { it.toDomain() } }
    val recentlyPlayed: Flow<List<Track>> = dao.observeRecentlyPlayed().map { list -> list.map { it.toDomain() } }
    val favoritesIds: Flow<Set<String>> = dao.observeFavorites().map { list -> list.map { it.id }.toSet() }
    val history = dao.observeHistory()
    val historyCount = dao.observeHistoryCount()
    val totalListenedMs = dao.observeTotalListened().map { it ?: 0L }
    val recentQueries = dao.observeRecentQueries()
    val playlists: Flow<List<Playlist>> = dao.observePlaylistsWithCount().map { list ->
        list.map { Playlist(it.id, it.name, it.description, it.coverUri, it.trackCount, it.isAuto) }
    }
    val downloads = dao.observeDownloads()
    val downloadedBytes = dao.observeDownloadedBytes().map { it ?: 0L }
    val downloadedCount = dao.observeCompletedDownloadCount()
    val followedArtists: Flow<List<Artist>> = dao.observeFollowedArtists().map { list ->
        list.map { Artist(it.id, it.name, it.imageUrl, isFollowed = true) }
    }
    val savedAlbums: Flow<List<Album>> = dao.observeSavedAlbums().map { list ->
        list.map { Album(it.id, it.title, it.artist, it.artworkUri) }
    }

    fun playlistTracks(playlistId: Long): Flow<List<Track>> =
        dao.observePlaylistTracks(playlistId).map { list -> list.map { it.toDomain() } }

    fun playlist(playlistId: Long): Flow<Playlist?> = dao.observePlaylist(playlistId).map { entity ->
        entity?.let { Playlist(it.id, it.name, it.description, it.coverUri, 0, it.isAuto) }
    }

    fun playlistCount(playlistId: Long): Flow<Int> = dao.observePlaylistCount(playlistId)

    fun topArtists(since: Long): Flow<List<ArtistPlayCount>> = dao.observeTopArtists(since)

    // ---------------- track bookkeeping ----------------

    suspend fun tracksForPlaylistOnce(playlistId: Long): List<Track> =
        dao.playlistTracks(playlistId).map { it.toDomain() }

    suspend fun track(id: String): Track? = dao.trackById(id)?.toDomain()

    suspend fun ensureTrack(track: Track, favorite: Boolean = false) {
        val existing = dao.trackById(track.id)
        dao.upsertTrack(track.copy(isFavorite = favorite || existing?.isFavorite == true).toEntity())
    }

    /** Returns the new favorite state. */
    suspend fun toggleFavorite(track: Track): Boolean {
        val existing = dao.trackById(track.id)
        return if (existing == null) {
            dao.upsertTrack(track.copy(isFavorite = true).toEntity())
            true
        } else {
            val next = !existing.isFavorite
            dao.setFavorite(track.id, next)
            next
        }
    }

    suspend fun isFavorite(id: String): Boolean = dao.trackById(id)?.isFavorite ?: false

    suspend fun markPlayed(track: Track) {
        ensureTrack(track)
        dao.markPlayed(track.id)
    }

    suspend fun recordHistory(track: Track, playedMs: Long, completed: Boolean) {
        dao.insertHistory(
            HistoryEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                artworkUri = track.artworkUri,
                playedMs = playedMs,
                completed = completed
            )
        )
        markPlayed(track)
    }

    // ---------------- playlists ----------------

    suspend fun createPlaylist(name: String, description: String? = null): Long =
        dao.insertPlaylist(PlaylistEntity(name = name, description = description))

    suspend fun renamePlaylist(id: Long, name: String) {
        dao.playlistById(id)?.let { dao.updatePlaylist(it.copy(name = name, updatedAt = System.currentTimeMillis())) }
    }

    suspend fun setPlaylistCover(id: Long, coverUri: String?) {
        dao.playlistById(id)?.let { dao.updatePlaylist(it.copy(coverUri = coverUri, updatedAt = System.currentTimeMillis())) }
    }

    suspend fun updatePlaylistDescription(id: Long, description: String?) {
        dao.playlistById(id)?.let { dao.updatePlaylist(it.copy(description = description, updatedAt = System.currentTimeMillis())) }
    }

    suspend fun deletePlaylist(id: Long) {
        dao.clearPlaylistTracks(id)
        dao.deletePlaylist(id)
    }

    suspend fun addToPlaylist(playlistId: Long, track: Track) {
        ensureTrack(track)
        val nextPosition = dao.playlistTracks(playlistId).size
        dao.addPlaylistTrack(PlaylistTrackEntity(playlistId = playlistId, trackId = track.id, position = nextPosition))
        dao.playlistById(playlistId)?.let { dao.updatePlaylist(it.copy(updatedAt = System.currentTimeMillis())) }
    }

    suspend fun addAllToPlaylist(playlistId: Long, tracks: List<Track>) {
        var position = dao.playlistTracks(playlistId).size
        val entries = tracks.map { track ->
            ensureTrack(track)
            PlaylistTrackEntity(playlistId = playlistId, trackId = track.id, position = position++)
        }
        dao.addPlaylistTracks(entries)
    }

    suspend fun removeFromPlaylist(playlistId: Long, trackId: String) {
        dao.removePlaylistTrack(playlistId, trackId)
        // compact positions so ordering stays dense
        val remaining = dao.playlistTracks(playlistId)
        dao.clearPlaylistTracks(playlistId)
        dao.addPlaylistTracks(
            remaining.mapIndexed { index, track ->
                PlaylistTrackEntity(playlistId = playlistId, trackId = track.id, position = index, addedAt = 0)
            }
        )
    }

    suspend fun reorderPlaylist(playlistId: Long, orderedIds: List<String>) {
        dao.clearPlaylistTracks(playlistId)
        dao.addPlaylistTracks(
            orderedIds.mapIndexed { index, id ->
                PlaylistTrackEntity(playlistId = playlistId, trackId = id, position = index)
            }
        )
    }

    // ---------------- search ----------------

    suspend fun saveSearchQuery(query: String) {
        if (query.isBlank()) return
        dao.insertSearchQuery(SearchQueryEntity(query = query.trim()))
    }

    suspend fun clearSearchHistory() = dao.clearSearchQueries()

    suspend fun clearAllHistory() = dao.clearHistory()

    suspend fun createPlaylistWithTrack(name: String, track: Track): Long {
        val id = createPlaylist(name)
        addToPlaylist(id, track)
        return id
    }

    suspend fun searchLocal(query: String): List<Track> = dao.searchLocal(query).map { it.toDomain() }

    // ---------------- artists / albums ----------------

    suspend fun followArtist(artist: Artist) {
        dao.followArtist(ArtistEntity(artist.id, artist.name, artist.imageUrl))
    }

    suspend fun unfollowArtist(id: String) = dao.unfollowArtist(id)

    suspend fun isFollowing(id: String): Boolean = dao.isFollowing(id) != null

    suspend fun saveAlbum(album: Album) = dao.saveAlbum(AlbumEntity(album.id, album.title, album.artist, album.artworkUri))

    suspend fun removeAlbum(id: String) = dao.removeAlbum(id)

    // ---------------- imports / downloads ----------------

    suspend fun scanLocal(): Int = scanner.scan()

    suspend fun importFiles(uris: List<Uri>): Int = scanner.import(uris).size

    suspend fun lyrics(track: Track): Lyrics? = catalog.lyrics(track)

    suspend fun downloadsOnce(): List<DownloadEntity> = dao.pendingDownloads()

    suspend fun downloadState(trackId: String): DownloadEntity? = dao.downloadById(trackId)

    /** Returns false when the track is already available offline. */
    suspend fun enqueueDownload(track: Track, wifiOnly: Boolean): Boolean {
        if (track.source == TrackSource.LOCAL || track.isDownloaded) return false
        val existing = dao.downloadById(track.id)
        if (existing?.state == "COMPLETED") return false
        dao.upsertDownload(
            DownloadEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUri = track.artworkUri,
                url = track.uri,
                source = track.source.name,
                genre = track.genre,
                durationMs = track.durationMs
            )
        )
        com.lumi.music.downloads.DownloadScheduler.enqueue(context, track.id, wifiOnly)
        return true
    }

    suspend fun deleteDownload(trackId: String) {
        com.lumi.music.downloads.DownloadService(context).delete(trackId)
    }

    suspend fun retryDownload(download: DownloadEntity, wifiOnly: Boolean) {
        dao.updateDownload(
            download.trackId, "QUEUED", 0, download.bytesDownloaded,
            download.totalBytes, null, null
        )
        com.lumi.music.downloads.DownloadScheduler.enqueue(context, download.trackId, wifiOnly)
    }

    suspend fun deleteAllDownloads() {
        dao.allDownloads().forEach { download ->
            runCatching { download.filePath?.let { java.io.File(it).delete() } }
            dao.deleteDownload(download.trackId)
            dao.trackById(download.trackId)?.let { entity ->
                if (entity.source != "LOCAL") dao.deleteTrack(download.trackId)
            }
        }
        java.io.File(context.filesDir, "downloads").listFiles()?.forEach {
            runCatching { it.delete() }
        }
    }

    suspend fun markDownloaded(track: DownloadEntity, path: String, size: Long) {
        dao.updateDownload(track.trackId, "COMPLETED", 100, size, size, path, null)
        val fileUri = Uri.fromFile(java.io.File(path)).toString()
        val existing = dao.trackById(track.trackId)
        if (existing != null) {
            dao.setDownloaded(track.trackId, "COMPLETED", path, size, fileUri)
        } else {
            dao.upsertTrack(
                TrackEntity(
                    id = track.trackId,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    durationMs = track.durationMs,
                    artworkUri = track.artworkUri,
                    uri = fileUri,
                    source = track.source,
                    genre = track.genre,
                    downloadState = "COMPLETED",
                    localPath = path,
                    sizeBytes = size
                )
            )
        }
    }
}
