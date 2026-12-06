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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.lumi.music.data.LumiSettings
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
import com.lumi.music.ui.components.LumiCard
import com.lumi.music.ui.components.ProfileAvatar
import com.lumi.music.ui.components.SectionHeader
import com.lumi.music.ui.components.SettingsDivider
import com.lumi.music.ui.components.SettingsRow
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
                        listOf(Color(0xFF2C2C2E), Color(0xFF0D0D0F)),
                        (favorites.value + daily).distinctBy { it.id }.take(30)
                    ),
                    Mix(
                        "discovery", "Descubrimiento semanal",
                        "Nuevos artistas para ti",
                        listOf(Color(0xFF1F3B4D), Color(0xFF0D0D0F)),
                        result.trending.take(25)
                    ),
                    Mix(
                        "chill", "Modo chill",
                        "Baja revoluciones",
                        listOf(Color(0xFF3B2A4D), Color(0xFF0D0D0F)),
                        result.chill.take(25)
                    ),
                    Mix(
                        "party", "Fiesta",
                        "Sube la energía",
                        listOf(Color(0xFF4D2A1F), Color(0xFF0D0D0F)),
                        result.party.take(25)
                    ),
                    Mix(
                        "focus", "Enfoque",
                        "Concentración profunda",
                        listOf(Color(0xFF1F4D3B), Color(0xFF0D0D0F)),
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())
    val scope = rememberCoroutineScope()

    var showProfile by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf(settings.profileName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Lumi Music",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.load() }) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Actualizar",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(Modifier.padding(start = 2.dp, end = 2.dp)) {
                    ProfileAvatar(
                        name = settings.profileName,
                        size = 40.dp,
                        modifier = Modifier.clickable { showProfile = true }
                    )
                }
            }
        }

        item {
            val continueTrack = recent.firstOrNull()
            if (continueTrack != null) {
                LumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                PlayerConnection.playQueue(recent, 0)
                                navController.navigate(Routes.PLAYER)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(continueTrack.artworkUri, Modifier.size(56.dp), corner = 8.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "CONTINUAR ESCUCHANDO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                continueTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                continueTrack.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            Modifier
                                .size(42.dp)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Reproducir",
                                tint = Color.Black,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        if (totalMs > 0 || topArtists.isNotEmpty()) {
            item {
                LumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    onClick = { navController.navigate(Routes.STATS) }
                ) {
                    Row(
                        Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "TU REPLAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${totalMs / 3_600_000}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White
                                )
                                Text(
                                    " horas este año",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            topArtists.firstOrNull()?.let { top ->
                                Text(
                                    "Artista más escuchado: ${top.artist}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        if (viewModel.error != null) {
            item { ErrorState(viewModel.error!!) { viewModel.load() } }
        }

        item {
            SectionHeader(title = "Tus mezclas", subtitle = "Cambian con lo que escuchas")
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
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

        item {
            SectionHeader(title = "Géneros")
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GENRES) { genre ->
                    Box(
                        modifier = Modifier
                            .width(112.dp)
                            .height(62.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(genre.colors))
                            .clickable { navController.navigate(Routes.search(genre.query)) }
                            .padding(12.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            genre.label,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (recent.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Escuchado recientemente",
                    actionLabel = "Ver todo",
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
                    title = "Tus favoritas",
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
                title = "Para ti",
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
                SectionHeader(title = "Álbumes y listas")
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(viewModel.playlists) { playlist ->
                        Column(
                            Modifier
                                .width(140.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { navController.navigate(Routes.remote(playlist.id)) }
                        ) {
                            CoverImage(playlist.artworkUri, Modifier.size(140.dp), corner = 8.dp)
                            Spacer(Modifier.height(7.dp))
                            Text(
                                playlist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "${playlist.trackCount} canciones",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.artists.isNotEmpty()) {
            item {
                SectionHeader(title = "Artistas")
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(viewModel.artists) { artist ->
                        Column(
                            Modifier
                                .width(88.dp)
                                .clickable { navController.navigate(Routes.artist(artist.id)) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CoverImage(
                                artist.imageUrl,
                                Modifier.size(82.dp),
                                corner = 41.dp
                            )
                            Spacer(Modifier.height(7.dp))
                            Text(
                                artist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Catálogo: Audius y Deezer (previews). Añade claves de Jamendo, Spotify, SoundCloud o FMA en Ajustes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
    }

    if (showProfile) {
        ModalBottomSheet(
            onDismissRequest = { showProfile = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(settings.profileName, size = 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(settings.profileName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Perfil local de este dispositivo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        draftName = settings.profileName
                        renameOpen = true
                    }) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Cambiar nombre",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    SettingsRow(
                        icon = Icons.Rounded.Settings,
                        title = "Ajustes",
                        onClick = {
                            showProfile = false
                            navController.navigate(Routes.SETTINGS)
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Headphones,
                        title = "Cuenta y sincronización",
                        subtitle = "Estado de Google y fuentes conectadas",
                        onClick = {
                            showProfile = false
                            navController.navigate(Routes.settingsSection("account"))
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.BarChart,
                        title = "Tu Replay",
                        onClick = {
                            showProfile = false
                            navController.navigate(Routes.STATS)
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Download,
                        title = "Descargas",
                        onClick = {
                            showProfile = false
                            navController.navigate(Routes.DOWNLOADS)
                        }
                    )
                }
                Text(
                    "Lumi Music 1.0.0 · Audius, Deezer, Internet Archive, Radio Browser y LRCLIB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (renameOpen) {
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            title = { Text("Nombre del perfil") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(24) },
                    singleLine = true,
                    label = { Text("Nombre") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = draftName.trim().ifBlank { "Invitado" }
                    scope.launch { container.settingsStore.setProfileName(name) }
                    renameOpen = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { renameOpen = false }) { Text("Cancelar") }
            },
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun MixCard(mix: Mix, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(156.dp)
            .height(156.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(mix.colors))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            Icons.Rounded.Headphones,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(46.dp)
        )
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(
                mix.title,
                color = Color.White,
                fontWeight = FontWeight.W700,
                fontSize = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                mix.subtitle,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SkeletonCard() {
    Box(
        Modifier
            .width(156.dp)
            .height(156.dp)
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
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
        CircularProgressIndicator(color = Color.White)
    }
}
