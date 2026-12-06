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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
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
import com.lumi.music.domain.RemotePlaylist
import com.lumi.music.domain.Track
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.EmptyState
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.SectionHeader
import com.lumi.music.ui.components.TrackActions
import com.lumi.music.ui.components.TrackRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GenreCard(val label: String, val apiGenre: String, val colors: List<Color>)

class SearchViewModel(private val repository: com.lumi.music.data.MusicRepository) : ViewModel() {

    var query by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var resultsTitle by mutableStateOf<String?>(null)
        private set

    var tracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var artists by mutableStateOf<List<Artist>>(emptyList())
        private set
    var playlists by mutableStateOf<List<RemotePlaylist>>(emptyList())
        private set
    var trending by mutableStateOf<List<Track>>(emptyList())
        private set
    var trendingPlaylists by mutableStateOf<List<RemotePlaylist>>(emptyList())
        private set
    var hasSearched by mutableStateOf(false)
        private set

    val recentQueries = repository.recentQueries.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    private var searchJob: Job? = null

    val genres = listOf(
        GenreCard("Reggaetón", "Latin", listOf(Color(0xFFFF4E8B), Color(0xFF7A2FFF))),
        GenreCard("Trap", "Trap", listOf(Color(0xFF232526), Color(0xFF7F00FF))),
        GenreCard("Rap", "Hip-Hop/Rap", listOf(Color(0xFFFF8008), Color(0xFF232526))),
        GenreCard("Pop", "Pop", listOf(Color(0xFFFF2D87), Color(0xFFFF8A3D))),
        GenreCard("Electrónica", "Electronic", listOf(Color(0xFF00D2FF), Color(0xFF3A7BD5))),
        GenreCard("Rock", "Rock", listOf(Color(0xFFEB3349), Color(0xFF1B1B2F))),
        GenreCard("Romántica", "R&B/Soul", listOf(Color(0xFF9D50BB), Color(0xFFE94057))),
        GenreCard("Urbana", "Latin", listOf(Color(0xFF11998E), Color(0xFF38EF7D))),
        GenreCard("Salsa", "Latin", listOf(Color(0xFFFF512F), Color(0xFFDD2476))),
        GenreCard("Bachata", "Latin", listOf(Color(0xFF4776E6), Color(0xFF8E54E9))),
        GenreCard("Latina", "Latin", listOf(Color(0xFFFF2D87), Color(0xFF7A2FFF))),
        GenreCard("Tendencias", "", listOf(Color(0xFF36D1DC), Color(0xFF5B86E5)))
    )

    init {
        loadDiscovery()
    }

    fun loadDiscovery() {
        viewModelScope.launch {
            loading = true
            val data = withContext(Dispatchers.IO) {
                repository.catalog.trending(limit = 20) to repository.catalog.trendingPlaylists()
            }
            trending = data.first
            trendingPlaylists = data.second
            loading = false
        }
    }

    fun onQueryChange(value: String) {
        query = value
        searchJob?.cancel()
        if (value.isBlank()) {
            hasSearched = false
            resultsTitle = null
            tracks = emptyList()
            artists = emptyList()
            playlists = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            runSearch(value)
        }
    }

    fun submit() {
        if (query.isBlank()) return
        viewModelScope.launch {
            repository.saveSearchQuery(query)
            runSearch(query)
        }
    }

    private suspend fun runSearch(value: String) {
        loading = true
        hasSearched = true
        resultsTitle = value
        val data = withContext(Dispatchers.IO) {
            val remote = repository.catalog.searchTracks(value)
            val jamendo = if (repository.catalog.jamendoEnabled()) repository.catalog.jamendoSearch(value) else emptyList()
            val deezer = repository.catalog.deezerSearch(value)
            val spotify = if (repository.catalog.spotifyEnabled()) repository.catalog.spotifySearch(value) else emptyList()
            val soundcloud = if (repository.catalog.soundcloudEnabled()) repository.catalog.soundcloudSearch(value) else emptyList()
            val archive = repository.catalog.archiveSearch(value)
            val fma = if (repository.catalog.fmaEnabled()) repository.catalog.fmaSearch(value) else emptyList()
            val radio = repository.catalog.radioSearch(value)
            SearchData(
                tracks = (repository.searchLocal(value) + remote + jamendo + deezer + spotify + soundcloud + archive + fma + radio).distinctBy { it.id },
                artists = repository.catalog.searchArtists(value),
                playlists = repository.catalog.searchPlaylists(value)
            )
        }
        tracks = data.tracks
        artists = data.artists
        playlists = data.playlists
        loading = false
    }

