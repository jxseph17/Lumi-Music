package com.lumi.music.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lumi.music.AppContainer
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.ui.components.LumiBackground
import com.lumi.music.ui.components.MiniPlayer
import com.lumi.music.ui.screens.ArtistScreen
import com.lumi.music.ui.screens.DownloadsScreen
import com.lumi.music.ui.screens.EqualizerScreen
import com.lumi.music.ui.screens.ExploreScreen
import com.lumi.music.ui.screens.HomeScreen
import com.lumi.music.ui.screens.LibraryScreen
import com.lumi.music.ui.screens.NowPlayingScreen
import com.lumi.music.ui.screens.PlaylistScreen
import com.lumi.music.ui.screens.RadioScreen
import com.lumi.music.ui.screens.RemotePlaylistScreen
import com.lumi.music.ui.screens.SearchScreen
import com.lumi.music.ui.screens.SettingsScreen
import com.lumi.music.ui.screens.StatsScreen

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val RADIO = "radio"
    const val SEARCH = "search?q={q}"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val PLAYLIST = "playlist/{id}"
    const val ARTIST = "artist/{id}"
    const val REMOTE = "remote/{id}"
    const val EQUALIZER = "equalizer"
    const val DOWNLOADS = "downloads"
    const val STATS = "stats"

    fun playlist(id: Long) = "playlist/$id"
    fun artist(id: String) = "artist/$id"
    fun remote(id: String) = "remote/$id"
    fun search(query: String? = null) =
        if (query.isNullOrBlank()) "search?q=" else "search?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
}

private data class MainDestination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun LumiRoot(container: AppContainer) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val playerState by PlayerConnection.state.collectAsStateWithLifecycle()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasAudioPermission = result[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        val requested = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= 33) requested += Manifest.permission.POST_NOTIFICATIONS
        val missing = requested.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) runCatching { container.repository.scanLocal() }
    }

    val showChrome = currentRoute != Routes.PLAYER
    val destinations = listOf(
        MainDestination(Routes.HOME, "Inicio", Icons.Rounded.Home),
        MainDestination(Routes.EXPLORE, "Explorar", Icons.Rounded.Explore),
        MainDestination(Routes.RADIO, "Radio", Icons.Rounded.Radio),
        MainDestination(Routes.LIBRARY, "Biblioteca", Icons.Rounded.LibraryMusic),
        MainDestination(Routes.SEARCH, "Buscar", Icons.Rounded.Search)
    )

    LumiBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showChrome) {
                    Column {
                        if (playerState.current != null) {
                            MiniPlayer(
                                state = playerState,
                                onOpen = { navController.navigate(Routes.PLAYER) },
                                onPlayPause = { PlayerConnection.togglePlayPause() },
                                onNext = { PlayerConnection.next() }
                            )
                        }
                        NavigationBar(
                            containerColor = Color(0xF20B0910),
                            tonalElevation = 0.dp
                        ) {
                            destinations.forEach { destination ->
                                NavigationBarItem(
                                    selected = currentRoute == destination.route,
                                    onClick = {
                                        if (currentRoute != destination.route) {
                                            navController.navigate(destination.route) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(destination.icon, contentDescription = destination.label) },
                                    label = { Text(destination.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color.White,
                                        indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                        unselectedIconColor = Color(0xFF8B8496),
                                        unselectedTextColor = Color(0xFF8B8496)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(if (showChrome) padding else androidx.compose.foundation.layout.PaddingValues(0.dp))
            ) {
                LumiNavHost(navController, container)
            }
        }
    }
}

@Composable
private fun LumiNavHost(navController: NavHostController, container: AppContainer) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) { HomeScreen(navController, container) }
        composable(Routes.EXPLORE) { ExploreScreen(navController, container) }
        composable(Routes.RADIO) { RadioScreen(navController, container) }
        composable(
            Routes.SEARCH,
            arguments = listOf(androidx.navigation.navArgument("q") {
                type = androidx.navigation.NavType.StringType
                defaultValue = ""
            })
        ) { entry ->
            SearchScreen(
                navController,
                container,
                initialQuery = entry.arguments?.getString("q")?.takeIf { it.isNotBlank() }
            )
        }
        composable(Routes.LIBRARY) { LibraryScreen(navController, container) }
        composable(Routes.SETTINGS) { SettingsScreen(navController, container) }
        composable(Routes.PLAYER) { NowPlayingScreen(navController, container) }
        composable(Routes.PLAYLIST) { entry ->
            PlaylistScreen(navController, container, entry.arguments?.getString("id")?.toLongOrNull() ?: 0L)
        }
        composable(Routes.ARTIST) { entry ->
            ArtistScreen(navController, container, entry.arguments?.getString("id").orEmpty())
        }
        composable(Routes.REMOTE) { entry ->
            RemotePlaylistScreen(navController, container, entry.arguments?.getString("id").orEmpty())
        }
        composable(Routes.EQUALIZER) { EqualizerScreen(navController, container) }
        composable(Routes.DOWNLOADS) { DownloadsScreen(navController, container) }
        composable(Routes.STATS) { StatsScreen(navController, container) }
    }
}
