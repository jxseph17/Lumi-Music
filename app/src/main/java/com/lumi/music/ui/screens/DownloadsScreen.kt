package com.lumi.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lumi.music.AppContainer
import com.lumi.music.data.LumiSettings
import com.lumi.music.ui.components.EmptyState
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.formatBytes
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(navController: NavHostController, container: AppContainer) {
    val downloads by container.repository.downloads.collectAsStateWithLifecycle(initialValue = emptyList())
    val downloadedBytes by container.repository.downloadedBytes.collectAsStateWithLifecycle(initialValue = 0L)
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Text("Descargas", style = MaterialTheme.typography.titleLarge)
            }
        }
        item {
            GlassCard(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Almacenamiento usado", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${downloads.count { it.state == "COMPLETED" }} canciones · ${formatBytes(downloadedBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            scope.launch { container.repository.deleteAllDownloads() }
                        }) { Text("Borrar todo") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Descargar solo con Wi-Fi", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Las descargas en curso esperan a una red no medida",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.wifiOnlyDownloads,
                            onCheckedChange = { scope.launch { container.settingsStore.setWifiOnlyDownloads(it) } }
                        )
                    }
                }
            }
        }

        if (downloads.isEmpty()) {
            item {
                EmptyState(
                    title = "Sin descargas",
                    message = "Descarga una canción desde el reproductor o desde el menú de cualquier canción del catálogo.",
                    actionLabel = "Explorar música",
                    onAction = { navController.navigate(com.lumi.music.ui.Routes.search()) }
                )
            }
        }

        items(downloads) { download ->
            Column(Modifier.padding(vertical = 2.dp)) {
                DownloadRow(
                    download = download,
                    onDelete = { scope.launch { container.repository.deleteDownload(download.trackId) } }
                )
                Row(
                    Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (download.state == "FAILED") {
                        TextButton(onClick = {
                            scope.launch {
                                container.repository.retryDownload(
                                    download,
                                    settings.wifiOnlyDownloads && !settings.mobileDataDownloads
                                )
                            }
                        }) { Text("Reintentar") }
                    }
                    if (download.state == "COMPLETED") {
                        TextButton(onClick = {
                            com.lumi.music.playback.PlayerConnection.playQueue(
                                listOf(
                                    com.lumi.music.domain.Track(
                                        id = download.trackId,
                                        title = download.title,
                                        artist = download.artist,
                                        album = download.album,
                                        durationMs = download.durationMs,
                                        artworkUri = download.artworkUri,
                                        uri = download.filePath ?: download.url,
                                        source = runCatching { com.lumi.music.domain.TrackSource.valueOf(download.source) }
                                            .getOrDefault(com.lumi.music.domain.TrackSource.LOCAL),
                                        localPath = download.filePath
                                    )
                                ),
                                0
                            )
                            navController.navigate(com.lumi.music.ui.Routes.PLAYER)
                        }) { Text("Reproducir") }
                    }
                }
            }
        }
    }
}
