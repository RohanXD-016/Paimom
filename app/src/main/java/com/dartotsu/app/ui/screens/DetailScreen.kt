package com.dartotsu.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.CharacterInfo
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.ReviewInfo
import com.dartotsu.app.data.model.TrackStatus
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.EmptyStateView
import com.dartotsu.app.ui.components.ListEditorSheet
import com.dartotsu.app.ui.components.PosterShelf
import com.dartotsu.app.ui.components.SectionHeader
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    mediaId: String,
    isAnimeHint: Boolean,
    repository: MediaRepository,
    prefs: AppPreferences,
    onBack: () -> Unit,
    onOpenDetail: (Media) -> Unit,
    onSearchGenre: (typeName: String, genre: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localEntry by remember(mediaId) { repository.observeEntry(mediaId) }
        .collectAsStateWithLifecycle(initialValue = null)

    var remoteMedia by remember(mediaId) { mutableStateOf<Media?>(null) }
    var isLoading by remember(mediaId) { mutableStateOf(true) }
    var errorMessage by remember(mediaId) { mutableStateOf<String?>(null) }
    var activeTab by remember(mediaId) { mutableIntStateOf(0) }
    var expandSynopsis by remember(mediaId) { mutableStateOf(false) }
    var showEditor by remember(mediaId) { mutableStateOf(false) }

    fun loadDetail() {
        scope.launch {
            isLoading = true
            errorMessage = null
            runCatching { repository.getMediaDetail(mediaId) }
                .onSuccess { remoteMedia = it }
                .onFailure { errorMessage = it.message ?: "Failed to load details" }
            isLoading = false
        }
    }

    LaunchedEffect(mediaId) {
        loadDetail()
    }

    val media = remember(remoteMedia, localEntry) {
        val base = remoteMedia ?: localEntry
        if (base != null && localEntry != null) {
            base.copy(
                userStatus = localEntry!!.userStatus,
                userProgress = localEntry!!.userProgress,
                userScore = localEntry!!.userScore,
                userRepeat = localEntry!!.userRepeat,
                userNotes = localEntry!!.userNotes,
                userPrivate = localEntry!!.userPrivate,
                isFavourite = localEntry!!.isFavourite,
            )
        } else {
            base
        }
    }

    val scheme = MaterialTheme.colorScheme

    if (media == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.surface),
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(16.dp)
                    .testTag("detail_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                EmptyStateView(
                    icon = Icons.Rounded.CloudOff,
                    title = "Couldn't load title",
                    subtitle = errorMessage,
                    actionLabel = "Retry",
                    onAction = { loadDetail() },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        return
    }

    val statusLabel = TrackStatus.fromApi(media.userStatus)?.labelFor(media.isAnime)
    val unitTotal = media.totalUnits ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.surface)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        // Hero Banner + Toolbar + Floating Poster
        item(key = "detail_hero") {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                ) {
                    AsyncImage(
                        model = media.bannerUrl ?: media.coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color.Black.copy(alpha = 0.25f),
                                        scheme.surface,
                                    ),
                                ),
                            ),
                    )
                }

                // Top actions bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = { scope.launch { repository.toggleFavourite(media) } },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.55f),
                                contentColor = if (media.isFavourite) scheme.primary else Color.White,
                            ),
                            modifier = Modifier.testTag("detail_fav_button"),
                        ) {
                            Icon(
                                imageVector = if (media.isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle Favourite",
                            )
                        }
                        FilledTonalIconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${media.displayTitle(prefs.titleLanguage)}\n${media.siteUrl.orEmpty()}",
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share title"))
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.55f),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.testTag("detail_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share")
                        }
                    }
                }

                // Poster + Title overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 148.dp, start = 20.dp, end = 20.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AsyncImage(
                        model = media.coverUrl,
                        contentDescription = media.displayTitle(prefs.titleLanguage),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(114.dp)
                            .aspectRatio(0.69f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(scheme.surfaceContainerHigh),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = media.displayTitle(prefs.titleLanguage),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(
                                media.formattedFormat,
                                media.formattedStatus,
                                media.totalUnits?.let { "$it ${media.unitLabel}" },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                        media.nextAiringEpisode?.takeIf { media.isAnime }?.let { ep ->
                            Text(
                                text = formatAiringCountdown(ep, media.timeUntilAiring),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.secondary,
                            )
                        }
                    }
                }
            }
        }

        // Primary Track & Trailer action buttons
        item(key = "detail_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { showEditor = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_track_button"),
                ) {
                    Icon(
                        imageVector = if (statusLabel == null) Icons.Rounded.BookmarkAdd else Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (statusLabel != null) {
                            "$statusLabel · ${media.userProgress}/${media.totalUnits ?: "?"}"
                        } else {
                            "Add to List"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!media.trailerUrl.isNullOrBlank()) {
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(media.trailerUrl)))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("detail_trailer_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Trailer")
                    }
                }
            }
        }

        // Tab Switcher (Info / Tracker Checklist)
        item(key = "detail_tabs") {
            PrimaryTabRow(
                selectedTabIndex = activeTab,
                containerColor = scheme.surface,
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Info") },
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (media.isAnime) "Episodes" else "Chapters") },
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (activeTab == 0) {
            // Quick Stats Card
            item(key = "detail_stats") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = scheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatCell("Score", media.formattedScore?.let { "$it ★" } ?: "—")
                        StatCell("Popularity", formatCompactNumber(media.popularity))
                        StatCell("Favourites", formatCompactNumber(media.favourites))
                        StatCell(
                            if (media.isAnime) "Duration" else "Chapters",
                            if (media.isAnime) media.duration?.let { "${it}m" } ?: "—"
                            else media.chapters?.toString() ?: "—",
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Synopsis
            if (!media.description.isNullOrBlank()) {
                item(key = "detail_synopsis") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Synopsis",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = media.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = if (expandSynopsis) Int.MAX_VALUE else 5,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expandSynopsis = !expandSynopsis }
                                .padding(vertical = 2.dp),
                        )
                        Text(
                            text = if (expandSynopsis) "Show less" else "Read more",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expandSynopsis = !expandSynopsis }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Rankings badges
            if (media.rankings.isNotEmpty()) {
                item(key = "detail_rankings") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        media.rankings.forEach { rank ->
                            Surface(
                                shape = CircleShape,
                                color = scheme.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = scheme.secondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = rank,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Genres (tappable to search!)
            if (media.genres.isNotEmpty()) {
                item(key = "detail_genres") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Genres",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            media.genres.forEach { genre ->
                                AssistChip(
                                    onClick = {
                                        onSearchGenre(if (media.isAnime) "ANIME" else "MANGA", genre)
                                    },
                                    label = { Text(genre) },
                                    shape = CircleShape,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Metadata Card
            item(key = "detail_metadata") {
                val rows = buildList {
                    add("Format" to media.formattedFormat)
                    add("Status" to media.formattedStatus)
                    media.episodes?.let { add("Episodes" to it.toString()) }
                    media.chapters?.let { add("Chapters" to it.toString()) }
                    media.studioName?.let { add("Studio" to it) }
                    media.source?.let { add("Source" to it) }
                    if (media.season != null && media.seasonYear != null) {
                        add("Season" to "${media.season} ${media.seasonYear}")
                    }
                    media.startDate?.let { add("Started" to it.formatted()) }
                    media.endDate?.let { add("Ended" to it.formatted()) }
                    media.countryOfOrigin?.let { add("Origin" to it) }
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = scheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Details",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        rows.forEachIndexed { idx, (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                Text(
                                    value,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSurface,
                                )
                            }
                            if (idx < rows.lastIndex) {
                                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            // Characters Shelf
            if (media.characters.isNotEmpty()) {
                item(key = "detail_characters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Characters")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(media.characters, key = { "ch_${it.id}" }) { char ->
                                CharacterCard(char)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }

            // Relations Shelf
            if (media.relations.isNotEmpty()) {
                item(key = "detail_relations") {
                    PosterShelf(
                        title = "Related",
                        items = media.relations,
                        language = prefs.titleLanguage,
                        cardStyle = prefs.cardStyle,
                        onMediaClick = onOpenDetail,
                        onMediaLongClick = { showEditor = true },
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }

            // Recommendations Shelf
            if (media.recommendations.isNotEmpty()) {
                item(key = "detail_recs") {
                    PosterShelf(
                        title = "Recommendations",
                        items = media.recommendations,
                        language = prefs.titleLanguage,
                        cardStyle = prefs.cardStyle,
                        onMediaClick = onOpenDetail,
                        onMediaLongClick = { showEditor = true },
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }

            // Reviews
            if (media.reviews.isNotEmpty()) {
                item(key = "detail_reviews") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Reviews",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        media.reviews.forEach { review ->
                            ReviewCard(review)
                        }
                    }
                }
            }
        } else {
            // Episodes / Chapters Interactive Tracker Checklist
            val count = if (unitTotal > 0) unitTotal.coerceAtMost(200) else maxOf(media.userProgress + 12, 12)
            item(key = "tracker_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${media.userProgress} / ${media.totalUnits ?: "?"} completed",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary,
                    )
                    FilledTonalButton(
                        onClick = { scope.launch { repository.incrementProgress(media) } },
                        shape = CircleShape,
                    ) {
                        Text("+1 ${media.unitName}")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            items((1..count).toList(), key = { "unit_$it" }) { num ->
                val done = num <= media.userProgress
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (done) scheme.primaryContainer.copy(alpha = 0.35f) else scheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            scope.launch {
                                val nextProgress = if (done && num == media.userProgress) num - 1 else num
                                repository.saveEntry(
                                    media = media,
                                    status = media.userStatus ?: TrackStatus.CURRENT.apiValue,
                                    progress = nextProgress,
                                    score = media.userScore,
                                )
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${media.unitName} $num",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (done) scheme.primary else scheme.onSurface,
                        )
                        Icon(
                            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (done) "Completed" else "Mark completed",
                            tint = if (done) scheme.primary else scheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (unitTotal > 200) {
                item(key = "unit_cap_note") {
                    Text(
                        text = "Showing first 200 ${media.unitName.lowercase()}s. Use the list editor to jump to any progress number.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }

    if (showEditor) {
        ListEditorSheet(
            media = media,
            language = prefs.titleLanguage,
            onDismiss = { showEditor = false },
            onSave = { status, progress, score, repeat, notes, isPrivate, isFav ->
                scope.launch {
                    repository.saveEntry(media, status, progress, score, repeat, notes, isPrivate, isFav)
                    showEditor = false
                }
            },
            onRemove = {
                scope.launch {
                    repository.removeEntry(media.id)
                    showEditor = false
                }
            },
        )
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CharacterCard(char: CharacterInfo) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.width(104.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AsyncImage(
            model = char.imageUrl,
            contentDescription = char.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh),
        )
        Text(
            text = char.name,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        char.role?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReviewCard(review: ReviewInfo) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember(review.id) { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = review.userAvatar,
                    contentDescription = review.userName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHighest),
                )
                Text(
                    text = review.userName,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                review.score?.let {
                    Text(
                        text = "$it / 100",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.primary,
                    )
                }
            }
            Text(
                text = if (expanded) review.body ?: review.summary.orEmpty() else review.summary ?: review.body.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatCompactNumber(num: Int?): String = when {
    num == null -> "—"
    num >= 1_000_000 -> String.format("%.1fM", num / 1_000_000.0)
    num >= 1_000 -> String.format("%.1fK", num / 1_000.0)
    else -> num.toString()
}

private fun formatAiringCountdown(ep: Int, seconds: Int?): String {
    if (seconds == null || seconds <= 0) return "Ep $ep airing soon"
    val days = seconds / 86_400
    val hours = (seconds % 86_400) / 3_600
    val mins = (seconds % 3_600) / 60
    return when {
        days > 0 -> "Ep $ep in ${days}d ${hours}h"
        hours > 0 -> "Ep $ep in ${hours}h ${mins}m"
        else -> "Ep $ep in ${mins}m"
    }
}
