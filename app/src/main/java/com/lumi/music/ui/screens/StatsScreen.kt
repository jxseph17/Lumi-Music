package com.lumi.music.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModel
import androidx.navigation.NavHostController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lumi.music.AppContainer
import com.lumi.music.data.db.ArtistPlayCount
import com.lumi.music.ui.components.GlassCard
import com.lumi.music.ui.components.SectionHeader
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(repository: com.lumi.music.data.MusicRepository) : ViewModel() {
    val totalMs = repository.totalListenedMs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val plays = repository.historyCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val favorites = repository.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val topArtists = repository.topArtists(0L).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val downloadedBytes = repository.downloadedBytes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
}

@Composable
fun StatsScreen(navController: NavHostController, container: AppContainer) {
    val viewModel: StatsViewModel = viewModel(
        factory = viewModelFactory { initializer { StatsViewModel(container.repository) } }
    )
    val totalMs by viewModel.totalMs.collectAsStateWithLifecycle()
    val plays by viewModel.plays.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloadedBytes.collectAsStateWithLifecycle()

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
                Text("Estadísticas", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = "Tiempo escuchado",
                    value = "${totalMs / 3_600_000} h ${(totalMs / 60_000) % 60} min",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Reproducciones",
                    value = "$plays",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = "Favoritas",
                    value = "${favorites.size}",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Descargado",
                    value = com.lumi.music.ui.components.formatBytes(downloaded),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { SectionHeader(title = "Artistas más escuchados") }

        if (topArtists.isEmpty()) {
            item {
                Text(
                    "Aún no hay suficientes datos. Escucha algunas canciones y vuelve aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }

        items(topArtists.size) { index ->
            val entry: ArtistPlayCount = topArtists[index]
            val max = topArtists.maxOf { it.plays }.coerceAtLeast(1)
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(entry.artist, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        "${entry.plays} reproducciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(3.dp))
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth(entry.plays.toFloat() / max)
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}
