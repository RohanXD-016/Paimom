package com.dartotsu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.CharacterInfo
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.ResultViewMode
import com.dartotsu.app.data.model.SearchFilter
import com.dartotsu.app.data.model.SearchType
import com.dartotsu.app.data.model.StaffInfo
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.EmptyStateView
import com.dartotsu.app.ui.components.MediaBannerCard
import com.dartotsu.app.ui.components.MediaListRow
import com.dartotsu.app.ui.components.PosterCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SORT_OPTIONS = listOf(
    "TRENDING_DESC" to "Trending",
    "POPULARITY_DESC" to "Popular",
    "SCORE_DESC" to "Top Rated",
    "FAVOURITES_DESC" to "Most Fav",
    "START_DATE_DESC" to "Newest",
)

private val GENRE_OPTIONS = listOf(
    "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Horror",
    "Mahou Shoujo", "Mecha", "Music", "Mystery", "Psychological",
    "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller",
)

private val ANIME_FORMATS = listOf("TV", "MOVIE", "OVA", "ONA", "SPECIAL")
private val MANGA_FORMATS = listOf("MANGA", "ONE_SHOT", "NOVEL")
private val STATUS_OPTIONS = listOf(
    "RELEASING" to "Releasing",
    "FINISHED" to "Finished",
    "NOT_YET_RELEASED" to "Upcoming",
)
private val SEASON_OPTIONS = listOf("WINTER", "SPRING", "SUMMER", "FALL")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialTypeName: String,
    initialGenre: String?,
    initialQuery: String?,
    repository: MediaRepository,
    prefs: AppPreferences,
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val history by repository.searchHistory.collectAsStateWithLifecycle(initialValue = emptyList())

    val initialType = remember(initialTypeName) {
        runCatching { SearchType.valueOf(initialTypeName) }.getOrDefault(SearchType.ANIME)
    }

    var filter by remember {
        mutableStateOf(
            SearchFilter(
                query = initialQuery.orEmpty(),
                type = initialType,
                genres = if (!initialGenre.isNullOrBlank()) setOf(initialGenre) else emptySet(),
            ),
        )
    }
    var mediaResults by remember { mutableStateOf<List<Media>>(emptyList()) }
    var charResults by remember { mutableStateOf<List<CharacterInfo>>(emptyList()) }
    var staffResults by remember { mutableStateOf<List<StaffInfo>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var hasNextPage by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var searchNonce by remember { mutableIntStateOf(0) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    val isMediaSearch = filter.type != SearchType.CHARACTER && filter.type != SearchType.STAFF

    fun runSearch(reset: Boolean) {
        scope.launch {
            if (reset) {
                isLoading = true
                page = 1
                errorMessage = null
            } else {
                if (isLoading || isLoadingMore || !hasNextPage) return@launch
                isLoadingMore = true
            }
            val targetPage = if (reset) 1 else page + 1
            runCatching { repository.search(filter, targetPage) }
                .onSuccess { res ->
                    if (reset) {
                        mediaResults = res.items
                        charResults = res.characters
                        staffResults = res.staff
                    } else {
                        mediaResults = (mediaResults + res.items).distinctBy { it.id }
                        charResults = (charResults + res.characters).distinctBy { it.id }
                        staffResults = (staffResults + res.staff).distinctBy { it.id }
                    }
                    page = res.currentPage
                    hasNextPage = res.hasNextPage
                }
                .onFailure { errorMessage = it.message ?: "Search failed" }
            isLoading = false
            isLoadingMore = false
        }
    }

    LaunchedEffect(
        filter.query,
        filter.type,
        filter.sort,
        filter.genres,
        filter.format,
        filter.status,
        filter.season,
        searchNonce,
    ) {
        if (filter.query.isNotBlank()) delay(380)
        runSearch(reset = true)
    }

    // Infinite scroll trigger
    val shouldLoadMoreGrid by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && last >= total - 6
        }
    }
    val shouldLoadMoreList by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && last >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMoreGrid, shouldLoadMoreList) {
        if ((shouldLoadMoreGrid || shouldLoadMoreList) && hasNextPage && !isLoading && !isLoadingMore) {
            runSearch(reset = false)
        }
    }

    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("search_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = filter.query,
                onValueChange = { filter = filter.copy(query = it) },
                placeholder = { Text("Search ${filter.type.label}...") },
                singleLine = true,
                shape = CircleShape,
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { filter = filter.copy(query = "") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboard?.hide()
                        scope.launch { repository.addSearchTerm(filter.query) }
                        searchNonce++
                    },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHigh,
                    unfocusedContainerColor = scheme.surfaceContainerLow,
                    unfocusedBorderColor = scheme.outlineVariant.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input"),
            )
        }

        // Search Type Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchType.entries.forEach { t ->
                FilterChip(
                    selected = filter.type == t,
                    onClick = { filter = filter.copy(type = t, format = null) },
                    label = { Text(t.label) },
                    shape = CircleShape,
                )
            }
        }

        // Sort + Active Filter Chips + View Mode Switcher
        if (isMediaSearch) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SORT_OPTIONS.forEach { (key, label) ->
                    FilterChip(
                        selected = filter.sort == key,
                        onClick = { filter = filter.copy(sort = key) },
                        label = { Text(label) },
                        shape = CircleShape,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = { showFilterSheet = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("search_filter_button"),
                ) {
                    Icon(Icons.Rounded.FilterAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (filter.hasActiveFilters) {
                            "Filters (${filter.genres.size + listOfNotNull(filter.format, filter.status, filter.season).size})"
                        } else {
                            "Filters"
                        },
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                listOf(
                    ResultViewMode.GRID to Icons.Rounded.GridView,
                    ResultViewMode.LIST to Icons.Rounded.ViewList,
                    ResultViewMode.BANNER to Icons.Rounded.ViewAgenda,
                ).forEach { (mode, icon) ->
                    IconButton(
                        onClick = { scope.launch { repository.preferencesRepository.setResultViewMode(mode) } },
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.name,
                            tint = if (prefs.resultViewMode == mode) scheme.primary else scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Recent Search History chips
        if (history.isNotEmpty() && filter.query.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                history.take(8).forEach { term ->
                    InputChip(
                        selected = false,
                        onClick = { filter = filter.copy(query = term) },
                        label = { Text(term) },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove $term",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { scope.launch { repository.removeSearchTerm(term) } },
                            )
                        },
                        shape = CircleShape,
                    )
                }
                TextButton(onClick = { scope.launch { repository.clearSearchHistory() } }) {
                    Text("Clear")
                }
            }
        }

        // Results Area
        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }
            }
            errorMessage != null && mediaResults.isEmpty() && charResults.isEmpty() && staffResults.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.SearchOff,
                    title = "Couldn't load results",
                    subtitle = errorMessage,
                    actionLabel = "Retry",
                    onAction = { searchNonce++ },
                )
            }
            isMediaSearch && mediaResults.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.SearchOff,
                    title = "No titles matched",
                    subtitle = "Try another keyword or clear your filters.",
                    actionLabel = if (filter.hasActiveFilters) "Clear filters" else null,
                    onAction = if (filter.hasActiveFilters) {
                        { filter = SearchFilter(type = filter.type, query = filter.query) }
                    } else null,
                )
            }
            isMediaSearch && prefs.resultViewMode == ResultViewMode.GRID -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(mediaResults, key = { "sg_${it.id}" }) { media ->
                        PosterCard(
                            media = media,
                            language = prefs.titleLanguage,
                            cardStyle = prefs.cardStyle,
                            onClick = { onMediaClick(media) },
                            onLongClick = { onMediaLongClick(media) },
                        )
                    }
                }
            }
            isMediaSearch -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(mediaResults, key = { "sl_${it.id}" }) { media ->
                        if (prefs.resultViewMode == ResultViewMode.BANNER) {
                            MediaBannerCard(
                                media = media,
                                language = prefs.titleLanguage,
                                onClick = { onMediaClick(media) },
                                onLongClick = { onMediaLongClick(media) },
                            )
                        } else {
                            MediaListRow(
                                media = media,
                                language = prefs.titleLanguage,
                                onClick = { onMediaClick(media) },
                                onLongClick = { onMediaLongClick(media) },
                            )
                        }
                    }
                }
            }
            filter.type == SearchType.CHARACTER -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(charResults, key = { "sc_${it.id}" }) { c ->
                        EntityPosterCard(c.name, c.role, c.imageUrl)
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(staffResults, key = { "ss_${it.id}" }) { s ->
                        EntityPosterCard(s.name, s.role, s.imageUrl)
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var draftGenres by remember(filter) { mutableStateOf(filter.genres) }
        var draftFormat by remember(filter) { mutableStateOf(filter.format) }
        var draftStatus by remember(filter) { mutableStateOf(filter.status) }
        var draftSeason by remember(filter) { mutableStateOf(filter.season) }
        val isAnimeType = filter.type == SearchType.ANIME
        val formatChoices = if (isAnimeType) ANIME_FORMATS else MANGA_FORMATS

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = scheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Filters", style = MaterialTheme.typography.titleLarge)

                Text("Genres", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GENRE_OPTIONS.forEach { g ->
                        val selected = g in draftGenres
                        FilterChip(
                            selected = selected,
                            onClick = { draftGenres = if (selected) draftGenres - g else draftGenres + g },
                            label = { Text(g) },
                            shape = CircleShape,
                        )
                    }
                }

                Text("Format", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    formatChoices.forEach { f ->
                        FilterChip(
                            selected = draftFormat == f,
                            onClick = { draftFormat = if (draftFormat == f) null else f },
                            label = { Text(f.replace('_', ' ')) },
                            shape = CircleShape,
                        )
                    }
                }

                Text("Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    STATUS_OPTIONS.forEach { (key, label) ->
                        FilterChip(
                            selected = draftStatus == key,
                            onClick = { draftStatus = if (draftStatus == key) null else key },
                            label = { Text(label) },
                            shape = CircleShape,
                        )
                    }
                }

                if (isAnimeType) {
                    Text("Season", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SEASON_OPTIONS.forEach { s ->
                            FilterChip(
                                selected = draftSeason == s,
                                onClick = { draftSeason = if (draftSeason == s) null else s },
                                label = { Text(s.lowercase().replaceFirstChar { it.uppercase() }) },
                                shape = CircleShape,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            filter = filter.copy(
                                genres = emptySet(),
                                format = null,
                                status = null,
                                season = null,
                            )
                            showFilterSheet = false
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            filter = filter.copy(
                                genres = draftGenres,
                                format = draftFormat,
                                status = draftStatus,
                                season = draftSeason,
                            )
                            showFilterSheet = false
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun EntityPosterCard(name: String, subtitle: String?, imageUrl: String?) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AsyncImage(
            model = imageUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
