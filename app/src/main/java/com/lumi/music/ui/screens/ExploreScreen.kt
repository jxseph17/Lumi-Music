package com.lumi.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.lumi.music.domain.RemotePlaylist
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

class ExploreViewModel(private val repository: com.lumi.music.data.MusicRepository) : ViewModel() {
    var loading by mutableStateOf(true)
        private set
    var newReleases by mutableStateOf<List<Track>>(emptyList())
        private set
    var playlists by mutableStateOf<List<RemotePlaylist>>(emptyList())
        private set
    var popular by mutableStateOf<List<Track>>(emptyList())
        private set

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            loading = true
            val data = withContext(Dispatchers.IO) {
                Triple(
                    repository.catalog.trending(limit = 20),
                    repository.catalog.trendingPlaylists(),
                    repository.catalog.deezerTrending() + repository.catalog.trending(limit = 12)
                )
            }
            newReleases = data.first
            playlists = data.second
            popular = data.third.distinctBy { it.id }
            loading = false
        }
    }
}

@Composable
fun ExploreScreen(navController: NavHostController, container: AppContainer) {
    val viewModel: ExploreViewModel = viewModel(
        factory = viewModelFactory { initializer { ExploreViewModel(container.repository) } }
    )
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                "Explorar",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }

        item { SectionHeader(title = "Géneros", subtitle = "Elige un estilo y descubre música real") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GENRES) { genre ->
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .height(84.dp)
                            .background(
                                Brush.linearGradient(genre.colors),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { navController.navigate(Routes.search(genre.query)) }
                            .padding(14.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            genre.label,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        if (viewModel.playlists.isNotEmpty()) {
            item { SectionHeader(title = "Álbumes y listas populares") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(viewModel.playlists) { playlist ->
                        Column(
                            Modifier
                                .width(140.dp)
                                .clickable { navController.navigate(Routes.remote(playlist.id)) }
                        ) {
                            CoverImage(playlist.artworkUri, Modifier.width(140.dp).height(140.dp), corner = 18.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                playlist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${playlist.trackCount} canciones",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.newReleases.isNotEmpty()) {
            item { SectionHeader(title = "Lanzamientos recientes") }
            items(viewModel.newReleases.take(10)) { track ->
                val index = viewModel.newReleases.indexOf(track)
                TrackRow(
                    track = track,
                    onClick = {
                        PlayerConnection.playQueue(viewModel.newReleases, index)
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

        if (viewModel.popular.isNotEmpty()) {
            item { SectionHeader(title = "Popular ahora") }
            items(viewModel.popular.take(12)) { track ->
                val index = viewModel.popular.indexOf(track)
                TrackRow(
                    track = track,
                    onClick = {
                        PlayerConnection.playQueue(viewModel.popular, index)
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
}
