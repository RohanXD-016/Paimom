package com.dartotsu.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.TitleLanguage
import com.dartotsu.app.data.model.TrackStatus
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListEditorSheet(
    media: Media,
    language: TitleLanguage,
    onDismiss: () -> Unit,
    onSave: (
        status: String,
        progress: Int,
        score: Int,
        repeat: Int,
        notes: String?,
        isPrivate: Boolean,
        isFavourite: Boolean,
    ) -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStatus by remember(media.id) {
        mutableStateOf(TrackStatus.fromApi(media.userStatus) ?: TrackStatus.CURRENT)
    }
    var progress by remember(media.id) { mutableIntStateOf(media.userProgress) }
    var score by remember(media.id) { mutableIntStateOf(media.userScore) }
    var repeat by remember(media.id) { mutableIntStateOf(media.userRepeat) }
    var notes by remember(media.id) { mutableStateOf(media.userNotes.orEmpty()) }
    var isPrivate by remember(media.id) { mutableStateOf(media.userPrivate) }
    var isFavourite by remember(media.id) { mutableStateOf(media.isFavourite) }

    val scheme = MaterialTheme.colorScheme
    val maxUnits = media.totalUnits

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.displayTitle(language),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (media.userStatus == null) "Add to Library" else "Edit List Entry",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                }
                IconButton(
                    onClick = { isFavourite = !isFavourite },
                    modifier = Modifier.testTag("editor_fav_button"),
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Toggle Favourite",
                        tint = if (isFavourite) scheme.primary else scheme.onSurfaceVariant,
                    )
                }
            }

            // Status chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Status", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TrackStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = {
                                selectedStatus = st
                                if (st == TrackStatus.COMPLETED && maxUnits != null) {
                                    progress = maxUnits
                                }
                            },
                            label = { Text(st.labelFor(media.isAnime)) },
                            shape = CircleShape,
                        )
                    }
                }
            }

            // Progress stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Progress (${media.unitName}s)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = "$progress / ${maxUnits ?: "?"}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.primary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { progress = (progress - 1).coerceAtLeast(0) },
                        modifier = Modifier.testTag("editor_progress_minus"),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease progress")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            progress = maxUnits?.let { (progress + 1).coerceAtMost(it) } ?: (progress + 1)
                        },
                        modifier = Modifier.testTag("editor_progress_plus"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase progress")
                    }
                }
            }

            // Score slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Score", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = if (score == 0) "Unrated" else "${score / 10.0} / 10 ($score)",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary,
                    )
                }
                Slider(
                    value = score.toFloat(),
                    onValueChange = { score = it.roundToInt() },
                    valueRange = 0f..100f,
                    steps = 19,
                )
            }

            // Rewatch / Reread count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (media.isAnime) "Total Rewatches" else "Total Rereads",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(onClick = { repeat = (repeat - 1).coerceAtLeast(0) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease repeats")
                    }
                    Text(
                        text = repeat.toString(),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FilledTonalIconButton(onClick = { repeat += 1 }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase repeats")
                    }
                }
            }

            // Private toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Private entry", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Optional thoughts or reminders") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                minLines = 2,
                maxLines = 4,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onRemove != null && media.userStatus != null) {
                    OutlinedButton(
                        onClick = onRemove,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("editor_remove_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove")
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            selectedStatus.apiValue,
                            progress,
                            score,
                            repeat,
                            notes.ifBlank { null },
                            isPrivate,
                            isFavourite,
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("editor_save_button"),
                ) {
                    Text("Save")
                }
            }
        }
    }
}
