package com.lumi.music.downloads

import android.content.Context
import com.lumi.music.LumiApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/** Downloads provider-authorized audio to app storage with resume + progress tracking. */
class DownloadService(private val context: Context) {

    private val container get() = (context.applicationContext as LumiApplication).container
    private val client: OkHttpClient get() = container.okHttpClient
    private val dao get() = container.dao

    suspend fun download(trackId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val download = dao.downloadById(trackId)
            ?: return@withContext Result.failure(IOException("Download no encontrada"))
        val dir = File(context.filesDir, "downloads").apply { mkdirs() }
        val target = File(dir, "${safe(trackId)}.audio")
        val partial = File(dir, "${safe(trackId)}.part")

        dao.updateDownload(trackId, "RUNNING", 0, partial.length(), download.totalBytes, null, null)

        try {
            val existing = if (partial.exists()) partial.length() else 0L
            val builder = Request.Builder()
                .url(download.url)
                .header("User-Agent", "LumiMusic/1.0 (Android)")
            if (existing > 0) builder.header("Range", "bytes=$existing-")

            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("respuesta vacía")
                val total = if (response.code == 206) {
                    body.contentLength().coerceAtLeast(0) + existing
                } else {
                    body.contentLength().coerceAtLeast(0)
                }
                if (total > MAX_BYTES) throw IOException("El archivo supera el límite de 80 MB")

                val append = response.code == 206 && partial.exists()
                if (!append) partial.delete()

                var written = if (append) existing else 0L
                var lastUpdate = 0L
                java.io.FileOutputStream(partial, append).use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (written > MAX_BYTES) throw IOException("El archivo supera el límite de 80 MB")
                            val now = System.currentTimeMillis()
                            if (now - lastUpdate > 400) {
                                lastUpdate = now
                                val progress = if (total > 0) ((written * 100) / total).toInt() else 0
                                dao.updateDownload(
                                    trackId, "RUNNING", progress.coerceIn(0, 99),
                                    written, total, null, null
                                )
                            }
                        }
                    }
                }
                if (!append && existing > 0) {
                    // server ignored the range request; start the file over
                    partial.delete()
                }
                if (target.exists()) target.delete()
                if (!partial.renameTo(target)) throw IOException("No se pudo finalizar el archivo")

                container.repository.markDownloaded(download, target.absolutePath, target.length())
                dao.updateDownload(trackId, "COMPLETED", 100, target.length(), target.length(), target.absolutePath, null)
                Result.success(Unit)
            }
        } catch (t: Throwable) {
            val message = t.message ?: "Error de descarga"
            dao.updateDownload(
                trackId, "FAILED", 0, partial.takeIf { it.exists() }?.length() ?: 0,
                download.totalBytes, null, message
            )
            Result.failure(t)
        }
    }

    /** Deletes the file, the download record and the offline library row. */
    suspend fun delete(trackId: String) = withContext(Dispatchers.IO) {
        val download = dao.downloadById(trackId)
        val dir = File(context.filesDir, "downloads")
        download?.filePath?.let { path -> runCatching { File(path).delete() } }
        File(dir, "${safe(trackId)}.part").delete()
        File(dir, "${safe(trackId)}.audio").delete()
        dao.deleteDownload(trackId)
        dao.trackById(trackId)?.let { entity ->
            if (entity.source != "LOCAL" || entity.downloadState == "COMPLETED") dao.deleteTrack(trackId)
        }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "downloads")
        dir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun safe(value: String): String = value.replace(Regex("[^A-Za-z0-9._-]"), "_")

    companion object {
        private const val MAX_BYTES = 80L * 1024 * 1024
    }
}
