package com.dartotsu.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.FloatingPillNavBar
import com.dartotsu.app.ui.components.FloatingSideNavRail
import com.dartotsu.app.ui.components.ListEditorSheet
import com.dartotsu.app.ui.navigation.Route
import com.dartotsu.app.ui.screens.BrowseScreen
import com.dartotsu.app.ui.screens.CalendarScreen
import com.dartotsu.app.ui.screens.DetailScreen
import com.dartotsu.app.ui.screens.HomeScreen
import com.dartotsu.app.ui.screens.MyListsScreen
import com.dartotsu.app.ui.screens.SearchScreen
import com.dartotsu.app.ui.screens.SettingsScreen
import com.dartotsu.app.ui.theme.DartotsuTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DartotsuApp).container

        setContent {
            val prefs by container.mediaRepository.preferences
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            val trackedMedia by container.mediaRepository.trackedMedia
                .collectAsStateWithLifecycle(initialValue = emptyList())

            DartotsuTheme(
                palette = prefs.themePalette,
                themeMode = prefs.themeMode,
                isOled = prefs.isOled,
                useDynamicColor = prefs.useDynamicColor,
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DartotsuRoot(
                        repository = container.mediaRepository,
                        prefs = prefs,
                        trackedMedia = trackedMedia,
                    )
                }
            }
        }
    }
}

@Composable
private fun DartotsuRoot(
    repository: MediaRepository,
    prefs: AppPreferences,
    trackedMedia: List<Media>,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(1) } // Default: Home
    var editingMedia by remember { mutableStateOf<Media?>(null) }

    val openDetail: (Media) -> Unit = { media ->
        navController.navigate(Route.Detail(mediaId = media.id, isAnime = media.isAnime))
    }

    NavHost(
        navController = navController,
        startDestination = Route.Main,
    ) {
        composable<Route.Main> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
                    Crossfade(
                        targetState = selectedTab,
                        modifier = contentMod,
                        label = "shell_tab_fade",
                    ) { tab ->
                        when (tab) {
                            0 -> BrowseScreen(
                                isAnime = true,
                                repository = repository,
                                prefs = prefs,
                                onMediaClick = openDetail,
                                onMediaLongClick = { editingMedia = it },
                                onOpenSearch = { typeName, genre ->
                                    navController.navigate(
                                        Route.Search(typeName = typeName, initialGenre = genre),
                                    )
                                },
                                onOpenCalendar = { navController.navigate(Route.Calendar) },
                            )
                            2 -> BrowseScreen(
                                isAnime = false,
                                repository = repository,
                                prefs = prefs,
                                onMediaClick = openDetail,
                                onMediaLongClick = { editingMedia = it },
                                onOpenSearch = { typeName, genre ->
                                    navController.navigate(
                                        Route.Search(typeName = typeName, initialGenre = genre),
                                    )
                                },
                                onOpenCalendar = { navController.navigate(Route.Calendar) },
                            )
                            else -> HomeScreen(
                                repository = repository,
                                prefs = prefs,
                                trackedMedia = trackedMedia,
                                onMediaClick = openDetail,
                                onMediaLongClick = { editingMedia = it },
                                onOpenSearch = {
                                    navController.navigate(Route.Search(typeName = "ANIME"))
                                },
                                onOpenCalendar = { navController.navigate(Route.Calendar) },
                                onOpenMyLists = { isAnime ->
                                    navController.navigate(Route.MyLists(isAnime = isAnime))
                                },
                                onOpenSettings = { navController.navigate(Route.Settings) },
                            )
                        }
                    }
                }

                if (useRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        FloatingSideNavRail(
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it },
                            onOpenSettings = { navController.navigate(Route.Settings) },
                        )
                        mainContent(Modifier.weight(1f).fillMaxSize())
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        mainContent(Modifier.fillMaxSize())
                        FloatingPillNavBar(
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }

        composable<Route.Detail> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.Detail>()
            DetailScreen(
                mediaId = route.mediaId,
                isAnimeHint = route.isAnime,
                repository = repository,
                prefs = prefs,
                onBack = { navController.popBackStack() },
                onOpenDetail = openDetail,
                onSearchGenre = { typeName, genre ->
                    navController.navigate(Route.Search(typeName = typeName, initialGenre = genre))
                },
            )
        }

        composable<Route.Search> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.Search>()
            SearchScreen(
                initialTypeName = route.typeName,
                initialGenre = route.initialGenre,
                initialQuery = route.initialQuery,
                repository = repository,
                prefs = prefs,
                onBack = { navController.popBackStack() },
                onMediaClick = openDetail,
                onMediaLongClick = { editingMedia = it },
            )
        }

        composable<Route.Calendar> {
            CalendarScreen(
                repository = repository,
                prefs = prefs,
                onBack = { navController.popBackStack() },
                onMediaClick = openDetail,
                onMediaLongClick = { editingMedia = it },
            )
        }

        composable<Route.MyLists> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.MyLists>()
            MyListsScreen(
                initialIsAnime = route.isAnime,
                repository = repository,
                prefs = prefs,
                trackedMedia = trackedMedia,
                onBack = { navController.popBackStack() },
                onMediaClick = openDetail,
                onMediaLongClick = { editingMedia = it },
            )
        }

        composable<Route.Settings> {
            SettingsScreen(
                repository = repository,
                prefs = prefs,
                onBack = { navController.popBackStack() },
            )
        }
    }

    editingMedia?.let { media ->
        ListEditorSheet(
            media = media,
            language = prefs.titleLanguage,
            onDismiss = { editingMedia = null },
            onSave = { status, progress, score, repeat, notes, isPrivate, isFavourite ->
                scope.launch {
                    repository.saveEntry(
                        media = media,
                        status = status,
                        progress = progress,
                        score = score,
                        repeat = repeat,
                        notes = notes,
                        isPrivate = isPrivate,
                        isFavourite = isFavourite,
                    )
                }
                editingMedia = null
            },
            onRemove = {
                scope.launch {
                    repository.removeEntry(media.id)
                }
                editingMedia = null
            },
        )
    }
}
