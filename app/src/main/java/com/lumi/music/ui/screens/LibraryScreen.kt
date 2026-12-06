package com.lumi.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import com.lumi.music.AppContainer
import com.lumi.music.data.db.DownloadEntity
import com.lumi.music.domain.Playlist
import com.lumi.music.domain.Track
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.AddToPlaylistDialog
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.EmptyState
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.SectionHeader
import com.lumi.music.ui.components.TextInputDialog
import com.lumi.music.ui.components.TrackActions
import com.lumi.music.ui.components.TrackRow
import com.lumi.music.ui.components.formatBytes
import com.lumi.music.ui.components.formatDuration
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TrackSort(val label: String) {
    RECENT("Fecha de incorporación"),
    TITLE("Nombre"),
    ARTIST("Artista"),
    ALBUM("Álbum")
}

class LibraryViewModel(private val repository: com.lumi.music.data.MusicRepository) : ViewModel() {
    val tracks = repository.allTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val favorites = repository.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val playlists = repository.playlists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val downloads = repository.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val artists = repository.followedArtists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val history = repository.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val downloadedBytes = repository.downloadedBytes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    var sort by mutableStateOf(TrackSort.RECENT)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun updateSort(value: TrackSort) { sort = value }

    fun sorted(list: List<Track>): List<Track> = when (sort) {
        TrackSort.RECENT -> list.sortedByDescending { it.addedAt }
        TrackSort.TITLE -> list.sortedBy { it.title.lowercase(Locale.getDefault()) }
        TrackSort.ARTIST -> list.sortedBy { it.artist.lowercase(Locale.getDefault()) }
        TrackSort.ALBUM -> list.sortedBy { (it.album ?: "").lowercase(Locale.getDefault()) }
    }

    fun toggleFavorite(track: Track) = viewModelScope.launch {
        repository.toggleFavorite(track)
    }

    fun createPlaylist(name: String) = viewModelScope.launch {
        repository.createPlaylist(name)
        message = "Lista \"$name\" creada"
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch {
        repository.deletePlaylist(id)
        message = "Lista eliminada"
    }

    fun addToPlaylist(playlistId: Long, track: Track) = viewModelScope.launch {
        repository.addToPlaylist(playlistId, track)
        message = "Añadido a la lista"
    }

    fun download(track: Track, wifiOnly: Boolean, context: android.content.Context) = viewModelScope.launch {
        message = if (repository.enqueueDownload(track, wifiOnly)) {
            "Descarga en cola"
        } else {
            "Esta canción ya está disponible sin conexión"
        }
    }

    fun deleteDownload(trackId: String) = viewModelScope.launch {
        repository.deleteDownload(trackId)
    }

    fun createPlaylistWithTrack(name: String, track: Track) = viewModelScope.launch {
        repository.createPlaylistWithTrack(name, track)
        message = "Guardado en \"$name\""
    }

    fun scanLocal(context: android.content.Context) = viewModelScope.launch {
        val count = repository.scanLocal()
        message = if (count > 0) "$count canciones encontradas" else "No se encontró música nueva"
    }

    fun importFiles(uris: List<Uri>) = viewModelScope.launch {
        val count = repository.importFiles(uris)
        message = if (count > 0) "$count archivos importados" else "No se pudo importar"
    }

    fun clearHistory() = viewModelScope.launch {
        repository.clearAllHistory()
        message = "Historial borrado"
    }

    fun consumeMessage() { message = null }

    fun share(track: Track, context: android.content.Context) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}\n${track.playableUri}")
        }
        context.startActivity(Intent.createChooser(intent, "Compartir canción"))
    }

    fun playHistory(trackId: String) = viewModelScope.launch {
        repository.track(trackId)?.let { PlayerConnection.playQueue(listOf(it), 0) }
    }
}

