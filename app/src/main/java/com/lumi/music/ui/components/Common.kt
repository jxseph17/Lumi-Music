package com.lumi.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.lumi.music.domain.Track
import com.lumi.music.ui.theme.CyanAccent

@Composable
fun LumiBackground(
    amoled: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val base = if (amoled) Color.Black else Color(0xFF050506)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
    ) {
        // Lumi's own cyan, kept to a faint glow so the pages stay BitChord-black.
        Box(
            Modifier
                .size(280.dp)
                .offset(x = (-110).dp, y = (-90).dp)
                .blur(110.dp)
                .background(
                    Brush.radialGradient(
                        listOf(CyanAccent.copy(alpha = 0.10f), Color.Transparent)
                    )
                )
        )
        Box(
            Modifier
                .size(240.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 110.dp, y = (-40).dp)
                .blur(120.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF3B1E5A).copy(alpha = 0.18f), Color.Transparent)
                    )
                )
        )
        content()
    }
}

/** Alias kept for the screens that already build on the old glass card. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.99f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "glassScale"
    )
    var base = modifier
        .scale(scale)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .border(0.5.dp, Color.White.copy(alpha = 0.06f), shape)
    if (onClick != null) {
        base = base.clickable(interactionSource = interaction, indication = null, onClick = onClick)
    }
    Box(modifier = base, content = content)
}

@Composable
fun CoverImage(
    url: String?,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
    contentScale: ContentScale = ContentScale.Crop
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF232326), Color(0xFF121214))
                )
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = { CoverFallback() },
                error = { CoverFallback() }
            )
        } else {
            CoverFallback()
        }
    }
}

@Composable
private fun CoverFallback() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.30f),
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    icon: ImageVector = Icons.Rounded.LibraryMusic,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    LumiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                GradientButton(actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    LumiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("No se pudo cargar", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            GradientButton("Reintentar", onClick = onRetry)
        }
    }
}

/** BitChord's filled action: a white pill with black type. */
@Composable
fun GradientButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "btnScale"
    )
    Row(
        modifier = modifier
            .scale(scale)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.Black, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(label, color = Color.Black, fontWeight = FontWeight.W600, fontSize = 14.sp)
    }
}

data class TrackActions(
    val onFavorite: (() -> Unit)? = null,
    val onPlayNext: (() -> Unit)? = null,
    val onAddToQueue: (() -> Unit)? = null,
    val onDownload: (() -> Unit)? = null,
    val onAddToPlaylist: (() -> Unit)? = null,
    val onShare: (() -> Unit)? = null,
    val onRemove: (() -> Unit)? = null,
    val onMoveUp: (() -> Unit)? = null,
    val onMoveDown: (() -> Unit)? = null
) {
    val hasActions: Boolean
        get() = listOf(
            onFavorite, onPlayNext, onAddToQueue, onDownload,
            onAddToPlaylist, onShare, onRemove, onMoveUp, onMoveDown
        ).any { it != null }
}

@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    subtitle: String? = null,
    isPlaying: Boolean = false,
    actions: TrackActions = TrackActions(),
    trailing: (@Composable () -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(track.artworkUri, Modifier.size(50.dp), corner = 8.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlaying) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle ?: listOfNotNull(track.artist, track.album).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isPlaying) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = "Sonando",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
        if (isFavorite) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = "Favorito",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
        if (trailing != null) trailing()
        if (actions.hasActions) {
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "Opciones",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    actions.onFavorite?.let {
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos") },
                            onClick = { menuOpen = false; it() })
                    }
                    actions.onPlayNext?.let {
                        DropdownMenuItem(text = { Text("Reproducir siguiente") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onAddToQueue?.let {
                        DropdownMenuItem(text = { Text("Añadir a la cola") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onAddToPlaylist?.let {
                        DropdownMenuItem(text = { Text("Añadir a una lista") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onDownload?.let {
                        DropdownMenuItem(text = { Text("Descargar") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onShare?.let {
                        DropdownMenuItem(text = { Text("Compartir enlace") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onMoveUp?.let {
                        DropdownMenuItem(text = { Text("Mover arriba") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onMoveDown?.let {
                        DropdownMenuItem(text = { Text("Mover abajo") }, onClick = { menuOpen = false; it() })
                    }
                    actions.onRemove?.let {
                        DropdownMenuItem(text = { Text("Quitar") }, onClick = { menuOpen = false; it() })
                    }
                }
            }
        }
    }
}

@Composable
fun HorizontalTrackRow(
    tracks: List<Track>,
    onTrackClick: (Int) -> Unit,
    emptyText: String = "Nada por aquí todavía"
) {
    if (tracks.isEmpty()) {
        Text(
            emptyText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )
        return
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(tracks) { track ->
            val index = tracks.indexOf(track)
            Column(
                Modifier
                    .width(132.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onTrackClick(index) }
            ) {
                CoverImage(track.artworkUri, Modifier.size(132.dp), corner = 8.dp)
                Spacer(Modifier.height(7.dp))
                Text(
                    track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    track.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
