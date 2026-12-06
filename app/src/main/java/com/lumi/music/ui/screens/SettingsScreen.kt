package com.lumi.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.lumi.music.AppContainer
import com.lumi.music.data.BackupManager
import com.lumi.music.data.LumiSettings
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.SectionHeader
import com.lumi.music.ui.components.formatBytes
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(navController: NavHostController, container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())
    val downloadedBytes by container.repository.downloadedBytes.collectAsStateWithLifecycle(initialValue = 0L)
    var cacheSize by remember { mutableStateOf(dirSize(context.cacheDir)) }
    var qualityMenu by remember { mutableStateOf(false) }
    var downloadQualityMenu by remember { mutableStateOf(false) }
    var cellularQualityMenu by remember { mutableStateOf(false) }
    var playerThemeMenu by remember { mutableStateOf(false) }
    var outputPcmMenu by remember { mutableStateOf(false) }
    var lyricSourceMenu by remember { mutableStateOf(false) }
    var jamendoKey by remember { mutableStateOf(settings.jamendoClientId) }
    var spotifyId by remember { mutableStateOf(settings.spotifyClientId) }
    var spotifySecret by remember { mutableStateOf(settings.spotifyClientSecret) }
    var soundcloudKey by remember { mutableStateOf(settings.soundcloudClientId) }
    var fmaKey by remember { mutableStateOf(settings.fmaApiKey) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = BackupManager.export(context, uri)
                Toast.makeText(
                    context,
                    result.fold({ "$it elementos exportados" }, { "Error al exportar: ${it.message}" }),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = BackupManager.import(context, uri)
                Toast.makeText(
                    context,
                    result.fold({ "$it elementos restaurados" }, { "Error al importar: ${it.message}" }),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButtonBack { navController.popBackStack() }
                Text("Ajustes", style = MaterialTheme.typography.titleLarge)
            }
        }

        // ---------------------------------------------------------- appearance
        item {
            SettingsSection("Apariencia") {
                SwitchRow(
                    title = "Tema AMOLED",
                    subtitle = "Fondo negro puro para ahorrar batería",
                    checked = settings.amoled,
                    onCheckedChange = { scope.launch { container.settingsStore.setAmoled(it) } }
                )
                Text(
                    "Color de acento",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf(
                        0xFFFF2D87, 0xFFB39DFF, 0xFF00D2FF,
                        0xFF38EF7D, 0xFFFF8A3D, 0xFFF4F0FA
                    ).forEach { hex ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable {
                                    scope.launch { container.settingsStore.setAccent(hex) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (settings.accent == hex) {
                                Text("✓", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                SwitchRow(
                    title = "Animaciones",
                    subtitle = "Transiciones y portada animada",
                    checked = settings.animations,
                    onCheckedChange = { scope.launch { container.settingsStore.setAnimations(it) } }
                )
                SwitchRow(
                    title = "Portadas animadas",
                    subtitle = "Movimiento sutil en el reproductor",
                    checked = settings.animatedArtwork,
                    onCheckedChange = { scope.launch { container.settingsStore.setAnimatedArtwork(it) } }
                )
                SwitchRow(
                    title = "Desactivar efectos de mezcla",
                    subtitle = "Modo simple para teléfonos con poca potencia",
                    checked = settings.disableBlend,
                    onCheckedChange = { scope.launch { container.settingsStore.setDisableBlend(it) } }
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { playerThemeMenu = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Tema del reproductor", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            settings.playerTheme,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Text("\u203A", style = MaterialTheme.typography.titleLarge)
                        DropdownMenu(expanded = playerThemeMenu, onDismissRequest = { playerThemeMenu = false }) {
                            listOf("default", "simple", "legacy").forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(value) },
                                    onClick = {
                                        playerThemeMenu = false
                                        scope.launch { container.settingsStore.setPlayerTheme(value) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // --------------------------------------------------------- reproduction
        item {
            SettingsSection("Reproducción") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { qualityMenu = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Calidad de streaming", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            qualityLabel(settings.audioQuality),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Text("\u203A", style = MaterialTheme.typography.titleLarge)
                        DropdownMenu(expanded = qualityMenu, onDismissRequest = { qualityMenu = false }) {
                            listOf("auto", "high", "data").forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(qualityLabel(value)) },
                                    onClick = {
                                        qualityMenu = false
                                        scope.launch {
                                            container.settingsStore.setAudioQuality(value)
                                            Toast.makeText(
                                                context,
                                                "Se aplicará a Jamendo; Audius entrega un único flujo.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { cellularQualityMenu = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Calidad con datos móviles", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            qualityLabel(settings.audioQualityCellular),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Text("\u203A", style = MaterialTheme.typography.titleLarge)
                        DropdownMenu(expanded = cellularQualityMenu, onDismissRequest = { cellularQualityMenu = false }) {
                            listOf("auto", "high", "data").forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(qualityLabel(value)) },
                                    onClick = {
                                        cellularQualityMenu = false
                                        scope.launch { container.settingsStore.setAudioQualityCellular(value) }
                                    }
                                )
                            }
                        }
                    }
                }
                SwitchRow(
                    title = "Reproducción automática",
                    subtitle = "Continúa con canciones similares al terminar la cola",
                    checked = settings.autoPlay,
                    onCheckedChange = { scope.launch { container.settingsStore.setAutoPlay(it) } }
                )
                SwitchRow(
                    title = "Sin pausas entre canciones",
                    subtitle = "Gapless cuando el formato lo permite",
                    checked = settings.gapless,
                    onCheckedChange = { scope.launch { container.settingsStore.setGapless(it) } }
                )
                SwitchRow(
                    title = "Saltar silencios",
                    subtitle = "Recorta pausas largas entre pistas (como BitChord)",
                    checked = settings.skipSilence,
                    onCheckedChange = { scope.launch { container.settingsStore.setSkipSilence(it) } }
                )
                SwitchRow(
                    title = "Audio espacial",
                    subtitle = "Amplía el estéreo para audífonos",
                    checked = settings.spatialAudio,
                    onCheckedChange = { scope.launch { container.settingsStore.setSpatialAudio(it) } }
                )
                Text(
                    "Velocidad: ${"%.2f".format(settings.playbackSpeed)}x",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Slider(
                    value = settings.playbackSpeed,
                    onValueChange = { scope.launch { container.settingsStore.setPlaybackSpeed(it) } },
                    valueRange = 0.5f..2.0f,
                    steps = 6
                )
                Text(
                    "Crossfade: ${settings.crossfadeSeconds} s",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    "Fundido de salida y entrada entre canciones. Android no permite mezclar dos pistas simultáneas sin un motor propio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.crossfadeSeconds.toFloat(),
                    onValueChange = { scope.launch { container.settingsStore.setCrossfade(it.toInt()) } },
                    valueRange = 0f..12f,
                    steps = 11
                )
                SwitchRow(
                    title = "Normalización de volumen",
                    subtitle = "Iguala el nivel entre canciones",
                    checked = settings.normalizeVolume,
                    onCheckedChange = { scope.launch { container.settingsStore.setNormalize(it) } }
                )
                SwitchRow(
                    title = "Modo DJ Livi",
                    subtitle = "Anuncia las canciones por voz y mezcla con crossfade",
                    checked = settings.djMode,
                    onCheckedChange = { scope.launch { container.settingsStore.setDjMode(it) } }
                )
            }
        }

        // ---------------------------------------------------------------- audio
        item {
            SettingsSection("Audio") {
                SettingsAction(
                    icon = Icons.Rounded.Equalizer,
                    title = "Ecualizador y efectos",
                    subtitle = "5–10 bandas reales, graves, virtualizador y normalización"
                ) { navController.navigate(Routes.EQUALIZER) }
                SwitchRow(
                    title = "Optimización para audífonos",
                    subtitle = "Ajusta graves y espacialidad para auriculares",
                    checked = settings.headphoneOptimization,
                    onCheckedChange = { scope.launch { container.settingsStore.setHeadphoneOptimization(it) } }
                )
                SwitchRow(
                    title = "Visualizador en portada",
                    subtitle = "Muestra animación con el audio",
                    checked = settings.showVisualizer,
                    onCheckedChange = { scope.launch { container.settingsStore.setShowVisualizer(it) } }
                )
                SwitchRow(
                    title = "Preferir DAC USB",
                    subtitle = "Usa la salida USB cuando esté disponible",
                    checked = settings.preferUsbDac,
                    onCheckedChange = { scope.launch { container.settingsStore.setPreferUsbDac(it) } }
                )
            }
        }

        // ---------------------------------------------------------------- data
        item {
            SettingsSection("Datos y almacenamiento") {
                SwitchRow(
                    title = "Descargar solo mediante Wi-Fi",
                    subtitle = "WorkManager espera una red no medida",
                    checked = settings.wifiOnlyDownloads,
                    onCheckedChange = { scope.launch { container.settingsStore.setWifiOnlyDownloads(it) } }
                )
                SwitchRow(
                    title = "Permitir descargas con datos móviles",
                    subtitle = "Consume tu tarifa de datos",
                    checked = settings.mobileDataDownloads,
                    onCheckedChange = { scope.launch { container.settingsStore.setMobileDownloads(it) } }
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { downloadQualityMenu = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Calidad de descarga", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            settings.downloadQuality,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Text("\u203A", style = MaterialTheme.typography.titleLarge)
                        DropdownMenu(expanded = downloadQualityMenu, onDismissRequest = { downloadQualityMenu = false }) {
                            listOf("low", "medium", "high").forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(value) },
                                    onClick = {
                                        downloadQualityMenu = false
                                        scope.launch { container.settingsStore.setDownloadQuality(value) }
                                    }
                                )
                            }
                        }
                    }
                }
                SettingsAction(
                    icon = Icons.Rounded.Download,
                    title = "Gestionar descargas",
                    subtitle = "${formatBytes(downloadedBytes)} en el dispositivo"
                ) { navController.navigate(Routes.DOWNLOADS) }
                SettingsAction(
                    icon = Icons.Rounded.MusicNote,
                    title = "Escanear música del teléfono",
                    subtitle = "Añade archivos de MediaStore a tu biblioteca"
                ) {
                    scope.launch {
                        val count = container.repository.scanLocal()
                        Toast.makeText(context, "$count canciones encontradas", Toast.LENGTH_SHORT).show()
                    }
                }
                SettingsAction(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Limpiar caché",
                    subtitle = formatBytes(cacheSize)
                ) {
                    context.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
                    cacheSize = dirSize(context.cacheDir)
                    Toast.makeText(context, "Caché eliminada", Toast.LENGTH_SHORT).show()
                }
                SettingsAction(
                    icon = Icons.Rounded.BarChart,
                    title = "Estadísticas de reproducción",
                    subtitle = "Tiempo escuchado y artistas favoritos"
                ) { navController.navigate(Routes.STATS) }
            }
        }

        // -------------------------------------------------------- notifications
        item {
            SettingsSection("Notificaciones") {
                SwitchRow(
                    title = "Mostrar portada en la notificación",
                    subtitle = "Se aplica a las siguientes canciones que reproduzcas",
                    checked = settings.notificationArtwork,
                    onCheckedChange = { scope.launch { container.settingsStore.setNotificationArtwork(it) } }
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Controles multimedia", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Activos mediante MediaSession: pantalla de bloqueo, auriculares, Bluetooth y Android Auto. El sistema decide su visibilidad.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ------------------------------------------------------------ privacy
        item {
            SettingsSection("Privacidad") {
                SettingsAction(
                    icon = Icons.Rounded.FileUpload,
                    title = "Exportar biblioteca",
                    subtitle = "Listas y favoritos en un archivo JSON"
                ) { exportLauncher.launch("lumi-music-backup.json") }
                SettingsAction(
                    icon = Icons.Rounded.FileDownload,
                    title = "Restaurar biblioteca",
                    subtitle = "Importa un respaldo JSON"
                ) { importLauncher.launch(arrayOf("application/json", "text/plain")) }
                SettingsAction(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Borrar historial de escucha",
                    subtitle = "Elimina las reproducciones guardadas"
                ) {
                    scope.launch {
                        container.repository.clearAllHistory()
                        Toast.makeText(context, "Historial borrado", Toast.LENGTH_SHORT).show()
                    }
                }
                SettingsAction(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Borrar búsquedas recientes",
                    subtitle = "Elimina el historial de búsquedas"
                ) {
                    scope.launch {
                        container.repository.clearSearchHistory()
                        Toast.makeText(context, "Búsquedas borradas", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // ---------------------------------------------------------- content
        item {
            SettingsSection("Contenido") {
                SwitchRow(
                    title = "Transición de portada",
                    subtitle = "Mezcla la carátula entre canciones (estilo BitChord)",
                    checked = settings.artTransition,
                    onCheckedChange = { scope.launch { container.settingsStore.setArtTransition(it) } }
                )
                SwitchRow(
                    title = "Transición en mini-reproductor",
                    subtitle = "Anima la carátula del mini-player",
                    checked = settings.miniPlayerArtTransition,
                    onCheckedChange = { scope.launch { container.settingsStore.setMiniPlayerArtTransition(it) } }
                )
                SwitchRow(
                    title = "Preferir audio lossless/HQ",
                    subtitle = "Solicita la mejor calidad disponible al proveedor",
                    checked = settings.losslessPreferred,
                    onCheckedChange = { scope.launch { container.settingsStore.setLosslessPreferred(it) } }
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { outputPcmMenu = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Salida PCM", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            settings.outputPcmMode,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Text("\u203A", style = MaterialTheme.typography.titleLarge)
                        DropdownMenu(expanded = outputPcmMenu, onDismissRequest = { outputPcmMenu = false }) {
                            listOf("pcm16", "pcm24", "pcm32").forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(value) },
                                    onClick = {
                                        outputPcmMenu = false
                                        scope.launch { container.settingsStore.setOutputPcmMode(value) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------------------------------------------------------- lyrics
        item {
            SettingsSection("Letras") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { lyricSourceMenu = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Fuente de letras", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            settings.lyricSource,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Text("\u203A", style = MaterialTheme.typography.titleLarge)
                        DropdownMenu(expanded = lyricSourceMenu, onDismissRequest = { lyricSourceMenu = false }) {
                            listOf("lrclib").forEach { value ->
                                DropdownMenuItem(
                                    text = { Text(value) },
                                    onClick = {
                                        lyricSourceMenu = false
                                        scope.launch { container.settingsStore.setLyricSource(value) }
                                    }
                                )
                            }
                        }
                    }
                }
                Text(
                    "Solo LRCLIB por ahora (letras con licencia).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------------------------------------------------------- storage
        item {
            SettingsSection("Almacenamiento") {
                Text(
                    "Límite de caché: ${settings.cacheLimitMb} MB",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Slider(
                    value = settings.cacheLimitMb.toFloat(),
                    onValueChange = { scope.launch { container.settingsStore.setCacheLimitMb(it.toInt()) } },
                    valueRange = 128f..4096f,
                    steps = 15
                )
                SettingsAction(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Limpiar caché",
                    subtitle = "Libera espacio de archivos temporales"
                ) {
                    scope.launch {
                        context.cacheDir.deleteRecursively()
                        context.cacheDir.mkdirs()
                        cacheSize = dirSize(context.cacheDir)
                        Toast.makeText(context, "Caché limpiada", Toast.LENGTH_SHORT).show()
                    }
                }
                Text(
                    "Caché actual: ${formatBytes(cacheSize)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------------------------------------------------------- providers
        item {
            SettingsSection("Proveedores de música") {
                Text(
                    "Audius (activo): catálogo abierto, sin clave. Los artistas publican su propio audio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Jamendo (opcional): crea una cuenta gratuita en devportal.jamendo.com y pega tu client_id para música con licencia Creative Commons.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = jamendoKey,
                    onValueChange = { jamendoKey = it },
                    label = { Text("Jamendo client_id") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row {
                    TextButton(onClick = {
                        scope.launch {
                            container.settingsStore.setJamendoClientId(jamendoKey.trim())
                            Toast.makeText(context, "Clave guardada", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Guardar") }
                    TextButton(onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://devportal.jamendo.com/")
                        )
                        runCatching { context.startActivity(intent) }
                    }) { Text("Abrir portal") }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Deezer (activo): previews de 30 s de música comercial con licencia. Sin clave.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Spotify (opcional): crea una app gratuita en developer.spotify.com y pega client_id + client_secret para previews de 30 s de música comercial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = spotifyId,
                    onValueChange = { spotifyId = it },
                    label = { Text("Spotify client_id") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = spotifySecret,
                    onValueChange = { spotifySecret = it },
                    label = { Text("Spotify client_secret") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row {
                    TextButton(onClick = {
                        scope.launch {
                            container.settingsStore.setSpotifyClientId(spotifyId.trim())
                            container.settingsStore.setSpotifyClientSecret(spotifySecret.trim())
                            Toast.makeText(context, "Claves guardadas", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Guardar") }
                    TextButton(onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://developer.spotify.com/dashboard")
                        )
                        runCatching { context.startActivity(intent) }
                    }) { Text("Abrir portal") }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "SoundCloud (opcional): crea una app en soundcloud.com/you/apps y pega tu client_id para pistas con licencia (algunas completas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = soundcloudKey,
                    onValueChange = { soundcloudKey = it },
                    label = { Text("SoundCloud client_id") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row {
                    TextButton(onClick = {
                        scope.launch {
                            container.settingsStore.setSoundcloudClientId(soundcloudKey.trim())
                            Toast.makeText(context, "Clave guardada", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Guardar") }
                    TextButton(onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://soundcloud.com/you/apps")
                        )
                        runCatching { context.startActivity(intent) }
                    }) { Text("Abrir portal") }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Free Music Archive (opcional): crea una cuenta en freemusicarchive.org y pega tu api_key para música con licencia CC (pistas completas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = fmaKey,
                    onValueChange = { fmaKey = it },
                    label = { Text("FMA api_key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row {
                    TextButton(onClick = {
                        scope.launch {
                            container.settingsStore.setFmaApiKey(fmaKey.trim())
                            Toast.makeText(context, "Clave guardada", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Guardar") }
                    TextButton(onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://freemusicarchive.org/api")
                        )
                        runCatching { context.startActivity(intent) }
                    }) { Text("Abrir portal") }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Internet Archive y Radio Browser: activos sin clave (dominio público / emisoras en vivo).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsSection("Acerca de") {
                Text("Lumi Music 1.0.0", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Reproductor Android con Media3/ExoPlayer, Room, DataStore, WorkManager y MediaSession.\nCatálogo: Audius + Deezer (previews) + Jamendo/Spotify opcionales. Letras: LRCLIB.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "No se extrae audio de YouTube ni de Spotify. Solo se reproducen fuentes que publican su audio para streaming público.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun IconButtonBack(onClick: () -> Unit) {
    androidx.compose.material3.IconButton(onClick = onClick) {
        Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver")
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    SectionHeader(title = title)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "settingsScale"
    )
    Row(
        Modifier
            .scale(scale)
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun qualityLabel(value: String): String = when (value) {
    "high" -> "Alta (mejor calidad)"
    "data" -> "Ahorro de datos"
    else -> "Automática"
}

private fun dirSize(dir: File): Long {
    if (!dir.exists()) return 0
    return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}
