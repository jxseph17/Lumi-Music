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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.lumi.music.ui.components.FloatingTabBar
import com.lumi.music.ui.components.LumiBackground
import com.lumi.music.ui.components.LumiTab
import com.lumi.music.ui.components.MiniPlayerBar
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
    const val SETTINGS_SECTION = "settings/{section}"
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
    fun settingsSection(section: String) = "settings/$section"
    fun search(query: String? = null) =
        if (query.isNullOrBlank()) "search?q=" else "search?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
}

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
        LumiTab("Inicio", Icons.Rounded.Home),
        LumiTab("Explorar", Icons.Rounded.Explore),
        LumiTab("Radio", Icons.Rounded.Radio),
        LumiTab("Biblioteca", Icons.Rounded.LibraryMusic),
        LumiTab("Buscar", Icons.Rounded.Search)
    )
    val mainRoutes = listOf(
        Routes.HOME, Routes.EXPLORE, Routes.RADIO, Routes.LIBRARY, Routes.SEARCH
    )
    val selectedTab = mainRoutes.indexOf(currentRoute ?: Routes.HOME).coerceAtLeast(0)

    LumiBackground {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (showChrome) Modifier.statusBarsPadding() else Modifier)
                    .padding(
                        bottom = when {
                            !showChrome -> 0.dp
                            playerState.current != null -> 160.dp
                            else -> 96.dp
                        }
                    )
            ) {
                LumiNavHost(navController, container)
            }

            if (showChrome) {
                Column(Modifier.align(Alignment.BottomCenter)) {
                    val current = playerState.current
                    if (current != null) {
                        MiniPlayerBar(
                            title = current.title,
                            artist = current.artist,
                            artworkUri = current.artworkUri,
                            isPlaying = playerState.isPlaying,
                            onOpen = { navController.navigate(Routes.PLAYER) },
                            onPlayPause = { PlayerConnection.togglePlayPause() },
                            onNext = { PlayerConnection.next() },
                            onPrevious = { PlayerConnection.previous() }
                        )
                    }
                    FloatingTabBar(
                        tabs = destinations,
                        selectedIndex = selectedTab,
                        onTabSelected = { index ->
                            val route = mainRoutes[index]
                            if (currentRoute != route) {
                                navController.navigate(route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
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
        composable(
            Routes.SETTINGS_SECTION,
            arguments = listOf(androidx.navigation.navArgument("section") {
                type = androidx.navigation.NavType.StringType
                defaultValue = "account"
            })
        ) { entry ->
            SettingsScreen(
                navController,
                container,
                section = entry.arguments?.getString("section")
            )
        }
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
