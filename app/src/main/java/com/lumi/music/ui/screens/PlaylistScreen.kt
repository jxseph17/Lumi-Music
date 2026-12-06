package com.lumi.music.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.lumi.music.domain.Track
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.EmptyState
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.GradientButton
import com.lumi.music.ui.components.TextInputDialog
import com.lumi.music.ui.components.TrackActions
import com.lumi.music.ui.components.TrackRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistViewModel(
    private val repository: com.lumi.music.data.MusicRepository,
    private val playlistId: Long
) : ViewModel() {

    val playlist = repository.playlist(playlistId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )
    val tracks = repository.playlistTracks(playlistId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val allTracks = repository.allTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun rename(name: String) = viewModelScope.launch {
        repository.renamePlaylist(playlistId, name)
    }

    fun add(track: Track) = viewModelScope.launch {
        repository.addToPlaylist(playlistId, track)
    }

    fun remove(track: Track) = viewModelScope.launch {
        repository.removeFromPlaylist(playlistId, track.id)
    }

    fun move(track: Track, up: Boolean) = viewModelScope.launch {
        val current = tracks.value.map { it.id }.toMutableList()
        val index = current.indexOf(track.id)
        val target = if (up) index - 1 else index + 1
        if (index < 0 || target !in current.indices) return@launch
        val value = current.removeAt(index)
        current.add(target, value)
        repository.reorderPlaylist(playlistId, current)
    }

    fun useFirstArtworkAsCover() = viewModelScope.launch {
        tracks.value.firstOrNull()?.artworkUri?.let { repository.setPlaylistCover(playlistId, it) }
    }

    fun delete(onDone: () -> Unit) = viewModelScope.launch {
        repository.deletePlaylist(playlistId)
        onDone()
    }
}

@Composable
fun PlaylistScreen(navController: NavHostController, container: AppContainer, playlistId: Long) {
    val viewModel: PlaylistViewModel = viewModel(
        key = "playlist-$playlistId",
        factory = viewModelFactory { initializer { PlaylistViewModel(container.repository, playlistId) } }
    )
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())

    var showRename by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (showRename && playlist != null) {
        TextInputDialog(
            title = "Renombrar lista",
            initial = playlist?.name ?: "",
            onDismiss = { showRename = false },
            onConfirm = { name -> viewModel.rename(name); showRename = false }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar lista") },
            text = { Text("¿Eliminar esta lista? Las canciones seguirán en tu biblioteca.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete { navController.popBackStack() }
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } }
        )
    }
    if (showAdd) {
        var filter by remember { mutableStateOf("") }
        val filtered = allTracks.filter {
            filter.isBlank() || it.title.contains(filter, true) || it.artist.contains(filter, true)
        }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Añadir canciones") },
            text = {
                Column {
                    TextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Buscar en tu biblioteca") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (filtered.isEmpty()) {
                        Text(
                            "Tu biblioteca está vacía. Importa archivos o reproduce música online primero.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(Modifier.heightIn(max = 320.dp)) {
                            items(filtered) { track ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.add(track) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(track.artworkUri, Modifier.size(40.dp), corner = 10.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAdd = false }) { Text("Listo") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Renombrar") },
                            onClick = { showMenu = false; showRename = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Usar portada de la primera canción") },
                            onClick = { showMenu = false; viewModel.useFirstArtworkAsCover() }
                        )
                        DropdownMenuItem(
                            text = { Text("Añadir canciones") },
                            onClick = { showMenu = false; showAdd = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar lista") },
                            onClick = { showMenu = false; confirmDelete = true }
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoverImage(playlist?.coverUri ?: tracks.firstOrNull()?.artworkUri, Modifier.size(96.dp), corner = 20.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                playlist?.name ?: "Lista",
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${tracks.size} canciones",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            playlist?.description?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton("Reproducir", onClick = {
                            if (tracks.isNotEmpty()) {
                                PlayerConnection.playQueue(tracks, 0)
                                navController.navigate(Routes.PLAYER)
                            }
                        }, icon = Icons.Rounded.PlayArrow)
                        GradientButton("Aleatorio", onClick = {
                            if (tracks.isNotEmpty()) {
                                PlayerConnection.playQueue(tracks.shuffled(), 0)
                                navController.navigate(Routes.PLAYER)
                            }
                        }, icon = Icons.Rounded.Shuffle)
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                                .clickable { showAdd = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Añadir canciones")
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                EmptyState(
                    title = "Lista vacía",
                    message = "Añade canciones desde tu biblioteca o desde el menú de cualquier canción.",
                    actionLabel = "Añadir canciones",
                    onAction = { showAdd = true }
                )
            }
        }

        items(tracks) { track ->
            val index = tracks.indexOf(track)
            TrackRow(
                track = track,
                onClick = {
                    PlayerConnection.playQueue(tracks, index)
                    navController.navigate(Routes.PLAYER)
                },
                isFavorite = track.id in favoriteIds,
                actions = TrackActions(
                    onFavorite = {
                        viewModel.viewModelScope.launch { container.repository.toggleFavorite(track) }
                    },
                    onPlayNext = { PlayerConnection.playNext(track) },
                    onAddToQueue = { PlayerConnection.addToQueue(track) },
                    onMoveUp = { viewModel.move(track, up = true) },
                    onMoveDown = { viewModel.move(track, up = false) },
                    onRemove = { viewModel.remove(track) }
                )
            )
        }
    }
}
