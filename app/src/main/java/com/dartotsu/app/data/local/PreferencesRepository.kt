package com.dartotsu.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.AppThemePalette
import com.dartotsu.app.data.model.CardStyle
import com.dartotsu.app.data.model.ResultViewMode
import com.dartotsu.app.data.model.ThemeModePref
import com.dartotsu.app.data.model.TitleLanguage
import com.dartotsu.app.data.model.ViewerProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "dartotsu_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_OLED = booleanPreferencesKey("is_oled")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val TITLE_LANGUAGE = stringPreferencesKey("title_language")
        val INCOGNITO = booleanPreferencesKey("incognito")
        val RESULT_VIEW_MODE = stringPreferencesKey("result_view_mode")
        val ANILIST_TOKEN = stringPreferencesKey("anilist_token")
        val VIEWER_ID = intPreferencesKey("viewer_id")
        val VIEWER_NAME = stringPreferencesKey("viewer_name")
        val VIEWER_AVATAR = stringPreferencesKey("viewer_avatar")
        val VIEWER_BANNER = stringPreferencesKey("viewer_banner")
        val VIEWER_EPISODES = intPreferencesKey("viewer_episodes")
        val VIEWER_CHAPTERS = intPreferencesKey("viewer_chapters")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themePalette = prefs[Keys.THEME_PALETTE]
                ?.let { runCatching { AppThemePalette.valueOf(it) }.getOrNull() }
                ?: AppThemePalette.SAIKOU,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeModePref.valueOf(it) }.getOrNull() }
                ?: ThemeModePref.DARK,
            isOled = prefs[Keys.IS_OLED] ?: false,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            cardStyle = prefs[Keys.CARD_STYLE]
                ?.let { runCatching { CardStyle.valueOf(it) }.getOrNull() }
                ?: CardStyle.COZY,
            titleLanguage = prefs[Keys.TITLE_LANGUAGE]
                ?.let { runCatching { TitleLanguage.valueOf(it) }.getOrNull() }
                ?: TitleLanguage.ENGLISH,
            isIncognito = prefs[Keys.INCOGNITO] ?: false,
            resultViewMode = prefs[Keys.RESULT_VIEW_MODE]
                ?.let { runCatching { ResultViewMode.valueOf(it) }.getOrNull() }
                ?: ResultViewMode.GRID,
            anilistToken = prefs[Keys.ANILIST_TOKEN] ?: "",
            viewerId = prefs[Keys.VIEWER_ID] ?: 0,
            viewerName = prefs[Keys.VIEWER_NAME] ?: "",
            viewerAvatar = prefs[Keys.VIEWER_AVATAR] ?: "",
            viewerBanner = prefs[Keys.VIEWER_BANNER] ?: "",
            viewerEpisodesWatched = prefs[Keys.VIEWER_EPISODES] ?: 0,
            viewerChaptersRead = prefs[Keys.VIEWER_CHAPTERS] ?: 0,
        )
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.dataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setThemeMode(mode: ThemeModePref) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_OLED] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setCardStyle(style: CardStyle) {
        context.dataStore.edit { it[Keys.CARD_STYLE] = style.name }
    }

    suspend fun setTitleLanguage(language: TitleLanguage) {
        context.dataStore.edit { it[Keys.TITLE_LANGUAGE] = language.name }
    }

    suspend fun setIncognito(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INCOGNITO] = enabled }
    }

    suspend fun setResultViewMode(mode: ResultViewMode) {
        context.dataStore.edit { it[Keys.RESULT_VIEW_MODE] = mode.name }
    }

    suspend fun saveViewerSession(token: String, profile: ViewerProfile) {
        context.dataStore.edit {
            it[Keys.ANILIST_TOKEN] = token.trim()
            it[Keys.VIEWER_ID] = profile.id
            it[Keys.VIEWER_NAME] = profile.name
            it[Keys.VIEWER_AVATAR] = profile.avatarUrl ?: ""
            it[Keys.VIEWER_BANNER] = profile.bannerUrl ?: ""
            it[Keys.VIEWER_EPISODES] = profile.episodesWatched
            it[Keys.VIEWER_CHAPTERS] = profile.chaptersRead
        }
    }

    suspend fun clearViewerSession() {
        context.dataStore.edit {
            it.remove(Keys.ANILIST_TOKEN)
            it.remove(Keys.VIEWER_ID)
            it.remove(Keys.VIEWER_NAME)
            it.remove(Keys.VIEWER_AVATAR)
            it.remove(Keys.VIEWER_BANNER)
            it.remove(Keys.VIEWER_EPISODES)
            it.remove(Keys.VIEWER_CHAPTERS)
        }
    }
}
