package com.lumi.music.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.lumi.music.domain.Artist
import com.lumi.music.domain.Track
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.EmptyState
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.GradientButton
import com.lumi.music.ui.components.TrackActions
import com.lumi.music.ui.components.TrackRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ArtistViewModel(
    private val repository: com.lumi.music.data.MusicRepository,
    private val artistId: String
) : ViewModel() {
    var artist by mutableStateOf<Artist?>(null)
        private set
    var tracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var following by mutableStateOf(false)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            loading = true
            val data = withContext(Dispatchers.IO) {
                repository.catalog.artist(artistId) to repository.catalog.artistTracks(artistId)
            }
            artist = data.first
            tracks = data.second
            following = repository.isFollowing(artistId)
            loading = false
        }
    }

    fun toggleFollow() {
        val current = artist ?: return
        viewModelScope.launch {
            if (following) repository.unfollowArtist(current.id) else repository.followArtist(current)
            following = !following
        }
    }
}

@Composable
fun ArtistScreen(navController: NavHostController, container: AppContainer, artistId: String) {
    val viewModel: ArtistViewModel = viewModel(
        key = "artist-$artistId",
        factory = viewModelFactory { initializer { ArtistViewModel(container.repository, artistId) } }
    )
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val artist = viewModel.artist

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Text("Artista", style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CoverImage(artist?.imageUrl, Modifier.size(120.dp), corner = 60.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        artist?.name ?: "Artista",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    val meta = listOfNotNull(
                        artist?.trackCount?.let { "$it canciones" },
                        artist?.followerCount?.let { "$it seguidores" }
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!artist?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            artist!!.bio!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton("Reproducir", onClick = {
                            if (viewModel.tracks.isNotEmpty()) {
                                PlayerConnection.playQueue(viewModel.tracks, 0)
                                navController.navigate(Routes.PLAYER)
                            }
                        }, icon = Icons.Rounded.PlayArrow)
                        GradientButton("Aleatorio", onClick = {
                            if (viewModel.tracks.isNotEmpty()) {
                                PlayerConnection.playQueue(viewModel.tracks.shuffled(), 0)
                                navController.navigate(Routes.PLAYER)
                            }
                        }, icon = Icons.Rounded.Shuffle)
                        GradientButton(
                            if (viewModel.following) "Siguiendo" else "Seguir",
                            onClick = { viewModel.toggleFollow() }
                        )
                    }
                }
            }
        }
        if (viewModel.loading) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(30.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
        }
        if (!viewModel.loading && viewModel.tracks.isEmpty()) {
            item {
                EmptyState(
                    title = "Sin canciones",
                    message = "Este artista no tiene canciones públicas disponibles en este momento.",
                    actionLabel = "Reintentar",
                    onAction = { viewModel.load() }
                )
            }
        }
        items(viewModel.tracks) { track ->
            val index = viewModel.tracks.indexOf(track)
            TrackRow(
                track = track,
                onClick = {
                    PlayerConnection.playQueue(viewModel.tracks, index)
                    navController.navigate(Routes.PLAYER)
                },
                isFavorite = track.id in favoriteIds,
                actions = TrackActions(
                    onFavorite = {
                        viewModel.viewModelScope.launch { container.repository.toggleFavorite(track) }
                    },
                    onPlayNext = { PlayerConnection.playNext(track) },
                    onAddToQueue = { PlayerConnection.addToQueue(track) }
                )
            )
        }
    }
}

class RemotePlaylistViewModel(
    private val repository: com.lumi.music.data.MusicRepository,
    private val playlistId: String
) : ViewModel() {
    var name by mutableStateOf("Lista del catálogo")
        private set
    var description by mutableStateOf<String?>(null)
        private set
    var artwork by mutableStateOf<String?>(null)
        private set
    var tracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            loading = true
            val info = withContext(Dispatchers.IO) { repository.catalog.playlist(playlistId) }
            val list = withContext(Dispatchers.IO) { repository.catalog.playlistTracks(playlistId) }
            info?.let {
                name = it.name
                description = it.description
                artwork = it.artworkUri
            }
            tracks = list
            loading = false
        }
    }

    fun saveToLibrary(onDone: (String) -> Unit) = viewModelScope.launch {
        val id = repository.createPlaylist(name)
        repository.addAllToPlaylist(id, tracks)
        onDone("Guardado en tu biblioteca")
    }
}

@Composable
fun RemotePlaylistScreen(navController: NavHostController, container: AppContainer, playlistId: String) {
    val viewModel: RemotePlaylistViewModel = viewModel(
        key = "remote-$playlistId",
        factory = viewModelFactory { initializer { RemotePlaylistViewModel(container.repository, playlistId) } }
    )
    val context = LocalContext.current
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Text("Lista del catálogo", style = MaterialTheme.typography.titleMedium)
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
                        CoverImage(viewModel.artwork ?: viewModel.tracks.firstOrNull()?.artworkUri, Modifier.size(96.dp), corner = 20.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                viewModel.name,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${viewModel.tracks.size} canciones · Audius",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            viewModel.description?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton("Reproducir", onClick = {
                            if (viewModel.tracks.isNotEmpty()) {
                                PlayerConnection.playQueue(viewModel.tracks, 0)
                                navController.navigate(Routes.PLAYER)
                            }
                        }, icon = Icons.Rounded.PlayArrow)
                        GradientButton("Aleatorio", onClick = {
                            if (viewModel.tracks.isNotEmpty()) {
                                PlayerConnection.playQueue(viewModel.tracks.shuffled(), 0)
                                navController.navigate(Routes.PLAYER)
                            }
                        }, icon = Icons.Rounded.Shuffle)
                        GradientButton("Guardar", onClick = {
                            viewModel.saveToLibrary {
                                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                }
            }
        }
        if (viewModel.loading) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(30.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
        }
        if (!viewModel.loading && viewModel.tracks.isEmpty()) {
            item {
                EmptyState(
                    title = "Lista no disponible",
                    message = "No se pudieron cargar las canciones. Comprueba tu conexión.",
                    actionLabel = "Reintentar",
                    onAction = { viewModel.load() }
                )
            }
        }
        items(viewModel.tracks) { track ->
            val index = viewModel.tracks.indexOf(track)
            TrackRow(
                track = track,
                onClick = {
                    PlayerConnection.playQueue(viewModel.tracks, index)
                    navController.navigate(Routes.PLAYER)
                },
                isFavorite = track.id in favoriteIds,
                actions = TrackActions(
                    onFavorite = {
                        viewModel.viewModelScope.launch { container.repository.toggleFavorite(track) }
                    },
                    onPlayNext = { PlayerConnection.playNext(track) },
                    onAddToQueue = { PlayerConnection.addToQueue(track) }
                )
            )
        }
    }
}
