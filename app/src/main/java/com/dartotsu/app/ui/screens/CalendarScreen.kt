package com.dartotsu.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.CalendarEntry
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.repository.MediaRepository
import com.dartotsu.app.ui.components.EmptyStateView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    repository: MediaRepository,
    prefs: AppPreferences,
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<CalendarEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedDayOffset by remember { mutableIntStateOf(0) } // -1 yesterday, 0 today, +1..+5

    val dayFormat = remember { SimpleDateFormat("EEE d", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat.getTimeInstance(SimpleDateFormat.SHORT, Locale.getDefault()) }

    val days = remember {
        (-1..5).map { offset ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, offset)
            }
            offset to cal
        }
    }

    fun load(force: Boolean = false) {
        scope.launch {
            if (force) isRefreshing = true else isLoading = entries.isEmpty()
            errorMessage = null
            runCatching { repository.getCalendar(forceRefresh = force) }
                .onSuccess { entries = it }
                .onFailure { errorMessage = it.message ?: "Failed to load schedule" }
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) { load(force = false) }

    val filtered = remember(entries, selectedDayOffset) {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, selectedDayOffset)
        }
        val startSec = startCal.timeInMillis / 1000L
        val endSec = startSec + 86_400L
        entries.filter { it.airingAtEpochSec in startSec until endSec }
    }

    val nowSec = System.currentTimeMillis() / 1000L
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Release Calendar") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calendar_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                days.forEach { (offset, cal) ->
                    val label = when (offset) {
                        -1 -> "Yesterday"
                        0 -> "Today"
                        else -> dayFormat.format(cal.time)
                    }
                    FilterChip(
                        selected = selectedDayOffset == offset,
                        onClick = { selectedDayOffset = offset },
                        label = { Text(label) },
                        shape = CircleShape,
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { load(force = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    isLoading && entries.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    filtered.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Rounded.EventBusy,
                            title = errorMessage ?: "No releases scheduled",
                            actionLabel = if (errorMessage != null) "Retry" else null,
                            onAction = if (errorMessage != null) {
                                { load(force = true) }
                            } else null,
                        )
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(filtered, key = { "${it.media.id}_${it.episode}_${it.airingAtEpochSec}" }) { item ->
                                val aired = item.airingAtEpochSec <= nowSec
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = scheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .combinedClickable(
                                            onClick = { onMediaClick(item.media) },
                                            onLongClick = { onMediaLongClick(item.media) },
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        AsyncImage(
                                            model = item.media.coverUrl,
                                            contentDescription = item.media.displayTitle(prefs.titleLanguage),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .width(54.dp)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(scheme.surfaceContainerHighest),
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = item.media.displayTitle(prefs.titleLanguage),
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "Episode ${item.episode}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant,
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = timeFormat.format(Date(item.airingAtEpochSec * 1000L)),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (aired) scheme.onSurfaceVariant else scheme.primary,
                                            )
                                            if (aired) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Aired",
                                                    tint = scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
