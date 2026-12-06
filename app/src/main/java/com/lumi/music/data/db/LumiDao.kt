package com.lumi.music.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LumiDao {

    // ---------------- Tracks ----------------

    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE downloadState = 'COMPLETED' OR source = 'LOCAL' ORDER BY addedAt DESC")
    fun observeOfflineTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' ORDER BY title COLLATE NOCASE ASC")
    fun observeLocalTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun trackById(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE id = :id")
    fun observeTrack(id: String): Flow<TrackEntity?>

    @Query("SELECT id FROM tracks WHERE isFavorite = 1")
    suspend fun favoriteIds(): List<String>

    @Query("SELECT * FROM tracks WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int = 20): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Update
    suspend fun updateTrack(track: TrackEntity)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :at WHERE id = :id")
    suspend fun markPlayed(id: String, at: Long = System.currentTimeMillis())

    @Query("UPDATE tracks SET downloadState = :state, localPath = :path, sizeBytes = :size, uri = :uri WHERE id = :id")
    suspend fun setDownloaded(id: String, state: String, path: String?, size: Long?, uri: String)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: String)

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun trackCount(): Int

    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :q || '%' OR artist LIKE '%' || :q || '%' OR album LIKE '%' || :q || '%' ORDER BY title")
    suspend fun searchLocal(q: String): List<TrackEntity>

    // ---------------- Playlists ----------------

    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT p.*, (SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlistId = p.id) AS trackCount FROM playlists p ORDER BY p.updatedAt DESC")
    fun observePlaylistsWithCount(): Flow<List<PlaylistWithCount>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun playlistById(id: Long): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE isAuto = 1")
    suspend fun autoPlaylists(): List<PlaylistEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPlaylistTrack(item: PlaylistTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPlaylistTracks(items: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removePlaylistTrack(playlistId: Long, trackId: String)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observePlaylistEntries(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT t.* FROM tracks t INNER JOIN playlist_tracks p ON t.id = p.trackId WHERE p.playlistId = :playlistId ORDER BY p.position ASC")
    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>>

    @Query("SELECT t.* FROM tracks t INNER JOIN playlist_tracks p ON t.id = p.trackId WHERE p.playlistId = :playlistId ORDER BY p.position ASC")
    suspend fun playlistTracks(playlistId: Long): List<TrackEntity>

    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :playlistId")
    fun observePlaylistCount(playlistId: Long): Flow<Int>

    // ---------------- History ----------------

    @Query("SELECT * FROM history ORDER BY playedAt DESC LIMIT :limit")
    fun observeHistory(limit: Int = 200): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("SELECT COUNT(*) FROM history")
    fun observeHistoryCount(): Flow<Int>

    @Query("SELECT SUM(playedMs) FROM history")
    fun observeTotalListened(): Flow<Long?>

    @Query("SELECT artist, COUNT(*) as plays FROM history WHERE playedAt > :since GROUP BY artist ORDER BY plays DESC LIMIT 10")
    fun observeTopArtists(since: Long): Flow<List<ArtistPlayCount>>

    // ---------------- Search queries ----------------

    @Query("SELECT * FROM search_queries ORDER BY lastUsedAt DESC LIMIT 12")
    fun observeRecentQueries(): Flow<List<SearchQueryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchQuery(query: SearchQueryEntity)

    @Query("DELETE FROM search_queries")
    suspend fun clearSearchQueries()

    // ---------------- Artists / albums ----------------

    @Query("SELECT * FROM followed_artists ORDER BY name COLLATE NOCASE")
    fun observeFollowedArtists(): Flow<List<ArtistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun followArtist(artist: ArtistEntity)

    @Query("DELETE FROM followed_artists WHERE id = :id")
    suspend fun unfollowArtist(id: String)

    @Query("SELECT * FROM followed_artists WHERE id = :id")
    suspend fun isFollowing(id: String): ArtistEntity?

    @Query("SELECT * FROM saved_albums ORDER BY savedAt DESC")
    fun observeSavedAlbums(): Flow<List<AlbumEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAlbum(album: AlbumEntity)

    @Query("DELETE FROM saved_albums WHERE id = :id")
    suspend fun removeAlbum(id: String)

    // ---------------- Downloads ----------------

    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE trackId = :trackId")
    suspend fun downloadById(trackId: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE state = 'QUEUED' OR state = 'RUNNING' OR state = 'FAILED'")
    suspend fun pendingDownloads(): List<DownloadEntity>

    @Query("SELECT * FROM downloads")
    suspend fun allDownloads(): List<DownloadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("UPDATE downloads SET state = :state, progress = :progress, bytesDownloaded = :bytes, totalBytes = :total, filePath = :path, error = :error WHERE trackId = :trackId")
    suspend fun updateDownload(trackId: String, state: String, progress: Int, bytes: Long, total: Long, path: String?, error: String?)

    @Query("DELETE FROM downloads WHERE trackId = :trackId")
    suspend fun deleteDownload(trackId: String)

    @Query("SELECT COUNT(*) FROM downloads WHERE state = 'COMPLETED'")
    fun observeCompletedDownloadCount(): Flow<Int>

    @Query("SELECT SUM(totalBytes) FROM downloads WHERE state = 'COMPLETED'")
    fun observeDownloadedBytes(): Flow<Long?>
}

data class ArtistPlayCount(val artist: String, val plays: Int)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val description: String?,
    val coverUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isAuto: Boolean,
    val autoRule: String?,
    val trackCount: Int
)
