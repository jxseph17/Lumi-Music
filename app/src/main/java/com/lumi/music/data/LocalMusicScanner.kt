package com.lumi.music.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.lumi.music.data.db.LumiDao
import com.lumi.music.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Reads real audio off the device through MediaStore and imports files chosen with the
 * system file picker (SAF) into app-owned storage so they stay playable offline.
 */
class LocalMusicScanner(private val context: Context, private val dao: LumiDao) {

    suspend fun scan(): Int = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.GENRE
        )
        val found = mutableListOf<TrackEntity>()
        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val genreCol = cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val albumId = cursor.getLong(albumIdCol)
                    val albumArt = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"), albumId
                    )
                    found += TrackEntity(
                        id = "local:$id",
                        title = cursor.getString(titleCol) ?: "Unknown track",
                        artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown artist",
                        album = cursor.getString(albumCol)?.takeIf { it != "<unknown>" },
                        durationMs = cursor.getLong(durationCol),
                        artworkUri = albumArt.toString(),
                        uri = contentUri.toString(),
                        source = "LOCAL",
                        genre = if (genreCol >= 0) cursor.getString(genreCol) else null,
                        downloadState = "COMPLETED"
                    )
                }
            }
        }
        if (found.isNotEmpty()) dao.upsertTracks(found)
        found.size
    }

    /** Copies picked documents into app storage, tagging them with real embedded metadata. */
    suspend fun import(uris: List<Uri>): List<TrackEntity> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "music").apply { mkdirs() }
        val artDir = File(context.filesDir, "artwork").apply { mkdirs() }
        val imported = mutableListOf<TrackEntity>()

        for (uri in uris) {
            runCatching {
                val name = displayName(uri) ?: "audio_${System.currentTimeMillis()}"
                val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val dest = File(dir, if (safeName.contains('.')) safeName else "$safeName.mp3")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: return@runCatching

                val retriever = MediaMetadataRetriever()
                var title = dest.nameWithoutExtension
                var artist = "Unknown artist"
                var album: String? = null
                var duration = 0L
                var genre: String? = null
                var artworkPath: String? = null
                runCatching {
                    retriever.setDataSource(dest.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.let { title = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.let { artist = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.let { album = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.let { genre = it }
                    duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    val picture = retriever.embeddedPicture
                    if (picture != null) {
                        val artFile = File(artDir, "${dest.nameWithoutExtension}_${picture.size}.jpg")
                        artFile.writeBytes(picture)
                        artworkPath = artFile.toURI().toString()
                    }
                }
                retriever.release()

                val track = TrackEntity(
                    id = "file:${dest.absolutePath}",
                    title = title,
                    artist = artist.ifBlank { "Unknown artist" },
                    album = album,
                    durationMs = duration,
                    artworkUri = artworkPath,
                    uri = Uri.fromFile(dest).toString(),
                    source = "LOCAL",
                    genre = genre,
                    downloadState = "COMPLETED",
                    localPath = dest.absolutePath,
                    sizeBytes = dest.length()
                )
                dao.upsertTrack(track)
                imported += track
            }
        }
        imported
    }

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()
}
