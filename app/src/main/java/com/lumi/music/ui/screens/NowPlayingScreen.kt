package com.lumi.music.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.lumi.music.domain.Lyrics
import com.lumi.music.domain.Playlist
import com.lumi.music.domain.Track
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.playback.SleepTimer
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.AddToPlaylistDialog
import com.lumi.music.ui.components.CoverImage
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.GlassIconButton
import com.lumi.music.ui.components.LumiSlider
import com.lumi.music.ui.components.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NowPlayingViewModel(private val repository: com.lumi.music.data.MusicRepository) : ViewModel() {

    var lyrics by mutableStateOf<Lyrics?>(null)
        private set
    var lyricsLoading by mutableStateOf(false)
        private set
    var lyricsError by mutableStateOf<String?>(null)
        private set

    val playlists = repository.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<Playlist>()
    )

    private var loadedFor: String? = null

    fun loadLyrics(track: Track?) {
        if (track == null) {
            lyrics = null
            return
        }
        if (loadedFor == track.id) return
        loadedFor = track.id
        lyricsLoading = true
        lyricsError = null
        lyrics = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { repository.lyrics(track) }.getOrNull() }
            lyrics = result
            if (result == null || result.isEmpty) {
                lyricsError = "No encontramos letra con licencia para esta canción."
            }
            lyricsLoading = false
        }
    }

    fun toggleFavorite(track: Track) = viewModelScope.launch {
        repository.toggleFavorite(track)
        PlayerConnection.refreshFavorite()
    }

    fun download(track: Track, wifiOnly: Boolean, onDone: (String) -> Unit) = viewModelScope.launch {
        val queued = repository.enqueueDownload(track, wifiOnly)
        onDone(if (queued) "Descarga en cola" else "Esta canción ya está disponible sin conexión")
    }

    fun addToPlaylist(playlistId: Long, track: Track) = viewModelScope.launch {
        repository.addToPlaylist(playlistId, track)
    }

    fun createPlaylistWithTrack(name: String, track: Track) = viewModelScope.launch {
        repository.createPlaylistWithTrack(name, track)
    }

    fun playRadio(track: Track, onDone: (String) -> Unit) = viewModelScope.launch {
        val list = withContext(Dispatchers.IO) { repository.catalog.radioFor(track) }
        if (list.size > 1) {
            PlayerConnection.playQueue(list, 0)
            onDone("Radio de ${track.artist}")
        } else {
            onDone("No hay suficiente catálogo para crear la radio")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(navController: NavHostController, container: AppContainer) {
    val state by PlayerConnection.state.collectAsStateWithLifecycle()
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())
    val remainingMs by SleepTimer.remainingMs.collectAsStateWithLifecycle()
    val selectedSleep by SleepTimer.selectedMinutes.collectAsStateWithLifecycle()
    val playlists by container.repository.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val viewModel: NowPlayingViewModel = viewModel(
        factory = viewModelFactory { initializer { NowPlayingViewModel(container.repository) } }
    )
    val context = LocalContext.current
    val track = state.current

    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var draggingPosition by remember { mutableStateOf<Float?>(null) }

    val volumePair = remember { PlayerConnection.systemVolume() }
    var volume by remember { mutableIntStateOf(volumePair.first) }
    val volumeMax = volumePair.second

    LaunchedEffect(track?.id) { viewModel.loadLyrics(track) }

    val infinite = rememberInfiniteTransition(label = "artwork")
    val artworkScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (settings.animations && settings.animatedArtwork) 1.025f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artworkScale"
    )

    Box(Modifier.fillMaxSize()) {
        if (track?.artworkUri != null) {
            com.lumi.music.ui.components.CoverImage(
                url = track.artworkUri,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(70.dp),
                corner = 0.dp
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF07060A).copy(alpha = 0.72f),
                                Color(0xFF07060A).copy(alpha = 0.92f),
                                Color(0xFF07060A)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.ArrowBackIosNew,
                    contentDescription = "Volver",
                    onClick = { navController.popBackStack() },
                    iconSize = 18.dp
                )
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "REPRODUCIENDO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        when (track?.source?.name) {
                            "LOCAL" -> if (track.isDownloaded) "En el dispositivo" else "Archivo local"
                            "JAMENDO" -> "Jamendo · licencia libre"
                            "DEEZER" -> "Deezer · preview 30s"
                            "SPOTIFY" -> "Spotify · preview 30s"
                            "SOUNDCLOUD" -> "SoundCloud"
                            "ARCHIVE" -> "Internet Archive · dominio público"
                            "FREEMUSIC" -> "Free Music Archive · CC"
                            "RADIO" -> "Radio en vivo"
                            else -> "Audius · catálogo abierto"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    GlassIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Más opciones",
                        onClick = { showMenu = true },
                        iconSize = 20.dp
                    )
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        if (track != null) {
                            DropdownMenuItem(
                                text = { Text("Ir al artista") },
                                onClick = {
                                    showMenu = false
                                    val id = track.artistId
                                    if (id != null) navController.navigate(Routes.artist(id)) else
                                        Toast.makeText(context, "Artista no disponible", Toast.LENGTH_SHORT).show()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Radio de esta canción") },
                                onClick = {
                                    showMenu = false
                                    viewModel.playRadio(track) { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Descargar") },
                                onClick = {
                                    showMenu = false
                                    viewModel.download(
                                        track,
                                        settings.wifiOnlyDownloads && !settings.mobileDataDownloads
                                    ) {
                                        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Compartir enlace") },
                                onClick = {
                                    showMenu = false
                                    shareTrack(context, track)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Información") },
                                onClick = {
                                    showMenu = false
                                    Toast.makeText(
                                        context,
                                        "${track.title} · ${track.artist}\n${track.album ?: "Sin álbum"}\n${formatDuration(track.durationMs)}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            )
                        }
                    }
                }
            }

            if (track == null) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Nada en reproducción", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Elige una canción en Inicio, Explorar o tu Biblioteca.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        com.lumi.music.ui.components.GradientButton("Explorar música") {
                            navController.navigate(Routes.search())
                        }
                    }
                }
                return@Column
            }

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .aspectRatio(3f / 4f)
                    .scale(artworkScale)
            ) {
                CoverImage(track.artworkUri, Modifier.fillMaxSize(), corner = 8.dp)
            }

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        track.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { viewModel.toggleFavorite(track) }) {
                    Icon(
                        if (state.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (state.isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                        tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            val duration = if (state.durationMs > 0) state.durationMs else track.durationMs
            val sliderValue = draggingPosition ?: state.positionMs.toFloat()
            LumiSlider(
                value = sliderValue.coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                onValueChange = { draggingPosition = it },
                onValueChangeFinished = {
                    draggingPosition?.let { PlayerConnection.seekTo(it.toLong()) }
                    draggingPosition = null
                },
                valueRange = 0f..duration.coerceAtLeast(1L).toFloat()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    formatDuration((draggingPosition ?: state.positionMs.toFloat()).toLong()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatDuration(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { PlayerConnection.setShuffle(!state.shuffle) }) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Aleatorio",
                        tint = if (state.shuffle) Color.White else Color.White.copy(alpha = 0.5f)
                    )
                }
                IconButton(onClick = { PlayerConnection.previous() }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", modifier = Modifier.size(38.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color.White, CircleShape)
                        .clickable { PlayerConnection.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = { PlayerConnection.next() }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = { PlayerConnection.cycleRepeat() }) {
                    Icon(
                        if (state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repetir",
                        tint = if (state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF)
                            Color.White else Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            if (state.isBuffering) {
                Text(
                    "Cargando audio…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
            if (state.error != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Error: ${state.error}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = { PlayerConnection.clearError() }) { Text("Ocultar") }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickAction(Icons.Rounded.Lyrics, "Letra") { showLyrics = true }
                QuickAction(Icons.Rounded.QueueMusic, "Cola") { showQueue = true }
                QuickAction(Icons.Rounded.Timer, if (selectedSleep > 0) "${remainingMs / 60000} min" else "Temporizador") { showTimer = true }
                QuickAction(Icons.Rounded.PlaylistAdd, "Guardar") { showAddToPlaylist = true }
                QuickAction(Icons.Rounded.Download, "Descargar") {
                    viewModel.download(
                        track,
                        settings.wifiOnlyDownloads && !settings.mobileDataDownloads
                    ) {
                        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text("Volumen del dispositivo", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.weight(1f))
                        Text("${(volume * 100 / volumeMax.coerceAtLeast(1))}%", style = MaterialTheme.typography.bodySmall)
                    }
                    LumiSlider(
                        value = volume.toFloat(),
                        onValueChange = {
                            volume = it.toInt()
                            PlayerConnection.setSystemVolume(volume)
                        },
                        valueRange = 0f..volumeMax.coerceAtLeast(1).toFloat()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${track.artist} · ${track.album ?: "Álbum no indicado"} · ${if (state.isPlaying) "Reproduciendo" else "En pausa"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Cola de reproducción", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${state.queue.size} canciones",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(Modifier.height(420.dp)) {
                    items(state.queue.size) { index ->
                        val item = state.queue[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { PlayerConnection.playQueueItem(index) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverImage(item.artworkUri, Modifier.size(44.dp), corner = 10.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (index == state.index) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    item.artist,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { PlayerConnection.moveInQueue(index, index - 1) }) {
                                Text("↑", fontSize = 18.sp)
                            }
                            IconButton(onClick = { PlayerConnection.moveInQueue(index, index + 1) }) {
                                Text("↓", fontSize = 18.sp)
                            }
                            IconButton(onClick = { PlayerConnection.removeFromQueue(index) }) {
                                Text("✕", fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLyrics) {
        ModalBottomSheet(
            onDismissRequest = { showLyrics = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Letra", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Fuente: LRCLIB · ${if (viewModel.lyrics?.synced != null) "sincronizada" else "texto"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                when {
                    viewModel.lyricsLoading -> Box(
                        Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) { androidx.compose.material3.CircularProgressIndicator() }

                    viewModel.lyricsError != null -> Text(
                        viewModel.lyricsError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )

                    else -> {
                        val lines = viewModel.lyrics?.syncedLines().orEmpty()
                        if (lines.isNotEmpty()) {
                            LazyColumn(Modifier.height(360.dp)) {
                                items(lines) { (time, text) ->
                                    val active = state.positionMs >= time &&
                                        state.positionMs < time + 8_000
                                    Text(
                                        text,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { PlayerConnection.seekTo(time) }
                                            .padding(vertical = 6.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = if (active) 17.sp else 15.sp
                                    )
                                }
                            }
                        } else {
                            LazyColumn(Modifier.height(360.dp)) {
                                item {
                                    Text(
                                        viewModel.lyrics?.plain.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showTimer) {
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text("Temporizador de apagado") },
            text = {
                Column {
                    listOf(0, 15, 30, 45, 60, 90).forEach { minutes ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    PlayerConnection.setSleepTimer(minutes)
                                    showTimer = false
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                if (minutes == 0) "Desactivar" else "$minutes minutos",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (remainingMs > 0) {
                        Text(
                            "Quedan ${remainingMs / 60000} min ${(remainingMs / 1000) % 60} s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTimer = false }) { Text("Cerrar") } }
        )
    }

    if (showAddToPlaylist && track != null) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showAddToPlaylist = false },
            onPick = { id ->
                viewModel.addToPlaylist(id, track)
                Toast.makeText(context, "Añadido a la lista", Toast.LENGTH_SHORT).show()
                showAddToPlaylist = false
            },
            onCreate = { name ->
                viewModel.createPlaylistWithTrack(name, track)
                Toast.makeText(context, "Guardado en \"$name\"", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "quickScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun shareTrack(context: android.content.Context, track: Track) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}\n${track.playableUri}")
    }
    context.startActivity(Intent.createChooser(intent, "Compartir canción"))
}
