package com.dartotsu.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.TrackStatus
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.EmptyStateView
import com.dartotsu.app.ui.components.MediaListRow
import com.dartotsu.app.ui.components.PosterCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListsScreen(
    initialIsAnime: Boolean,
    repository: MediaRepository,
    prefs: AppPreferences,
    trackedMedia: List<Media>,
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var showAnime by remember { mutableStateOf(initialIsAnime) }
    var selectedStatus by remember { mutableStateOf<TrackStatus?>(null) }
    var gridMode by remember { mutableStateOf(false) }

    val filtered = remember(trackedMedia, showAnime, selectedStatus) {
        trackedMedia.filter { m ->
            m.isAnime == showAnime && (selectedStatus == null || m.userStatus == selectedStatus?.apiValue)
        }
    }

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Lists") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lists_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { gridMode = !gridMode },
                        modifier = Modifier.testTag("lists_view_toggle"),
                    ) {
                        Icon(
                            imageVector = if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = "Toggle grid or list view",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.surface),
            )
        },
        containerColor = scheme.surface,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(selectedTabIndex = if (showAnime) 0 else 1) {
                Tab(
                    selected = showAnime,
                    onClick = { showAnime = true },
                    text = { Text("Anime (${trackedMedia.count { it.isAnime }})") },
                )
                Tab(
                    selected = !showAnime,
                    onClick = { showAnime = false },
                    text = { Text("Manga (${trackedMedia.count { !it.isAnime }})") },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("All") },
                    shape = CircleShape,
                )
                TrackStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = st },
                        label = { Text(st.labelFor(showAnime)) },
                        shape = CircleShape,
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Bookmarks,
                    title = "No ${if (showAnime) "anime" else "manga"} here yet",
                    subtitle = "Add titles from Browse or Search to keep track of your progress.",
                )
            } else if (gridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(filtered, key = { it.id }) { media ->
                        PosterCard(
                            media = media,
                            language = prefs.titleLanguage,
                            cardStyle = prefs.cardStyle,
                            onClick = { onMediaClick(media) },
                            onLongClick = { onMediaLongClick(media) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { media ->
                        MediaListRow(
                            media = media,
                            language = prefs.titleLanguage,
                            onClick = { onMediaClick(media) },
                            onLongClick = { onMediaLongClick(media) },
                            trailingContent = {
                                FilledTonalIconButton(
                                    onClick = { scope.launch { repository.incrementProgress(media) } },
                                    modifier = Modifier.testTag("list_inc_${media.id}"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add 1 ${media.unitName}",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
