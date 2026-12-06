package com.lumi.music.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lumi.music.AppContainer
import com.lumi.music.data.BackupManager
import com.lumi.music.data.LumiSettings
import com.lumi.music.ui.Routes
import com.lumi.music.ui.components.ChoiceDialog
import com.lumi.music.ui.components.LargeTitle
import com.lumi.music.ui.components.LumiCard
import com.lumi.music.ui.components.LumiSlider
import com.lumi.music.ui.components.LumiTopBar
import com.lumi.music.ui.components.ProfileAvatar
import com.lumi.music.ui.components.SettingsDivider
import com.lumi.music.ui.components.SettingsGroup
import com.lumi.music.ui.components.SettingsRow
import com.lumi.music.ui.components.SettingsToggleRow
import com.lumi.music.ui.components.formatBytes
import kotlinx.coroutines.launch
import java.io.File

private data class ChoiceSpec(
    val title: String,
    val options: List<Pair<String, String>>,
    val selected: String?,
    val onPick: (String) -> Unit
)

private data class SettingsEntry(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val subtitle: String? = null
)

@Composable
fun SettingsScreen(
    navController: NavHostController,
    container: AppContainer,
    section: String? = null
) {
    if (section == null) {
        SettingsHub(navController, container)
    } else {
        SettingsDetail(navController, container, section)
    }
}

