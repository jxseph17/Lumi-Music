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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.lumi.music.ui.GENRES
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.ErrorState
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.HorizontalTrackRow
import com.lumi.music.ui.components.SectionHeader
import com.lumi.music.ui.components.greeting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Mix(
    val id: String,
    val title: String,
    val subtitle: String,
    val colors: List<Color>,
    val tracks: List<Track>
)

class HomeViewModel(private val repository: com.lumi.music.data.MusicRepository) : ViewModel() {

    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var trending by mutableStateOf<List<Track>>(emptyList())
        private set
    var mixes by mutableStateOf<List<Mix>>(emptyList())
        private set
    var playlists by mutableStateOf<List<RemotePlaylist>>(emptyList())
        private set
    var artists by mutableStateOf<List<Artist>>(emptyList())
        private set

    val recent = repository.recentlyPlayed.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val favorites = repository.favorites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val totalMs = repository.totalListenedMs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L
    )
    val topArtists = repository.topArtists(System.currentTimeMillis() - 365L * 24 * 3_600_000)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            loading = true
            error = null
            val result = runCatching {
                coroutineScope {
                    val trend = async(Dispatchers.IO) { (repository.catalog.trending(limit = 15) + repository.catalog.deezerTrending() + repository.catalog.archiveTrending() + repository.catalog.radioTop()).distinctBy { it.id } }
                    val lists = async(Dispatchers.IO) { repository.catalog.trendingPlaylists() }
                    val chill = async(Dispatchers.IO) { repository.catalog.moodTracks("chill") }
                    val party = async(Dispatchers.IO) { repository.catalog.moodTracks("party") }
                    val focus = async(Dispatchers.IO) { repository.catalog.moodTracks("focus") }
                    HomeData(
                        trending = trend.await(),
                        playlists = lists.await(),
                        chill = chill.await(),
                        party = party.await(),
                        focus = focus.await()
                    )
                }
            }.getOrNull()

            if (result == null || (result.trending.isEmpty() && result.playlists.isEmpty())) {
                error = "Sin conexión con el catálogo. Revisa tu red e inténtalo de nuevo."
            } else {
                trending = result.trending
                playlists = result.playlists
                artists = trending.distinctBy { it.artistId ?: it.artist }
                    .take(12)
                    .map {
                        Artist(
                            id = it.artistId ?: it.artist,
                            name = it.artist,
                            imageUrl = it.artworkUri
                        )
                    }
                val daily = trending.shuffled().take(25)
                mixes = listOfNotNull(
                    Mix(
                        "daily", "Mezcla diaria",
                        "Tendencias y tus favoritos",
                        listOf(Color(0xFFFF2D87), Color(0xFF7A2FFF)),
                        (favorites.value + daily).distinctBy { it.id }.take(30)
                    ),
                    Mix(
                        "discovery", "Descubrimiento semanal",
                        "Nuevos artistas para ti",
                        listOf(Color(0xFF00D2FF), Color(0xFF3A7BD5)),
                        result.trending.take(25)
                    ),
                    Mix(
                        "chill", "Modo chill",
                        "Baja revoluciones",
                        listOf(Color(0xFF9D50BB), Color(0xFF6E48AA)),
                        result.chill.take(25)
                    ),
                    Mix(
                        "party", "Fiesta",
                        "Sube la energía",
                        listOf(Color(0xFFFF8008), Color(0xFFFF2D87)),
                        result.party.take(25)
                    ),
                    Mix(
                        "focus", "Enfoque",
                        "Concentración profunda",
                        listOf(Color(0xFF43C6AC), Color(0xFF191654)),
                        result.focus.take(25)
                    )
                ).filter { it.tracks.size > 1 }
            }
            loading = false
        }
    }

    private data class HomeData(
        val trending: List<Track>,
        val playlists: List<RemotePlaylist>,
        val chill: List<Track>,
        val party: List<Track>,
        val focus: List<Track>
    )
}

