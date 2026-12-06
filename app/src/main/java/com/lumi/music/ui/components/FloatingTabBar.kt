package com.lumi.music.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LumiTab(
    val label: String,
    val icon: ImageVector
)

private val TabGap = 6.dp
private val TabInset = 4.dp
private val TabBarGutter = 19.dp
private val TabIconSize = 27.dp
private val TabSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

/**
 * BitChord's floating pill tab bar: 19dp side margins, 4dp inner inset, a
 * travelling white pill behind the selected tab and a spring on both the pill
 * and the glyph.
 */
@Composable
fun FloatingTabBar(
    tabs: List<LumiTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = CircleShape
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = TabBarGutter)
            .padding(bottom = 6.dp)
            .fillMaxWidth()
            .clip(pillShape)
            .background(Color(0xF0141416))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), pillShape)
            .padding(TabInset)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val count = tabs.size.coerceAtLeast(1)
            val tabWidth = (maxWidth - TabGap * (count - 1)) / count
            val targetX = if (tabWidth > 0.dp) {
                (tabWidth + TabGap) * selectedIndex
            } else 0.dp
            val x by animateDpAsState(
                targetValue = targetX,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
                label = "tabPill"
            )
            var rowHeight by remember { mutableIntStateOf(0) }
            val density = LocalDensity.current
            if (rowHeight > 0) {
                Box(
                    Modifier
                        .offset(x = x)
                        .width(tabWidth)
                        .height(with(density) { rowHeight.toDp() })
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowHeight = it.height },
                horizontalArrangement = Arrangement.spacedBy(TabGap)
            ) {
                tabs.forEachIndexed { index, tab ->
                    TabItem(
                        tab = tab,
                        selected = index == selectedIndex,
                        modifier = Modifier.weight(1f),
                        onClick = { onTabSelected(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.TabItem(
    tab: LumiTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = TabSpring,
        label = "tabScale"
    )
    val tint = if (selected) Color.White else Color.White.copy(alpha = 0.55f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp)
    ) {
        Icon(
            tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier
                .size(TabIconSize)
                .scale(scale)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            tab.label,
            color = tint,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * A translucent pill that rides above the tab bar, matching BitChord's 56dp
 * mini player: 40dp artwork, title over artist, play/pause and next.
 */
@Composable
fun MiniPlayerBar(
    title: String,
    artist: String,
    artworkUri: String?,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 72.dp.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xF018181B))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
            .pointerInput(onPrevious) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragged <= -swipeThreshold -> onNext()
                            dragged >= swipeThreshold -> onPrevious?.invoke()
                        }
                        dragged = 0f
                    },
                    onDragCancel = { dragged = 0f },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        dragged += delta
                    }
                )
            }
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverImage(artworkUri, Modifier.size(40.dp), corner = 8.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MiniTransport(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                description = if (isPlaying) "Pausar" else "Reproducir",
                glyph = 30.dp,
                onClick = onPlayPause
            )
            Spacer(Modifier.width(2.dp))
            MiniTransport(
                icon = Icons.Rounded.SkipNext,
                description = "Siguiente",
                glyph = 26.dp,
                onClick = onNext
            )
        }
    }
}

@Composable
private fun MiniTransport(
    icon: ImageVector,
    description: String,
    glyph: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(glyph))
    }
}
