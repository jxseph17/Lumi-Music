package com.lumi.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lumi.music.AppContainer
import com.lumi.music.data.LumiSettings
import com.lumi.music.playback.AudioEffects
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun EqualizerScreen(navController: NavHostController, container: AppContainer) {
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = LumiSettings())
    val scope = rememberCoroutineScope()
    val bands = remember { AudioEffects.bands() }
    val presets = remember { AudioEffects.presets() }
    var levels by remember {
        mutableStateOf(
            bands.map { band ->
                settings.eqBandLevels.getOrNull(band.index) ?: band.levelMb
            }
        )
    }

    LaunchedEffect(bands.size) {
        if (levels.size != bands.size) {
            levels = bands.map { settings.eqBandLevels.getOrNull(it.index) ?: it.levelMb }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Text("Ecualizador", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (!AudioEffects.equalizerAvailable) {
            item {
                GlassCard(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Ecualizador no disponible todavía", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Los efectos se activan cuando el reproductor crea una sesión de audio. Inicia una canción y vuelve a esta pantalla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            return@LazyColumn
        }

        item {
            GlassCard(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Activar ecualizador", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${bands.size} bandas reales del dispositivo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.eqEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch { container.settingsStore.setEqEnabled(enabled) }
                            }
                        )
                    }
                }
            }
        }

        if (presets.isNotEmpty()) {
            item {
                SectionHeader(title = "Presets del sistema")
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    presets.chunked(3).forEach { row ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { preset ->
                                val selected = preset.equals(settings.eqPreset, ignoreCase = true)
                                com.lumi.music.ui.components.GlassCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        AudioEffects.setPreset(preset)
                                        scope.launch {
                                            container.settingsStore.setEqPreset(preset)
                                            container.settingsStore.setEqBands("")
                                        }
                                        levels = AudioEffects.bands().map { settings.eqBandLevels.getOrNull(it.index) ?: it.levelMb }
                                    }
                                ) {
                                    Text(
                                        preset,
                                        modifier = Modifier.padding(10.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Bandas", subtitle = "Ajusta la respuesta en frecuencia")
        }
        items(bands.size) { index ->
            val band = bands[index]
            GlassCard(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (band.centerHz >= 1000) "${band.centerHz / 1000} kHz" else "${band.centerHz} Hz",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "${levels.getOrElse(index) { 0 } / 100} dB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = levels.getOrElse(index) { 0 }.toFloat(),
                        onValueChange = { value ->
                            val newLevels = levels.toMutableList()
                            while (newLevels.size <= index) newLevels.add(0)
                            newLevels[index] = value.toInt()
                            levels = newLevels
                            AudioEffects.setBandLevel(index, value.toInt())
                        },
                        onValueChangeFinished = {
                            scope.launch {
                                container.settingsStore.setEqBands(levels.joinToString(","))
                                container.settingsStore.setEqEnabled(true)
                            }
                        },
                        valueRange = band.minMb.toFloat()..band.maxMb.toFloat()
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Realce y espacialidad")
        }
        item {
            GlassCard(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Amplificador de graves", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (AudioEffects.bassBoostAvailable) "Disponible en este dispositivo"
                        else "Este dispositivo no expone control de graves",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = settings.bassBoost.toFloat(),
                        onValueChange = { value ->
                            scope.launch { container.settingsStore.setBassBoost(value.toInt()) }
                        },
                        enabled = AudioEffects.bassBoostAvailable,
                        valueRange = 0f..1000f
                    )

                    Spacer(Modifier.height(8.dp))
                    Text("Virtualizador", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (AudioEffects.virtualizerAvailable) "Efecto estéreo del sistema"
                        else "Este dispositivo no expone virtualización de sonido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = settings.virtualizer.toFloat(),
                        onValueChange = { value ->
                            scope.launch { container.settingsStore.setVirtualizer(value.toInt()) }
                        },
                        enabled = AudioEffects.virtualizerAvailable,
                        valueRange = 0f..1000f
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Normalización de volumen", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Compensa canciones con distinto nivel usando LoudnessEnhancer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.normalizeVolume,
                            onCheckedChange = { enabled ->
                                scope.launch { container.settingsStore.setNormalize(enabled) }
                            },
                            enabled = AudioEffects.normalizationAvailable
                        )
                    }
                    if (settings.normalizeVolume) {
                        Text(
                            "Ganancia aplicada: ${settings.replayGainTarget / 100} dB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = settings.replayGainTarget.toFloat(),
                            onValueChange = { scope.launch { container.settingsStore.setReplayGainTarget(it.toInt()) } },
                            valueRange = 0f..1500f
                        )
                    }
                    Text(
                        "El balance estéreo L/R no está disponible en el framework de audio de Android; por eso no se muestra un control que no haría nada.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