@Composable
fun HomeScreen(navController: NavHostController, container: AppContainer) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory { initializer { HomeViewModel(container.repository) } }
    )
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val totalMs by viewModel.totalMs.collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    val favoriteIds by container.repository.favoritesIds.collectAsStateWithLifecycle(initialValue = emptySet())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Lumi Music", style = MaterialTheme.typography.displaySmall)
                }
                IconButton(onClick = { viewModel.load() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar")
                }
                IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = "Perfil y ajustes")
                }
            }
        }

        item {
            val continueTrack = recent.firstOrNull()
            if (continueTrack != null) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                PlayerConnection.playQueue(recent, 0)
                                navController.navigate(Routes.PLAYER)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(continueTrack.artworkUri, Modifier.size(64.dp), corner = 16.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Continuar escuchando",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                continueTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                continueTrack.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, Color(0xFFB39DFF))
                                    ),
                                    RoundedCornerShape(22.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir", tint = Color.White)
                        }
                    }
                }
            }
        }

        if (totalMs > 0 || topArtists.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Tu Replay",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "${totalMs / 3_600_000} h escuchadas este año",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val top = topArtists.firstOrNull()
                        if (top != null) {
                            Text(
                                "Artista más escuchado: ${top.artist}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.error != null) {
            item { ErrorState(viewModel.error!!) { viewModel.load() } }
        }

        item {
            SectionHeader(
                title = "Géneros",
                subtitle = "Reguetón, trap, pop, salsa y más"
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GENRES) { genre ->
                    Box(
                        modifier = Modifier
                            .width(140.dp)
                            .height(76.dp)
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
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Hecho para ti",
                subtitle = "Mezclas que cambian con tu escucha"
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(viewModel.mixes) { mix ->
                    MixCard(mix) {
                        if (mix.tracks.isNotEmpty()) {
                            PlayerConnection.playQueue(mix.tracks, 0)
                            navController.navigate(Routes.PLAYER)
                        }
                    }
                }
                if (viewModel.loading && viewModel.mixes.isEmpty()) {
                    items(3) { SkeletonCard() }
                }
            }
        }

        if (recent.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Escuchado recientemente",
                    actionLabel = "Biblioteca",
                    onAction = { navController.navigate(Routes.LIBRARY) }
                )
            }
            item {
                HorizontalTrackRow(
                    tracks = recent.take(12),
                    onTrackClick = { index ->
                        PlayerConnection.playQueue(recent, index)
                        navController.navigate(Routes.PLAYER)
                    }
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Tus canciones favoritas",
                    actionLabel = "Ver todo",
                    onAction = { navController.navigate(Routes.LIBRARY) }
                )
            }
            item {
                HorizontalTrackRow(
                    tracks = favorites.take(12),
                    onTrackClick = { index ->
                        PlayerConnection.playQueue(favorites, index)
                        navController.navigate(Routes.PLAYER)
                    }
                )
            }
        }

        item {
            SectionHeader(
                title = "Recomendado para ti",
                subtitle = "Según lo que estás escuchando",
                actionLabel = "Explorar",
                onAction = { navController.navigate(Routes.search()) }
            )
        }
        if (viewModel.loading && viewModel.trending.isEmpty()) {
            item { LoadingRow() }
        }
        items(viewModel.trending.take(15)) { track ->
            val index = viewModel.trending.indexOf(track)
            com.lumi.music.ui.components.TrackRow(
                track = track,
                onClick = {
                    PlayerConnection.playQueue(viewModel.trending, index)
                    navController.navigate(Routes.PLAYER)
                },
                isFavorite = track.id in favoriteIds,
                actions = com.lumi.music.ui.components.TrackActions(
                    onFavorite = {
                        viewModel.viewModelScope.launch { container.repository.toggleFavorite(track) }
                    },
                    onPlayNext = { PlayerConnection.playNext(track) },
                    onAddToQueue = { PlayerConnection.addToQueue(track) }
                )
            )
        }

        if (viewModel.playlists.isNotEmpty()) {
            item {
                SectionHeader(title = "Álbumes y listas populares")
            }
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
                            CoverImage(playlist.artworkUri, Modifier.size(140.dp), corner = 18.dp)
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

        if (viewModel.artists.isNotEmpty()) {
            item {
                SectionHeader(title = "Artistas recomendados")
            }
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
                            CoverImage(
                                artist.imageUrl,
                                Modifier.size(88.dp),
                                corner = 44.dp
                            )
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

        item {
            Text(
                "Catálogo: Audius + Deezer (previews comerciales). Añade claves de Jamendo/Spotify en Ajustes para más música.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

@Composable
private fun MixCard(mix: Mix, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(170.dp)
            .height(150.dp)
            .background(
                Brush.linearGradient(mix.colors + Color(0xFF0B0810)),
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
            Text(
                mix.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 2
            )
            Text(
                mix.subtitle,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 11.sp,
                maxLines = 2
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${mix.tracks.size} canciones",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun SkeletonCard() {
    Box(
        Modifier
            .width(170.dp)
            .height(150.dp)
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(22.dp))
    )
}

@Composable
private fun LoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}
