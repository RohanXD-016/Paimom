package com.dartotsu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.MediaSection
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.EmptyStateView
import com.dartotsu.app.ui.components.PosterShelf
import com.dartotsu.app.ui.components.ScoreBadge
import com.dartotsu.app.ui.components.ShimmerPosterShelf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    isAnime: Boolean,
    repository: MediaRepository,
    prefs: AppPreferences,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
    onOpenSearch: (typeName: String, genre: String?) -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var sections by remember(isAnime) { mutableStateOf<List<MediaSection>>(emptyList()) }
    var isLoading by remember(isAnime) { mutableStateOf(true) }
    var isRefreshing by remember(isAnime) { mutableStateOf(false) }
    var errorMessage by remember(isAnime) { mutableStateOf<String?>(null) }

    fun load(force: Boolean = false) {
        scope.launch {
            if (force) isRefreshing = true else isLoading = sections.isEmpty()
            errorMessage = null
            runCatching { repository.getBrowseSections(isAnime = isAnime, forceRefresh = force) }
                .onSuccess { sections = it }
                .onFailure { errorMessage = it.message ?: "Failed to load feed" }
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(isAnime) {
        load(force = false)
    }

    val spotlight = remember(sections) {
        sections.firstOrNull { it.title == "Trending Now" }?.items?.firstOrNull()
            ?: sections.firstOrNull()?.items?.firstOrNull()
    }
    val quickGenres = remember(isAnime) {
        if (isAnime) listOf("Action", "Fantasy", "Romance", "Comedy", "Sci-Fi", "Thriller")
        else listOf("Action", "Fantasy", "Romance", "Slice of Life", "Mystery", "Drama")
    }
    val scheme = MaterialTheme.colorScheme
    val typeName = if (isAnime) "ANIME" else "MANGA"

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { load(force = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "browse_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 12.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isAnime) "Anime" else "Manga",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (isAnime) {
                        IconButton(
                            onClick = onOpenCalendar,
                            modifier = Modifier.testTag("browse_calendar_button"),
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Release Calendar")
                        }
                    }
                    IconButton(
                        onClick = { onOpenSearch(typeName, null) },
                        modifier = Modifier.testTag("browse_search_button"),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search")
                    }
                }
            }

            // Quick genre chips mirroring Dartotsu Feed chips
            item(key = "genre_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isAnime) {
                        AssistChip(
                            onClick = onOpenCalendar,
                            label = { Text("Calendar") },
                            leadingIcon = {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            shape = CircleShape,
                        )
                    }
                    quickGenres.forEach { genre ->
                        AssistChip(
                            onClick = { onOpenSearch(typeName, genre) },
                            label = { Text(genre) },
                            shape = CircleShape,
                        )
                    }
                }
            }

            // Featured Spotlight Hero Banner
            if (spotlight != null) {
                item(key = "spotlight_${spotlight.id}") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = scheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .testTag("browse_spotlight_card")
                            .clickable { onMediaClick(spotlight) },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = spotlight.bannerUrl ?: spotlight.coverUrl,
                                contentDescription = spotlight.displayTitle(prefs.titleLanguage),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.10f),
                                                Color.Black.copy(alpha = 0.55f),
                                                Color.Black.copy(alpha = 0.90f),
                                            ),
                                        ),
                                    ),
                            )
                            spotlight.formattedScore?.let { score ->
                                ScoreBadge(
                                    scoreText = score,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(14.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "TRENDING #1",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = scheme.primary,
                                    )
                                    Text(
                                        text = spotlight.displayTitle(prefs.titleLanguage),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            spotlight.formattedFormat,
                                            spotlight.genres.take(2).joinToString(" · ").ifBlank { null },
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.82f),
                                        maxLines = 1,
                                    )
                                }
                                Button(
                                    onClick = { onMediaClick(spotlight) },
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("View")
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading && sections.isEmpty()) {
                item(key = "shimmer_a") { ShimmerPosterShelf() }
                item(key = "shimmer_b") { ShimmerPosterShelf() }
                item(key = "shimmer_c") { ShimmerPosterShelf() }
            } else if (errorMessage != null && sections.isEmpty()) {
                item(key = "browse_error") {
                    EmptyStateView(
                        icon = Icons.Rounded.CloudOff,
                        title = "Couldn't load ${if (isAnime) "anime" else "manga"}",
                        subtitle = errorMessage,
                        actionLabel = "Retry",
                        onAction = { load(force = true) },
                    )
                }
            } else {
                items(sections, key = { "sec_${isAnime}_${it.title}" }) { section ->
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