@Composable
private fun SettingsHub(navController: NavHostController, container: AppContainer) {
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())

    val groups = listOf(
        "CUENTA" to listOf(
            SettingsEntry("account", "Cuenta", Icons.Rounded.AccountCircle, "Perfil y sincronización")
        ),
        "AUDIO" to listOf(
            SettingsEntry("audio", "Calidad de audio", Icons.Rounded.GraphicEq, "Streaming y salida"),
            SettingsEntry("playback", "Reproducción", Icons.Rounded.PlayCircle, "Cola, fundidos y velocidad"),
            SettingsEntry("downloads", "Descargas", Icons.Rounded.Download, "Sin conexión y datos")
        ),
        "CONTENIDO" to listOf(
            SettingsEntry("content", "Preferencias de contenido", Icons.Rounded.Tune, "Portadas, transiciones y visualizador"),
            SettingsEntry("lyrics", "Letras", Icons.Rounded.Lyrics, "Fuente y sincronización"),
            SettingsEntry("providers", "Proveedores de música", Icons.Rounded.Key, "Claves opcionales")
        ),
        "PERSONALIZACIÓN" to listOf(
            SettingsEntry("appearance", "Apariencia", Icons.Rounded.Palette, "Tema, color y movimiento"),
            SettingsEntry("performance", "Rendimiento", Icons.Rounded.Speed, "Efectos y fluidez"),
            SettingsEntry("local", "Música local", Icons.Rounded.Folder, "Archivos del dispositivo")
        ),
        "DATOS" to listOf(
            SettingsEntry("storage", "Almacenamiento", Icons.Rounded.SdStorage, "Caché y descargas"),
            SettingsEntry("data", "Tus datos", Icons.Rounded.Shield, "Respaldo e historial"),
            SettingsEntry("misc", "Varios", Icons.Rounded.MoreHoriz, "Notificaciones y letras"),
            SettingsEntry("about", "Acerca de", Icons.Rounded.Info, "Versión y licencias")
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item { LumiTopBar(onBack = { navController.popBackStack() }) }
        item { LargeTitle("Ajustes") }

        item {
            LumiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                onClick = { navController.navigate(Routes.settingsSection("account")) }
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(settings.profileName, size = 50.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(settings.profileName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Perfil local · sin cuenta en la nube",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        groups.forEach { (header, entries) ->
            item {
                SettingsGroup(header = header) {
                    entries.forEachIndexed { index, entry ->
                        if (index > 0) SettingsDivider()
                        SettingsRow(
                            icon = entry.icon,
                            title = entry.title,
                            subtitle = entry.subtitle,
                            onClick = { navController.navigate(Routes.settingsSection(entry.key)) }
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Ecualizador y efectos",
                    subtitle = "5–10 bandas reales, graves y virtualizador",
                    onClick = { navController.navigate(Routes.EQUALIZER) }
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.BarChart,
                    title = "Estadísticas de reproducción",
                    subtitle = "Tiempo escuchado y artistas favoritos",
                    onClick = { navController.navigate(Routes.STATS) }
                )
            }
        }

        item {
            Text(
                "Lumi Music 1.0.0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsDetail(
    navController: NavHostController,
    container: AppContainer,
    section: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())
    val downloadedBytes by container.repository.downloadedBytes.collectAsStateWithLifecycle(initialValue = 0L)
    var cacheSize by remember { mutableStateOf(dirSize(context.cacheDir)) }
    var choice by remember { mutableStateOf<ChoiceSpec?>(null) }
    var renameOpen by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf(settings.profileName) }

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

    val title = when (section) {
        "account" -> "Cuenta"
        "audio" -> "Calidad de audio"
        "playback" -> "Reproducción"
        "downloads" -> "Descargas"
        "content" -> "Contenido"
        "lyrics" -> "Letras"
        "providers" -> "Proveedores"
        "appearance" -> "Apariencia"
        "performance" -> "Rendimiento"
        "local" -> "Música local"
        "storage" -> "Almacenamiento"
        "data" -> "Tus datos"
        "misc" -> "Varios"
        "about" -> "Acerca de"
        else -> "Ajustes"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item { LumiTopBar(onBack = { navController.popBackStack() }) }
        item { LargeTitle(title) }

        when (section) {
            "account" -> {
                item {
                    SettingsGroup(header = "Perfil") {
                        SettingsRow(
                            leading = { ProfileAvatar(settings.profileName, size = 42.dp) },
                            title = settings.profileName,
                            subtitle = "Nombre visible en este dispositivo",
                            value = "Editar",
                            onClick = {
                                draftName = settings.profileName
                                renameOpen = true
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.AccountCircle,
                            title = "Cuenta de Google",
                            subtitle = "Requiere google-services.json y un client ID de OAuth. Lumi no simula el inicio de sesión.",
                            value = "No configurada"
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Shield,
                            title = "Sincronización",
                            subtitle = "Biblioteca y listas se guardan en este teléfono. La nube se activará al configurar Firebase."
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Fuentes activas") {
                        SettingsRow(
                            icon = Icons.Rounded.MusicNote,
                            title = "Audius · Deezer",
                            subtitle = "Catálogo abierto y previews de 30 s",
                            value = "Activo"
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Lyrics,
                            title = "LRCLIB",
                            subtitle = "Letras con licencia",
                            value = "Activo"
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Key,
                            title = "Claves opcionales",
                            subtitle = "Jamendo, Spotify, SoundCloud y FMA",
                            onClick = { navController.navigate(Routes.settingsSection("providers")) }
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Historial", footer = "Se borra solo lo guardado en este dispositivo.") {
                        SettingsRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Borrar historial de escucha",
                            onClick = {
                                scope.launch {
                                    container.repository.clearAllHistory()
                                    Toast.makeText(context, "Historial borrado", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Borrar búsquedas recientes",
                            onClick = {
                                scope.launch {
                                    container.repository.clearSearchHistory()
                                    Toast.makeText(context, "Búsquedas borradas", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }

            "audio" -> {
                item {
                    SettingsGroup(
                        header = "Streaming",
                        footer = "Audius entrega un único flujo; Jamendo respeta la calidad elegida."
                    ) {
                        SettingsRow(
                            title = "Calidad en Wi-Fi",
                            value = qualityLabel(settings.audioQuality),
                            onClick = {
                                choice = ChoiceSpec(
                                    "Calidad en Wi-Fi",
                                    qualityOptions,
                                    settings.audioQuality
                                ) { scope.launch { container.settingsStore.setAudioQuality(it) } }
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Calidad con datos móviles",
                            value = qualityLabel(settings.audioQualityCellular),
                            onClick = {
                                choice = ChoiceSpec(
                                    "Calidad con datos móviles",
                                    qualityOptions,
                                    settings.audioQualityCellular
                                ) { scope.launch { container.settingsStore.setAudioQualityCellular(it) } }
                            }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Preferir lossless/HQ",
                            subtitle = "Solicita la mejor calidad disponible al proveedor",
                            checked = settings.losslessPreferred,
                            onCheckedChange = { scope.launch { container.settingsStore.setLosslessPreferred(it) } }
                        )
                    }
                }
                item {
                    SettingsGroup(
                        header = "Salida",
                        footer = "La salida real depende del DAC y de los auriculares conectados; Android decide el formato final."
                    ) {
                        SettingsRow(
                            title = "Formato PCM",
                            value = settings.outputPcmMode.uppercase(),
                            onClick = {
                                choice = ChoiceSpec(
                                    "Formato PCM",
                                    listOf("pcm16" to "16 bits", "pcm24" to "24 bits", "pcm32" to "32 bits"),
                                    settings.outputPcmMode
                                ) { scope.launch { container.settingsStore.setOutputPcmMode(it) } }
                            }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Preferir DAC USB",
                            subtitle = "Usa la salida USB cuando esté disponible",
                            checked = settings.preferUsbDac,
                            onCheckedChange = { scope.launch { container.settingsStore.setPreferUsbDac(it) } }
                        )
                    }
                }
                item {
                    SettingsGroup {
                        SettingsRow(
                            icon = Icons.Rounded.Equalizer,
                            title = "Ecualizador y efectos",
                            subtitle = "Bandas, graves y virtualizador",
                            onClick = { navController.navigate(Routes.EQUALIZER) }
                        )
                    }
                }
            }

            "playback" -> {
                item {
                    SettingsGroup(header = "Cola") {
                        SettingsToggleRow(
                            title = "Reproducción automática",
                            subtitle = "Continúa con canciones similares al terminar la cola",
                            checked = settings.autoPlay,
                            onCheckedChange = { scope.launch { container.settingsStore.setAutoPlay(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Sin pausas entre canciones",
                            subtitle = "Gapless cuando el formato lo permite",
                            checked = settings.gapless,
                            onCheckedChange = { scope.launch { container.settingsStore.setGapless(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Saltar silencios",
                            checked = settings.skipSilence,
                            onCheckedChange = { scope.launch { container.settingsStore.setSkipSilence(it) } }
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Mezcla") {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(Modifier.fillMaxWidth()) {
                                Text("Velocidad", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "%.2f×".format(settings.playbackSpeed),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LumiSlider(
                                value = settings.playbackSpeed,
                                onValueChange = { scope.launch { container.settingsStore.setPlaybackSpeed(it) } },
                                valueRange = 0.5f..2.0f
                            )
                        }
                        SettingsDivider()
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(Modifier.fillMaxWidth()) {
                                Text("Crossfade", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${settings.crossfadeSeconds} s",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "Fundido de salida y entrada entre canciones.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            LumiSlider(
                                value = settings.crossfadeSeconds.toFloat(),
                                onValueChange = { scope.launch { container.settingsStore.setCrossfade(it.toInt()) } },
                                valueRange = 0f..12f
                            )
                        }
                    }
                }
                item {
                    SettingsGroup(header = "Procesado") {
                        SettingsToggleRow(
                            title = "Normalización de volumen",
                            subtitle = "Iguala el nivel entre canciones",
                            checked = settings.normalizeVolume,
                            onCheckedChange = { scope.launch { container.settingsStore.setNormalize(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Audio espacial",
                            subtitle = "Amplía el estéreo para audífonos",
                            checked = settings.spatialAudio,
                            onCheckedChange = { scope.launch { container.settingsStore.setSpatialAudio(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Optimización para audífonos",
                            checked = settings.headphoneOptimization,
                            onCheckedChange = { scope.launch { container.settingsStore.setHeadphoneOptimization(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Modo DJ Livi",
                            subtitle = "Anuncia las canciones por voz y mezcla con crossfade",
                            checked = settings.djMode,
                            onCheckedChange = { scope.launch { container.settingsStore.setDjMode(it) } }
                        )
                    }
                }
            }

            "downloads" -> {
                item {
                    SettingsGroup(
                        header = "Descargas sin conexión",
                        footer = "Las descargas se gestionan con WorkManager y respetan la red elegida."
                    ) {
                        SettingsToggleRow(
                            title = "Solo mediante Wi-Fi",
                            checked = settings.wifiOnlyDownloads,
                            onCheckedChange = { scope.launch { container.settingsStore.setWifiOnlyDownloads(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Permitir datos móviles",
                            subtitle = "Consume tu tarifa de datos",
                            checked = settings.mobileDataDownloads,
                            onCheckedChange = { scope.launch { container.settingsStore.setMobileDownloads(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Descargar favoritos automáticamente",
                            checked = settings.autoDownloadFavorites,
                            onCheckedChange = { scope.launch { container.settingsStore.setAutoDownloadFavorites(it) } }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Calidad de descarga",
                            value = settings.downloadQuality,
                            onClick = {
                                choice = ChoiceSpec(
                                    "Calidad de descarga",
                                    listOf("low" to "Baja", "medium" to "Media", "high" to "Alta"),
                                    settings.downloadQuality
                                ) { scope.launch { container.settingsStore.setDownloadQuality(it) } }
                            }
                        )
                    }
                }
                item {
                    SettingsGroup {
                        SettingsRow(
                            icon = Icons.Rounded.Download,
                            title = "Gestionar descargas",
                            subtitle = "${formatBytes(downloadedBytes)} en el dispositivo",
                            onClick = { navController.navigate(Routes.DOWNLOADS) }
                        )
                    }
                }
            }

            "content" -> {
                item {
                    SettingsGroup(
                        header = "Portadas y movimiento",
                        footer = "Las transiciones solo se aplican cuando el reproductor cambia de canción."
                    ) {
                        SettingsToggleRow(
                            title = "Transición de portada",
                            checked = settings.artTransition,
                            onCheckedChange = { scope.launch { container.settingsStore.setArtTransition(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Transición en mini reproductor",
                            checked = settings.miniPlayerArtTransition,
                            onCheckedChange = { scope.launch { container.settingsStore.setMiniPlayerArtTransition(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Portada animada",
                            subtitle = "Movimiento sutil en el reproductor",
                            checked = settings.animatedArtwork,
                            onCheckedChange = { scope.launch { container.settingsStore.setAnimatedArtwork(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Visualizador",
                            subtitle = "Animación con el audio en la portada",
                            checked = settings.showVisualizer,
                            onCheckedChange = { scope.launch { container.settingsStore.setShowVisualizer(it) } }
                        )
                    }
                }
            }

            "lyrics" -> {
                item {
                    SettingsGroup(
                        header = "Letras",
                        footer = "LRCLIB ofrece letras sincronizadas y de texto con licencia. No se extraen letras de otros servicios."
                    ) {
                        SettingsRow(
                            title = "Fuente de letras",
                            value = settings.lyricSource,
                            onClick = {
                                choice = ChoiceSpec(
                                    "Fuente de letras",
                                    listOf("lrclib" to "LRCLIB"),
                                    settings.lyricSource
                                ) { scope.launch { container.settingsStore.setLyricSource(it) } }
                            }
                        )
                    }
                }
            }

            "providers" -> {
                item { ProviderKeys(container, settings) }
            }

            "appearance" -> {
                item {
                    SettingsGroup(header = "Tema") {
                        SettingsToggleRow(
                            title = "Tema AMOLED",
                            subtitle = "Fondo negro puro para ahorrar batería",
                            checked = settings.amoled,
                            onCheckedChange = { scope.launch { container.settingsStore.setAmoled(it) } }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Tema del reproductor",
                            value = settings.playerTheme,
                            onClick = {
                                choice = ChoiceSpec(
                                    "Tema del reproductor",
                                    listOf("default" to "Lumi", "simple" to "Simple", "legacy" to "Clásico"),
                                    settings.playerTheme
                                ) { scope.launch { container.settingsStore.setPlayerTheme(it) } }
                            }
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Color de acento", footer = "El blanco se usa en toda la interfaz; el acento tiñe la marca y los detalles.") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            listOf(
                                0xFF19E6FF, 0xFFFFFFFF, 0xFFB39DFF,
                                0xFFFF453A, 0xFF30D158, 0xFFFF9F0A
                            ).forEach { hex ->
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (settings.accent == hex) 2.dp else 0.5.dp,
                                            color = if (settings.accent == hex) Color.White
                                            else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            scope.launch { container.settingsStore.setAccent(hex) }
                                        }
                                )
                            }
                        }
                    }
                }
                item {
                    SettingsGroup(header = "Movimiento") {
                        SettingsToggleRow(
                            title = "Animaciones",
                            subtitle = "Transiciones y portada animada",
                            checked = settings.animations,
                            onCheckedChange = { scope.launch { container.settingsStore.setAnimations(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Desactivar efectos de mezcla",
                            subtitle = "Modo simple para teléfonos con poca potencia",
                            checked = settings.disableBlend,
                            onCheckedChange = { scope.launch { container.settingsStore.setDisableBlend(it) } }
                        )
                    }
                }
            }

            "performance" -> {
                item {
                    SettingsGroup(
                        header = "Fluidez",
                        footer = "El Galaxy S10+ admite todos los efectos; si notas tirones, desactiva el desenfoque."
                    ) {
                        SettingsToggleRow(
                            title = "Reducir efectos y desenfoque",
                            checked = settings.disableBlend,
                            onCheckedChange = { scope.launch { container.settingsStore.setDisableBlend(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Animaciones",
                            checked = settings.animations,
                            onCheckedChange = { scope.launch { container.settingsStore.setAnimations(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Visualizador",
                            checked = settings.showVisualizer,
                            onCheckedChange = { scope.launch { container.settingsStore.setShowVisualizer(it) } }
                        )
                    }
                }
            }

            "local" -> {
                item {
                    SettingsGroup(
                        header = "Música del teléfono",
                        footer = "Lumi lee los archivos de audio de MediaStore y los añade a tu biblioteca. No se sube nada a internet."
                    ) {
                        SettingsRow(
                            icon = Icons.Rounded.MusicNote,
                            title = "Escanear música",
                            subtitle = "Añade archivos locales a la biblioteca",
                            onClick = {
                                scope.launch {
                                    val count = container.repository.scanLocal()
                                    Toast.makeText(
                                        context,
                                        "$count canciones encontradas",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Folder,
                            title = "Carpetas",
                            subtitle = "MediaStore organiza por canciones, álbumes y artistas"
                        )
                    }
                }
            }

            "storage" -> {
                item {
                    SettingsGroup(header = "Caché", footer = "Caché actual: ${formatBytes(cacheSize)}") {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(Modifier.fillMaxWidth()) {
                                Text("Límite de caché", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${settings.cacheLimitMb} MB",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LumiSlider(
                                value = settings.cacheLimitMb.toFloat(),
                                onValueChange = { scope.launch { container.settingsStore.setCacheLimitMb(it.toInt()) } },
                                valueRange = 128f..4096f
                            )
                        }
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Limpiar caché",
                            subtitle = formatBytes(cacheSize),
                            onClick = {
                                context.cacheDir.deleteRecursively()
                                context.cacheDir.mkdirs()
                                cacheSize = dirSize(context.cacheDir)
                                Toast.makeText(context, "Caché limpiada", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Descargas") {
                        SettingsRow(
                            icon = Icons.Rounded.Download,
                            title = "Gestionar descargas",
                            subtitle = "${formatBytes(downloadedBytes)} en el dispositivo",
                            onClick = { navController.navigate(Routes.DOWNLOADS) }
                        )
                    }
                }
            }

            "data" -> {
                item {
                    SettingsGroup(
                        header = "Respaldo",
                        footer = "El respaldo incluye listas y favoritos en JSON. No contiene audio."
                    ) {
                        SettingsRow(
                            icon = Icons.Rounded.FileUpload,
                            title = "Exportar biblioteca",
                            onClick = { exportLauncher.launch("lumi-music-backup.json") }
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.FileDownload,
                            title = "Restaurar biblioteca",
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Borrar") {
                        SettingsRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Borrar historial de escucha",
                            onClick = {
                                scope.launch {
                                    container.repository.clearAllHistory()
                                    Toast.makeText(context, "Historial borrado", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Borrar búsquedas recientes",
                            onClick = {
                                scope.launch {
                                    container.repository.clearSearchHistory()
                                    Toast.makeText(context, "Búsquedas borradas", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }

            "misc" -> {
                item {
                    SettingsGroup(header = "Notificaciones", footer = "Los controles usan MediaSession: pantalla de bloqueo, auriculares, Bluetooth y Android Auto.") {
                        SettingsToggleRow(
                            title = "Portada en la notificación",
                            subtitle = "Se aplica a las siguientes canciones",
                            checked = settings.notificationArtwork,
                            onCheckedChange = { scope.launch { container.settingsStore.setNotificationArtwork(it) } }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Controles en pantalla de bloqueo",
                            checked = settings.lockScreenControls,
                            onCheckedChange = { scope.launch { container.settingsStore.setLockScreenControls(it) } }
                        )
                    }
                }
                item {
                    SettingsGroup {
                        SettingsRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Permisos de notificación",
                            subtitle = "Android 13 o superior requiere POST_NOTIFICATIONS",
                            onClick = {
                                val intent = Intent(
                                    android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).putExtra(
                                    android.provider.Settings.EXTRA_APP_PACKAGE,
                                    context.packageName
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }

            "about" -> {
                item {
                    SettingsGroup(header = "Lumi Music") {
                        SettingsRow(
                            title = "Versión",
                            value = "1.0.0"
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Motor",
                            subtitle = "Kotlin · Jetpack Compose · Media3/ExoPlayer · Room · WorkManager"
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Catálogo",
                            subtitle = "Audius, Deezer (previews), Internet Archive, Radio Browser y claves opcionales de Jamendo, Spotify, SoundCloud y FMA."
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Letras",
                            subtitle = "LRCLIB"
                        )
                    }
                }
                item {
                    SettingsGroup(header = "Licencias", footer = "Este proyecto no incluye código propietario de BitChord ni claves de terceros.") {
                        SettingsRow(
                            title = "Código abierto",
                            subtitle = "Media3, Compose, Room, Coil, Retrofit y OkHttp bajo licencias Apache/MIT.",
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/jxseph17/Lumi-Music")
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Música",
                            subtitle = "Solo se reproduce audio publicado para streaming; no se extrae de YouTube ni de Spotify."
                        )
                    }
                }
            }
        }
    }

    choice?.let { spec ->
        ChoiceDialog(
            title = spec.title,
            options = spec.options,
            selected = spec.selected,
            onPick = {
                spec.onPick(it)
                choice = null
            },
            onDismiss = { choice = null }
        )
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
private fun ProviderKeys(container: AppContainer, settings: LumiSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var jamendoKey by remember(settings.jamendoClientId) { mutableStateOf(settings.jamendoClientId) }
    var spotifyId by remember(settings.spotifyClientId) { mutableStateOf(settings.spotifyClientId) }
    var spotifySecret by remember(settings.spotifyClientSecret) { mutableStateOf(settings.spotifyClientSecret) }
    var soundcloudKey by remember(settings.soundcloudClientId) { mutableStateOf(settings.soundcloudClientId) }
    var fmaKey by remember(settings.fmaApiKey) { mutableStateOf(settings.fmaApiKey) }

    SettingsGroup(
        header = "Proveedores",
        footer = "Las claves se guardan solo en este teléfono. Audius, Deezer, Internet Archive y Radio Browser funcionan sin clave."
    ) {
        ApiKeyField(
            label = "Jamendo client_id",
            value = jamendoKey,
            onValueChange = { jamendoKey = it },
            onSave = {
                scope.launch {
                    container.settingsStore.setJamendoClientId(jamendoKey.trim())
                    Toast.makeText(context, "Clave guardada", Toast.LENGTH_SHORT).show()
                }
            },
            portal = "https://devportal.jamendo.com/"
        )
        SettingsDivider()
        ApiKeyField(
            label = "Spotify client_id",
            value = spotifyId,
            onValueChange = { spotifyId = it },
            onSave = {
                scope.launch {
                    container.settingsStore.setSpotifyClientId(spotifyId.trim())
                    container.settingsStore.setSpotifyClientSecret(spotifySecret.trim())
                    Toast.makeText(context, "Claves guardadas", Toast.LENGTH_SHORT).show()
                }
            },
            portal = "https://developer.spotify.com/dashboard"
        )
        SettingsDivider()
        ApiKeyField(
            label = "Spotify client_secret",
            value = spotifySecret,
            onValueChange = { spotifySecret = it },
            onSave = {
                scope.launch {
                    container.settingsStore.setSpotifyClientId(spotifyId.trim())
                    container.settingsStore.setSpotifyClientSecret(spotifySecret.trim())
                    Toast.makeText(context, "Claves guardadas", Toast.LENGTH_SHORT).show()
                }
            }
        )
        SettingsDivider()
        ApiKeyField(
            label = "SoundCloud client_id",
            value = soundcloudKey,
            onValueChange = { soundcloudKey = it },
            onSave = {
                scope.launch {
                    container.settingsStore.setSoundcloudClientId(soundcloudKey.trim())
                    Toast.makeText(context, "Clave guardada", Toast.LENGTH_SHORT).show()
                }
            },
            portal = "https://soundcloud.com/you/apps"
        )
        SettingsDivider()
        ApiKeyField(
            label = "Free Music Archive api_key",
            value = fmaKey,
            onValueChange = { fmaKey = it },
            onSave = {
                scope.launch {
                    container.settingsStore.setFmaApiKey(fmaKey.trim())
                    Toast.makeText(context, "Clave guardada", Toast.LENGTH_SHORT).show()
                }
            },
            portal = "https://freemusicarchive.org/api"
        )
    }
}

@Composable
private fun ApiKeyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    portal: String? = null
) {
    val context = LocalContext.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
                focusedLabelColor = Color.White,
                cursorColor = Color.White
            )
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Guardar",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W600,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSave)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
            if (portal != null) {
                Text(
                    "Abrir portal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portal)))
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

private val qualityOptions = listOf(
    "auto" to "Automática",
    "high" to "Alta (mejor calidad)",
    "data" to "Ahorro de datos"
)

private fun qualityLabel(value: String): String = when (value) {
    "high" -> "Alta"
    "data" -> "Ahorro de datos"
    else -> "Automática"
}

private fun dirSize(dir: File): Long {
    if (!dir.exists()) return 0
    return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}
