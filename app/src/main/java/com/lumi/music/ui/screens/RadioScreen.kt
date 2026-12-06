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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.lumi.music.ui.GENRES
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.SectionHeader
import com.lumi.music.ui.components.TrackActions
import com.lumi.music.ui.components.TrackRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RadioViewModel(private val repository: com.lumi.music.data.MusicRepository) : ViewModel() {
    var loading by mutableStateOf(true)
        private set
    var stations by mutableStateOf<List<Track>>(emptyList())
        private set
    var genres by mutableStateOf<List<Pair<String, List<Track>>>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set

    val recent = repository.recentlyPlayed

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            loading = true
            error = null
            val data = withContext(Dispatchers.IO) {
                repository.catalog.radioTop().take(24)
            }
            stations = data
            if (data.isEmpty()) error = "No se pudieron cargar emisoras. Revisa tu conexión."
            loading = false
        }
    }

    fun loadGenre(label: String, apiGenre: String, query: String) {
        viewModelScope.launch {
            loading = true
            val tracks = withContext(Dispatchers.IO) {
                repository.catalog.trending(genre = apiGenre.ifBlank { null }, limit = 30)
                    .ifEmpty { repository.catalog.searchTracks(query) }
            }
            genres = genres.filterNot { it.first == label } + (label to tracks)
            loading = false
        }
    }

    fun radioFrom(track: Track) {
        viewModelScope.launch {
            loading = true
            val tracks = withContext(Dispatchers.IO) { repository.catalog.radioFor(track) }
            if (tracks.size > 1) {
                PlayerConnection.playQueue(tracks, 0)
            }
            loading = false
        }
    }
}

@Composable
fun RadioScreen(navController: NavHostController, container: AppContainer) {
    val viewModel: RadioViewModel = viewModel(
        factory = viewModelFactory { initializer { RadioViewModel(container.repository) } }
    )
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val recent by viewModel.recent.collectAsStateWithLifecycle(initialValue = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text("Radio", style = MaterialTheme.typography.displaySmall)
                Text(
                    "Emisoras en vivo y radios creadas a partir de tus canciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (viewModel.loading && viewModel.stations.isEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }
            }
        }

        if (viewModel.error != null && viewModel.stations.isEmpty()) {
            item {
                Text(
                    viewModel.error!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }

        if (recent.isNotEmpty()) {
            item { SectionHeader(title = "Crea una radio desde una canción") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recent.take(10)) { track ->
                        Column(
                            Modifier
                                .width(120.dp)
                                .clickable { viewModel.radioFrom(track) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box {
                                CoverImage(track.artworkUri, Modifier.size(120.dp), corner = 18.dp)
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Crear radio",
                                        tint = Color.Black,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                track.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Radios por género") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GENRES) { genre ->
                    Box(
                        Modifier
                            .width(150.dp)
                            .height(76.dp)
                            .background(
                                Brush.linearGradient(genre.colors),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                viewModel.loadGenre(genre.label, genre.apiGenre, genre.query)
                            }
                            .padding(14.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            "Radio ${genre.label}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        viewModel.genres.forEach { (label, tracks) ->
            if (tracks.isNotEmpty()) {
                item { SectionHeader(title = "Radio $label") }
                items(tracks.take(8)) { track ->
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
                            onAddToQueue = { PlayerConnection.addToQueue(track) }
                        )
                    )
                }
            }
        }

        if (viewModel.stations.isNotEmpty()) {
            item { SectionHeader(title = "Emisoras en vivo", subtitle = "Radio Browser · transmisión pública") }
            items(viewModel.stations) { track ->
                val index = viewModel.stations.indexOf(track)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            PlayerConnection.playQueue(viewModel.stations, index)
                            navController.navigate(Routes.PLAYER)
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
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
