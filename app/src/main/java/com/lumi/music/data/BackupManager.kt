package com.lumi.music.data

import android.content.Context
import android.net.Uri
import com.lumi.music.LumiApplication
import com.lumi.music.data.db.TrackEntity
import com.lumi.music.domain.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Backs up playlists and favorites as a plain JSON file the user chooses via SAF. */
object BackupManager {

    suspend fun export(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val container = (context.applicationContext as LumiApplication).container
            val dao = container.dao
            val favorites = dao.observeFavorites().first()
            val playlists = dao.observePlaylists().first()
            val playlistTracks = playlists.map { playlist -> dao.playlistTracks(playlist.id) }

            val root = buildJsonObject {
                put("app", "Lumi Music")
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())
                putJsonArray("favorites") {
                    favorites.forEach { add(trackJson(it)) }
                }
                putJsonArray("playlists") {
                    playlists.forEachIndexed { index, playlist ->
                        val tracks = playlistTracks[index]
                        addJsonObject {
                            put("name", playlist.name)
                            put("description", playlist.description)
                            putJsonArray("tracks") {
                                tracks.forEach { add(trackJson(it)) }
                            }
                        }
                    }
                }
            }
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(root.toString().toByteArray(Charsets.UTF_8))
            } ?: error("No se pudo abrir el archivo")
            playlists.size + favorites.size
        }
    }

    suspend fun import(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val container = (context.applicationContext as LumiApplication).container
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("No se pudo leer el archivo")
            val root = kotlinx.serialization.json.Json.parseToJsonElement(text).jsonObject
            var imported = 0

            root["favorites"]?.jsonArray?.forEach { element ->
                val track = trackFromJson(element.jsonObject) ?: return@forEach
                container.dao.upsertTrack(track.copy(isFavorite = true))
                imported++
            }

            root["playlists"]?.jsonArray?.forEach { element ->
                val obj = element.jsonObject
                val name = obj["name"]?.jsonPrimitive?.content ?: return@forEach
                val playlistId = container.dao.insertPlaylist(
                    com.lumi.music.data.db.PlaylistEntity(
                        name = name,
                        description = obj["description"]?.jsonPrimitive?.contentOrNullSafe()
                    )
                )
                obj["tracks"]?.jsonArray?.forEachIndexed { index, trackElement ->
                    val track = trackFromJson(trackElement.jsonObject) ?: return@forEachIndexed
                    val existing = container.dao.trackById(track.id)
                    if (existing == null) container.dao.upsertTrack(track)
                    container.dao.addPlaylistTrack(
                        com.lumi.music.data.db.PlaylistTrackEntity(
                            playlistId = playlistId,
                            trackId = track.id,
                            position = index
                        )
                    )
                }
                imported++
            }
            imported
        }
    }

    private fun trackJson(entity: TrackEntity) = buildJsonObject {
        put("id", entity.id)
        put("title", entity.title)
        put("artist", entity.artist)
        put("album", entity.album)
        put("durationMs", entity.durationMs)
        put("artworkUri", entity.artworkUri)
        put("uri", entity.uri)
        put("source", entity.source)
        put("genre", entity.genre)
        put("artistId", entity.artistId)
        put("localPath", entity.localPath)
    }

    private fun trackFromJson(obj: kotlinx.serialization.json.JsonObject): TrackEntity? {
        val id = obj["id"]?.jsonPrimitive?.content ?: return null
        val title = obj["title"]?.jsonPrimitive?.content ?: return null
        val uri = obj["uri"]?.jsonPrimitive?.content ?: return null
        return TrackEntity(
            id = id,
            title = title,
            artist = obj["artist"]?.jsonPrimitive?.content ?: "Unknown artist",
            album = obj["album"]?.jsonPrimitive?.contentOrNullSafe(),
            durationMs = obj["durationMs"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
            artworkUri = obj["artworkUri"]?.jsonPrimitive?.contentOrNullSafe(),
            uri = uri,
            source = obj["source"]?.jsonPrimitive?.content ?: "LOCAL",
            genre = obj["genre"]?.jsonPrimitive?.contentOrNullSafe(),
            artistId = obj["artistId"]?.jsonPrimitive?.contentOrNullSafe(),
            localPath = obj["localPath"]?.jsonPrimitive?.contentOrNullSafe(),
            downloadState = "NONE"
        )
    }

    private fun kotlinx.serialization.json.JsonPrimitive.contentOrNullSafe(): String? =
        if (this is kotlinx.serialization.json.JsonNull) null else content.takeIf { it != "null" }
}