    fun loadGenre(genre: GenreCard) {
        query = genre.label
        resultsTitle = genre.label
        hasSearched = true
        viewModelScope.launch {
            loading = true
            val list = withContext(Dispatchers.IO) {
                repository.catalog.trending(genre = genre.apiGenre.ifBlank { null }, limit = 40)
            }
            tracks = list
            artists = emptyList()
            playlists = emptyList()
            loading = false
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        query = ""
        hasSearched = false
        resultsTitle = null
        tracks = emptyList()
        artists = emptyList()
        playlists = emptyList()
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    private data class SearchData(
        val tracks: List<Track>,
        val artists: List<Artist>,
        val playlists: List<RemotePlaylist>
    )
}

@Composable
fun SearchScreen(navController: NavHostController, container: AppContainer) {
    val viewModel: SearchViewModel = viewModel(
        factory = viewModelFactory { initializer { SearchViewModel(container.repository) } }
    )
    val recentQueries by viewModel.recentQueries.collectAsStateWithLifecycle()
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val keyboard = LocalSoftwareKeyboardController.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text("Explorar", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = viewModel.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.06f), CircleShape),
                    placeholder = { Text("Canciones, artistas, álbumes o géneros") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (viewModel.query.isNotEmpty()) {
                            IconButton(onClick = viewModel::clearSearch) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Limpiar")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        viewModel.submit()
                    }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            }
        }

        if (!viewModel.hasSearched && recentQueries.isNotEmpty()) {
            item {
                SectionHeader(title = "Búsquedas recientes")
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recentQueries) { recent ->
                        Row(
                            Modifier
                                .background(Color.White.copy(alpha = 0.07f), CircleShape)
                                .clickable {
                                    viewModel.onQueryChange(recent.query)
                                    viewModel.submit()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(recent.query, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (viewModel.loading) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (viewModel.artists.isNotEmpty()) {
            item { SectionHeader(title = "Artistas") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(viewModel.artists) { artist ->
                        Column(
                            Modifier
                                .width(92.dp)
                                .clickable { navController.navigate(Routes.artist(artist.id)) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CoverImage(artist.imageUrl, Modifier.size(84.dp), corner = 42.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                artist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.playlists.isNotEmpty()) {
            item { SectionHeader(title = "Listas y álbumes") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(viewModel.playlists) { playlist ->
                        Column(
                            Modifier
                                .width(132.dp)
                                .clickable { navController.navigate(Routes.remote(playlist.id)) }
                        ) {
                            CoverImage(playlist.artworkUri, Modifier.size(132.dp), corner = 18.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                playlist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                playlist.artistName ?: "",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.tracks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = viewModel.resultsTitle?.let { "Resultados para \"$it\"" } ?: "Canciones",
                    subtitle = "${viewModel.tracks.size} canciones"
                )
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

        if (viewModel.hasSearched && !viewModel.loading &&
            viewModel.tracks.isEmpty() && viewModel.artists.isEmpty() && viewModel.playlists.isEmpty()
        ) {
            item {
                EmptyState(
                    title = "Sin resultados",
                    message = "No encontramos \"${viewModel.resultsTitle}\" en el catálogo. Prueba con otro término o revisa tu conexión.",
                    actionLabel = "Limpiar búsqueda",
                    onAction = viewModel::clearSearch
                )
            }
        }

        if (!viewModel.hasSearched) {
            item { SectionHeader(title = "Géneros y estados de ánimo") }
            item {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(390.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    userScrollEnabled = false
                ) {
                    gridItems(viewModel.genres) { genre ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .background(
                                    Brush.linearGradient(genre.colors),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    viewModel.loadGenre(genre)
                                    keyboard?.hide()
                                }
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

            if (viewModel.trendingPlaylists.isNotEmpty()) {
                item { SectionHeader(title = "Tendencias ahora") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(viewModel.trendingPlaylists) { playlist ->
                            Column(
                                Modifier
                                    .width(150.dp)
                                    .clickable { navController.navigate(Routes.remote(playlist.id)) }
                            ) {
                                CoverImage(playlist.artworkUri, Modifier.size(150.dp), corner = 20.dp)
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

            if (viewModel.trending.isNotEmpty()) {
                item { SectionHeader(title = "Canciones populares") }
                items(viewModel.trending.take(12)) { track ->
                    val index = viewModel.trending.indexOf(track)
                    TrackRow(
                        track = track,
                        onClick = {
                            PlayerConnection.playQueue(viewModel.trending, index)
                            navController.navigate(Routes.PLAYER)
                        },
                        isFavorite = track.id in favoriteIds,
                        actions = TrackActions(
                            onFavorite = {
                                viewModel.viewModelScope.launch { container.repository.toggleFavorite(track) }
                            },
                            onAddToQueue = { PlayerConnection.addToQueue(track) }
                        )
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
        }
    }
}
