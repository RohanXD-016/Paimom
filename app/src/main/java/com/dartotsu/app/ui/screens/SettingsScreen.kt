package com.dartotsu.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dartotsu.app.R
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.AppThemePalette
import com.dartotsu.app.data.model.CardStyle
import com.dartotsu.app.data.model.ThemeModePref
import com.dartotsu.app.data.model.TitleLanguage
import com.dartotsu.app.data.repository.MediaRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: MediaRepository,
    prefs: AppPreferences,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scheme = MaterialTheme.colorScheme

    var showTokenDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = scheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Appearance section
                item {
                    SettingsSectionCard(title = "Appearance") {
                        Text(
                            text = "Color Palette",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppThemePalette.entries.forEach { palette ->
                                val selected = prefs.themePalette == palette
                                PaletteSwatch(
                                    palette = palette,
                                    selected = selected,
                                    onClick = {
                                        scope.launch {
                                            repository.preferencesRepository.setThemePalette(palette)
                                        }
                                    },
                                )
                            }
                        }

                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))

                        Text(
                            text = "Theme Mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeModePref.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = {
                                        scope.launch {
                                            repository.preferencesRepository.setThemeMode(mode)
                                        }
                                    },
                                    label = { Text(mode.label) },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        SettingsSwitchRow(
                            title = "AMOLED Pure Black",
                            subtitle = "Use true black surfaces in dark mode",
                            checked = prefs.isOled,
                            onCheckedChange = { enabled ->
                                scope.launch { repository.preferencesRepository.setOled(enabled) }
                            },
                            testTag = "settings_oled_switch",
                        )

                        SettingsSwitchRow(
                            title = "Dynamic Color",
                            subtitle = if (dynamicColorSupported) {
                                "Match system wallpaper colors (Material You)"
                            } else {
                                "Requires Android 12 or newer"
                            },
                            checked = prefs.useDynamicColor && dynamicColorSupported,
                            enabled = dynamicColorSupported,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.preferencesRepository.setDynamicColor(enabled)
                                }
                            },
                            testTag = "settings_dynamic_color_switch",
                        )

                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))

                        Text(
                            text = "Card Style",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CardStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = prefs.cardStyle == style,
                                    onClick = {
                                        scope.launch {
                                            repository.preferencesRepository.setCardStyle(style)
                                        }
                                    },
                                    label = { Text(style.label) },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("card_style_${style.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                // General section
                item {
                    SettingsSectionCard(title = "General") {
                        Text(
                            text = "Title Language",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TitleLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = prefs.titleLanguage == lang,
                                    onClick = {
                                        scope.launch {
                                            repository.preferencesRepository.setTitleLanguage(lang)
                                        }
                                    },
                                    label = { Text(lang.label) },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("title_lang_${lang.name.lowercase()}"),
                                )
                            }
                        }

                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))

                        SettingsSwitchRow(
                            title = "Incognito Mode",
                            subtitle = "Keep list updates local without syncing to AniList",
                            checked = prefs.isIncognito,
                            leadingIcon = Icons.Rounded.VisibilityOff,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.preferencesRepository.setIncognito(enabled)
                                }
                            },
                            testTag = "settings_incognito_switch",
                        )

                        SettingsActionRow(
                            title = "Clear Search History",
                            subtitle = "Remove saved search terms from this device",
                            icon = Icons.Rounded.DeleteSweep,
                            onClick = {
                                scope.launch {
                                    repository.clearSearchHistory()
                                    notify("Search history cleared")
                                }
                            },
                            testTag = "settings_clear_history_button",
                        )

                        SettingsActionRow(
                            title = "Clear Memory Cache",
                            subtitle = "Refresh browse, home, and calendar feeds next load",
                            icon = Icons.Rounded.Cached,
                            onClick = {
                                repository.clearMemoryCaches()
                                notify("Feed caches cleared")
                            },
                            testTag = "settings_clear_cache_button",
                        )
                    }
                }

                // Account & Backup section
                item {
                    SettingsSectionCard(title = "Account & Backup") {
                        if (prefs.isSignedIn) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (prefs.viewerAvatar.isNotBlank()) {
                                            AsyncImage(
                                                model = prefs.viewerAvatar,
                                                contentDescription = prefs.viewerName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(scheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = scheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = prefs.viewerName,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${prefs.viewerEpisodesWatched} ep · ${prefs.viewerChaptersRead} ch",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                if (!isSyncing) {
                                                    scope.launch {
                                                        isSyncing = true
                                                        runCatching {
                                                            repository.syncFromAnilist(prefs.viewerId)
                                                        }.onSuccess {
                                                            notify("Synced library from AniList")
                                                        }.onFailure {
                                                            notify(it.message ?: "Sync failed")
                                                        }
                                                        isSyncing = false
                                                    }
                                                }
                                            },
                                            shape = CircleShape,
                                            enabled = !isSyncing,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_sync_button"),
                                        ) {
                                            if (isSyncing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Sync,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Sync Now")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    repository.disconnectAnilist()
                                                    notify("Disconnected from AniList")
                                                }
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_disconnect_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Disconnect")
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Connect with an AniList Personal Access Token to sync your library. Browser OAuth login requires a registered AniList client ID.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { showTokenDialog = true },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_connect_anilist_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connect AniList Token")
                            }
                        }

                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))

                        SettingsActionRow(
                            title = "Export Library Backup (JSON)",
                            subtitle = "Share your local tracked list as JSON",
                            icon = Icons.Rounded.Upload,
                            onClick = {
                                scope.launch {
                                    runCatching { repository.exportBackupJson() }
                                        .onSuccess { json ->
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_SUBJECT, "Paimom Library Backup")
                                                putExtra(Intent.EXTRA_TEXT, json)
                                            }
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(sendIntent, "Export Backup JSON"),
                                                )
                                            }.onFailure {
                                                notify("No app available to share backup")
                                            }
                                        }
                                        .onFailure {
                                            notify(it.message ?: "Failed to export backup")
                                        }
                                }
                            },
                            testTag = "settings_export_backup_button",
                        )

                        SettingsActionRow(
                            title = "Import Library Backup (JSON)",
                            subtitle = "Paste a Paimom JSON backup to restore entries",
                            icon = Icons.Rounded.Download,
                            onClick = { showImportDialog = true },
                            testTag = "settings_import_backup_button",
                        )
                    }
                }

                // About section
                item {
                    SettingsSectionCard(title = "About") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Version 1.0.0 · Native Android Edition",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.disclaimer_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.disclaimer_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.developer_credit),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )

                        SettingsActionRow(
                            title = "GitHub Repository",
                            subtitle = stringResource(R.string.developer_repo_url),
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/RohanXD-016/Paimom"),
                                )
                                runCatching { context.startActivity(intent) }
                                    .onFailure { notify("Could not open browser") }
                            },
                            testTag = "settings_open_github_button",
                        )

                        SettingsActionRow(
                            title = "Open AniList",
                            subtitle = "https://anilist.co",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://anilist.co"))
                                runCatching { context.startActivity(intent) }
                                    .onFailure { notify("Could not open browser") }
                            },
                            testTag = "settings_open_anilist_button",
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showTokenDialog) {
        var tokenInput by remember { mutableStateOf("") }
        var tokenError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!isConnecting) showTokenDialog = false },
            title = { Text("Connect AniList") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste your AniList Personal Access Token. OAuth browser login requires a registered client ID, so manual token sign-in is used here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = {
                            tokenInput = it
                            tokenError = null
                        },
                        label = { Text("Access Token") },
                        placeholder = { Text("eyJ0eXAiOiJKV1Qi...") },
                        singleLine = true,
                        isError = tokenError != null,
                        supportingText = tokenError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_token_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isConnecting && tokenInput.isNotBlank(),
                    onClick = {
                        scope.launch {
                            isConnecting = true
                            tokenError = null
                            runCatching { repository.connectAnilistToken(tokenInput) }
                                .onSuccess { profile ->
                                    showTokenDialog = false
                                    notify("Connected as ${profile.name}")
                                }
                                .onFailure { err ->
                                    tokenError = err.message ?: "Invalid token or network error"
                                }
                            isConnecting = false
                        }
                    },
                    modifier = Modifier.testTag("settings_token_confirm"),
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = scheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Connect")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isConnecting,
                    onClick = { showTokenDialog = false },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        var importError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste a JSON backup exported from Paimom to merge entries into your local library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = {
                            jsonInput = it
                            importError = null
                        },
                        label = { Text("Backup JSON") },
                        minLines = 4,
                        maxLines = 8,
                        isError = importError != null,
                        supportingText = importError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_import_json_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = jsonInput.isNotBlank(),
                    onClick = {
                        scope.launch {
                            runCatching { repository.importBackupJson(jsonInput) }
                                .onSuccess { count ->
                                    showImportDialog = false
                                    notify("Imported $count entries")
                                }
                                .onFailure { err ->
                                    importError = err.message ?: "Invalid backup JSON"
                                }
                        }
                    },
                    modifier = Modifier.testTag("settings_import_confirm"),
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = scheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun PaletteSwatch(
    palette: AppThemePalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val primaryColor = Color(palette.primaryPreview)
    val surfaceColor = Color(palette.surfacePreview)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) scheme.primaryContainer.copy(alpha = 0.45f) else scheme.surfaceContainerHigh,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) primaryColor else scheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp),
            )
            .testTag("palette_${palette.name.lowercase()}")
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(surfaceColor)
                    .border(2.dp, primaryColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "${palette.label} selected",
                        tint = primaryColor,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(primaryColor),
                    )
                }
            }
            Text(
                text = palette.label,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .let { base -> if (testTag != null) base.testTag(testTag) else base }
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (enabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.5f),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.45f),
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .let { base -> if (testTag != null) base.testTag(testTag) else base }
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}
