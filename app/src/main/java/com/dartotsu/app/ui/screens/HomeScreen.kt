package com.dartotsu.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dartotsu.app.R
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.MediaSection
import com.dartotsu.app.data.model.TrackStatus
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.EmptyStateView
import com.dartotsu.app.ui.components.PosterShelf
import com.dartotsu.app.ui.components.ResumeCard
import com.dartotsu.app.ui.components.SectionHeader
import com.dartotsu.app.ui.components.ShimmerPosterShelf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: MediaRepository,
    prefs: AppPreferences,
    trackedMedia: List<Media>,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMyLists: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var discoverySections by remember { mutableStateOf<List<MediaSection>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadDiscovery(force: Boolean = false) {
        scope.launch {
            if (force) isRefreshing = true else isLoading = discoverySections.isEmpty()
            errorMessage = null
            runCatching { repository.getHomeDiscovery(forceRefresh = force) }
                .onSuccess { discoverySections = it }
                .onFailure { errorMessage = it.message ?: "Could not load recommendations" }
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        loadDiscovery(force = false)
    }

    val continueWatching = remember(trackedMedia) {
        trackedMedia.filter {
            it.isAnime && (it.userStatus == TrackStatus.CURRENT.apiValue || it.userStatus == TrackStatus.REPEATING.apiValue)
        }
    }
    val continueReading = remember(trackedMedia) {
        trackedMedia.filter {
            !it.isAnime && (it.userStatus == TrackStatus.CURRENT.apiValue || it.userStatus == TrackStatus.REPEATING.apiValue)
        }
    }
    val plannedAnime = remember(trackedMedia) {
        trackedMedia.filter { it.isAnime && it.userStatus == TrackStatus.PLANNING.apiValue }
    }
    val plannedManga = remember(trackedMedia) {
        trackedMedia.filter { !it.isAnime && it.userStatus == TrackStatus.PLANNING.apiValue }
    }
    val favourites = remember(trackedMedia) {
        trackedMedia.filter { it.isFavourite }
    }

    val episodesCount = remember(trackedMedia, prefs.viewerEpisodesWatched) {
        maxOf(prefs.viewerEpisodesWatched, trackedMedia.filter { it.isAnime }.sumOf { it.userProgress })
    }
    val chaptersCount = remember(trackedMedia, prefs.viewerChaptersRead) {
        maxOf(prefs.viewerChaptersRead, trackedMedia.filter { !it.isAnime }.sumOf { it.userProgress })
    }

    val scheme = MaterialTheme.colorScheme

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { loadDiscovery(force = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Atmospheric Home Header matching Dartotsu's HomeHeader.dart
            item(key = "home_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                ) {
                    if (prefs.viewerBanner.isNotBlank()) {
                        AsyncImage(
                            model = prefs.viewerBanner,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.bg_home_banner_1798528910012),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        scheme.surface.copy(alpha = 0.55f),
                                        scheme.surface,
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (prefs.isSignedIn) prefs.viewerName else "Paimom",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (prefs.isSignedIn) "AniList Connected" else "Local Library · AniList",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurface.copy(alpha = 0.78f),
                                    )
                                    if (prefs.isIncognito) {
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.primaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.VisibilityOff,
                                                    contentDescription = "Incognito",
                                                    modifier = Modifier.size(12.dp),
                                                    tint = scheme.onPrimaryContainer,
                                                )
                                                Text(
                                                    "Incognito",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.testTag("home_search_button"),
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = scheme.onSurface)
                            }
                            IconButton(
                                onClick = onOpenCalendar,
                                modifier = Modifier.testTag("home_calendar_button"),
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = "Calendar", tint = scheme.onSurface)
                            }
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .testTag("home_settings_button")
                                    .clickable(onClick = onOpenSettings),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (prefs.viewerAvatar.isNotBlank()) {
                                        AsyncImage(
                                            model = prefs.viewerAvatar,
                                            contentDescription = "Settings and Account",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = "Settings and Account",
                                            tint = scheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Stat pills mirroring Dartotsu HeaderStatPill
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .testTag("stat_pill_anime")
                                    .clickable { onOpenMyLists(true) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.SmartDisplay,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "$episodesCount ep",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSurface,
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .testTag("stat_pill_manga")
                                    .clickable { onOpenMyLists(false) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = scheme.secondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "$chaptersCount ch",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Continue Watching shelf
            if (continueWatching.isNotEmpty()) {
                item(key = "continue_watching") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Continue Watching",
                            actionLabel = "All",
                            onAction = { onOpenMyLists(true) },
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(continueWatching, key = { "cw_${it.id}" }) { media ->
                                ResumeCard(
                                    media = media,
                                    language = prefs.titleLanguage,
                                    onClick = { onMediaClick(media) },
                                    onIncrement = { scope.launch { repository.incrementProgress(media) } },
                                    onLongClick = { onMediaLongClick(media) },
                                )
                            }
                        }
                    }
                }
            }

            // Continue Reading shelf
            if (continueReading.isNotEmpty()) {
                item(key = "continue_reading") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Continue Reading",
                            actionLabel = "All",
                            onAction = { onOpenMyLists(false) },
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(continueReading, key = { "cr_${it.id}" }) { media ->
                                ResumeCard(
                                    media = media,
                                    language = prefs.titleLanguage,
                                    onClick = { onMediaClick(media) },
                                    onIncrement = { scope.launch { repository.incrementProgress(media) } },
                                    onLongClick = { onMediaLongClick(media) },
                                )
                            }
                        }
                    }
                }
            }

            // Planned & Favourites
            if (plannedAnime.isNotEmpty()) {
                item(key = "planned_anime") {
                    PosterShelf(
                        title = "Planned Anime",
                        items = plannedAnime,
                        language = prefs.titleLanguage,
                        cardStyle = prefs.cardStyle,
                        onMediaClick = onMediaClick,
                        onMediaLongClick = onMediaLongClick,
                    )
                }
            }
            if (plannedManga.isNotEmpty()) {
                item(key = "planned_manga") {
                    PosterShelf(
                        title = "Planned Manga",
                        items = plannedManga,
                        language = prefs.titleLanguage,
                        cardStyle = prefs.cardStyle,
                        onMediaClick = onMediaClick,
                        onMediaLongClick = onMediaLongClick,
                    )
                }
            }
            if (favourites.isNotEmpty()) {
                item(key = "favourites") {
                    PosterShelf(
                        title = "Favourites",
                        items = favourites,
                        language = prefs.titleLanguage,
                        cardStyle = prefs.cardStyle,
                        onMediaClick = onMediaClick,
                        onMediaLongClick = onMediaLongClick,
                    )
                }
            }

            // First-launch subtle prompt if library is empty
            if (trackedMedia.isEmpty()) {
                item(key = "empty_library_hint") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = scheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Build your watchlist",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    "Tap any title below to track progress, or connect AniList in Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Discovery rails from real AniList API
            if (isLoading && discoverySections.isEmpty()) {
                item(key = "shimmer_1") { ShimmerPosterShelf() }
                item(key = "shimmer_2") { ShimmerPosterShelf() }
            } else if (errorMessage != null && discoverySections.isEmpty()) {
                item(key = "home_error") {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "Couldn't reach AniList",
                        subtitle = errorMessage,
                        actionLabel = "Retry",
                        onAction = { loadDiscovery(force = true) },
                    )
                }
            } else {
                items(discoverySections, key = { "disc_${it.title}" }) { section ->
                    PosterShelf(
                        title = section.title,
                        items = section.items,
                        language = prefs.titleLanguage,
                        cardStyle = prefs.cardStyle,
                        onMediaClick = onMediaClick,
                        onMediaLongClick = onMediaLongClick,
                    )
                }
            }
        }
    }
}