@Composable
fun LibraryScreen(navController: NavHostController, container: AppContainer) {
    val viewModel: LibraryViewModel = viewModel(
        factory = viewModelFactory { initializer { LibraryViewModel(container.repository) } }
    )
    val context = LocalContext.current
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloadedBytes by viewModel.downloadedBytes.collectAsStateWithLifecycle()
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(
        initialValue = com.lumi.music.data.LumiSettings()
    )

    var tab by remember { mutableStateOf(0) }
    var sortMenu by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var addTrack by remember { mutableStateOf<Track?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }

    val tabs = listOf("Canciones", "Favoritos", "Listas", "Descargas", "Artistas", "Historial")
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) viewModel.importFiles(uris) }

    val message = viewModel.message
    if (message != null) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        viewModel.consumeMessage()
    }
    if (showCreate) {
        TextInputDialog(
            title = "Nueva lista",
            label = "Nombre de la lista",
            onDismiss = { showCreate = false },
            onConfirm = { name -> viewModel.createPlaylist(name); showCreate = false }
        )
    }
    addTrack?.let { track ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { addTrack = null },
            onPick = { id -> viewModel.addToPlaylist(id, track); addTrack = null },
            onCreate = { name -> viewModel.createPlaylistWithTrack(name, track) }
        )
    }
    playlistToDelete?.let { playlist ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("Eliminar lista") },
            text = { Text("¿Eliminar \"${playlist.name}\"? Las canciones seguirán en tu biblioteca.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    viewModel.deletePlaylist(playlist.id)
                    playlistToDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { playlistToDelete = null }) { Text("Cancelar") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Biblioteca", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { navController.navigate(Routes.STATS) }) {
                        Icon(Icons.Rounded.BarChart, contentDescription = "Estadísticas")
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Importar archivos")
                    }
                    IconButton(onClick = { viewModel.scanLocal(context) }) {
                        Icon(Icons.Rounded.Sync, contentDescription = "Escanear música local")
                    }
                    IconButton(onClick = { showCreate = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Crear lista")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs) { label ->
                        val index = tabs.indexOf(label)
                        Box(
                            Modifier
                                .background(
                                    if (tab == index) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.07f),
                                    CircleShape
                                )
                                .clickable { tab = index }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (tab == index) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        when (tab) {
            0, 1 -> {
                val list = viewModel.sorted(if (tab == 0) tracks else favorites)
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${list.size} canciones · ${viewModel.sort.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            IconButton(onClick = { sortMenu = true }) {
                                Icon(Icons.Rounded.Sort, contentDescription = "Ordenar")
                            }
                            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                TrackSort.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = { viewModel.updateSort(option); sortMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }
                if (list.isEmpty()) {
                    item {
                        EmptyState(
                            title = if (tab == 0) "Tu biblioteca está vacía" else "Sin favoritos",
                            message = if (tab == 0)
                                "Importa archivos MP3, FLAC, WAV o M4A, escanea la música del teléfono o reproduce algo del catálogo online."
                            else "Marca canciones con el corazón desde el reproductor.",
                            actionLabel = "Importar archivos",
                            onAction = { importLauncher.launch(arrayOf("audio/*")) }
                        )
                    }
                }
                items(list) { track ->
                    val index = list.indexOf(track)
                    TrackRow(
                        track = track,
                        onClick = {
                            PlayerConnection.playQueue(list, index)
                            navController.navigate(Routes.PLAYER)
                        },
                        isFavorite = track.id in favoriteIds,
                        actions = TrackActions(
                            onFavorite = { viewModel.toggleFavorite(track) },
                            onPlayNext = { PlayerConnection.playNext(track) },
                            onAddToQueue = { PlayerConnection.addToQueue(track) },
                            onAddToPlaylist = { addTrack = track },
                            onDownload = {
                                viewModel.download(
                                    track,
                                    settings.wifiOnlyDownloads && !settings.mobileDataDownloads,
                                    context
                                )
                            },
                            onShare = { viewModel.share(track, context) }
                        )
                    )
                }
            }

            2 -> {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        onClick = { showCreate = true }
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Crear lista de reproducción", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Guarda, ordena y comparte tu música",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (playlists.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Sin listas todavía",
                            message = "Crea tu primera lista y añade canciones desde cualquier pantalla.",
                            actionLabel = "Crear lista",
                            onAction = { showCreate = true }
                        )
                    }
                }
                items(playlists) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate(Routes.playlist(playlist.id)) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(playlist.coverUri, Modifier.size(56.dp), corner = 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${playlist.trackCount} canciones",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { playlistToDelete = playlist }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar lista")
                        }
                    }
                }
            }

            3 -> {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Música sin conexión", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${downloads.count { it.state == "COMPLETED" }} canciones · ${formatBytes(downloadedBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            com.lumi.music.ui.components.GradientButton("Gestionar") {
                                navController.navigate(Routes.DOWNLOADS)
                            }
                        }
                    }
                }
                if (downloads.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Sin descargas",
                            message = "Descarga canciones del catálogo para escucharlas sin Internet o importa tus propios archivos.",
                            actionLabel = "Gestionar descargas",
                            onAction = { navController.navigate(Routes.DOWNLOADS) }
                        )
                    }
                }
                items(downloads) { download ->
                    DownloadRow(
                        download = download,
                        onDelete = { viewModel.deleteDownload(download.trackId) }
                    )
                }
            }

            4 -> {
                if (artists.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Sin artistas seguidos",
                            message = "Sigue artistas desde el catálogo para verlos aquí y recibir sus novedades.",
                            actionLabel = "Explorar artistas",
                            onAction = { navController.navigate(Routes.search()) }
                        )
                    }
                }
                items(artists) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate(Routes.artist(artist.id)) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(artist.imageUrl, Modifier.size(52.dp), corner = 26.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(artist.name, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            else -> {
                if (history.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Sin historial",
                            message = "Las canciones que escuches aparecerán aquí.",
                            actionLabel = "Reproducir algo",
                            onAction = { navController.navigate(Routes.HOME) }
                        )
                    }
                }
                items(history) { entry ->
                    val formatter = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.playHistory(entry.trackId) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(entry.artworkUri, Modifier.size(48.dp), corner = 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${entry.artist} · ${formatter.format(Date(entry.playedAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            formatDuration(entry.playedMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (history.isNotEmpty()) {
                    item {
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            com.lumi.music.ui.components.GradientButton("Borrar historial") {
                                viewModel.clearHistory()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadRow(download: DownloadEntity, onDelete: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(download.artworkUri, Modifier.size(48.dp), corner = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(download.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                Text(
                    when (download.state) {
                        "COMPLETED" -> "${download.artist} · ${formatBytes(download.totalBytes)}"
                        "FAILED" -> "Error: ${download.error ?: "descarga fallida"}"
                        "RUNNING" -> "Descargando ${download.progress}% · ${formatBytes(download.bytesDownloaded)}"
                        else -> "En cola"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar descarga")
            }
        }
        if (download.state == "RUNNING") {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { download.progress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
