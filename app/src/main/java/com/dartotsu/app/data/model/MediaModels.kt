package com.dartotsu.app.data.model

import kotlinx.serialization.Serializable

enum class MediaKind(val apiValue: String, val label: String) {
    ANIME("ANIME", "Anime"),
    MANGA("MANGA", "Manga"),
}

enum class SearchType(val label: String) {
    ANIME("Anime"),
    MANGA("Manga"),
    NOVEL("Novel"),
    CHARACTER("Characters"),
    STAFF("Staff"),
}

enum class TrackStatus(val apiValue: String, val animeLabel: String, val mangaLabel: String) {
    CURRENT("CURRENT", "Watching", "Reading"),
    PLANNING("PLANNING", "Planning", "Planning"),
    COMPLETED("COMPLETED", "Completed", "Completed"),
    PAUSED("PAUSED", "Paused", "Paused"),
    DROPPED("DROPPED", "Dropped", "Dropped"),
    REPEATING("REPEATING", "Rewatching", "Rereading");

    fun labelFor(isAnime: Boolean): String = if (isAnime) animeLabel else mangaLabel

    companion object {
        fun fromApi(value: String?): TrackStatus? =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) }
    }
}

enum class AppThemePalette(val label: String, val primaryPreview: Long, val surfacePreview: Long) {
    SAIKOU("Saikou", 0xFFFF5DAE, 0xFF1C1B20),
    TOKYO_NIGHT("Tokyo Night", 0xFF7AA2F7, 0xFF1A1B26),
    CATPPUCCIN("Catppuccin", 0xFFCBA6F7, 0xFF1E1E2E),
    DRACULA("Dracula", 0xFFBD93F9, 0xFF282A36),
    NORD("Nord", 0xFF88C0D0, 0xFF2E3440),
}

enum class ThemeModePref(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class TitleLanguage(val label: String) {
    ENGLISH("English"),
    ROMAJI("Romaji"),
    NATIVE("Native"),
}

enum class CardStyle(val label: String) {
    COZY("Cozy"),
    COMPACT("Compact"),
    DETAILED("Detailed"),
}

enum class ResultViewMode {
    GRID,
    LIST,
    BANNER,
}

@Serializable
data class FuzzyDate(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null,
) {
    fun formatted(): String {
        val y = year ?: return "TBA"
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = month?.takeIf { it in 1..12 }?.let { months[it - 1] }
        return when {
            m != null && day != null -> "$m $day, $y"
            m != null -> "$m $y"
            else -> y.toString()
        }
    }
}

@Serializable
data class CharacterInfo(
    val id: String,
    val name: String,
    val role: String? = null,
    val imageUrl: String? = null,
    val voiceActorName: String? = null,
    val voiceActorImage: String? = null,
)

@Serializable
data class StaffInfo(
    val id: String,
    val name: String,
    val role: String? = null,
    val imageUrl: String? = null,
)

@Serializable
data class ReviewInfo(
    val id: Int,
    val userName: String,
    val userAvatar: String? = null,
    val summary: String? = null,
    val body: String? = null,
    val score: Int? = null,
    val rating: Int? = null,
)

@Serializable
data class Media(
    val id: String,
    val idMal: Int? = null,
    val isAnime: Boolean = true,
    val titleEnglish: String? = null,
    val titleRomaji: String? = null,
    val titleNative: String? = null,
    val titlePreferred: String? = null,
    val coverUrl: String? = null,
    val bannerUrl: String? = null,
    val description: String? = null,
    val status: String? = null,
    val format: String? = null,
    val source: String? = null,
    val countryOfOrigin: String? = null,
    val season: String? = null,
    val seasonYear: Int? = null,
    val meanScore: Int? = null,
    val popularity: Int? = null,
    val favourites: Int? = null,
    val episodes: Int? = null,
    val chapters: Int? = null,
    val duration: Int? = null,
    val nextAiringEpisode: Int? = null,
    val timeUntilAiring: Int? = null,
    val airingAt: Long? = null,
    val genres: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val rankings: List<String> = emptyList(),
    val studioName: String? = null,
    val trailerUrl: String? = null,
    val siteUrl: String? = null,
    val startDate: FuzzyDate? = null,
    val endDate: FuzzyDate? = null,
    val relationType: String? = null,
    val isAdult: Boolean = false,
    val isFavourite: Boolean = false,
    val userStatus: String? = null,
    val userProgress: Int = 0,
    val userScore: Int = 0,
    val userRepeat: Int = 0,
    val userNotes: String? = null,
    val userPrivate: Boolean = false,
    val userUpdatedAt: Long = 0L,
    val characters: List<CharacterInfo> = emptyList(),
    val staff: List<StaffInfo> = emptyList(),
    val relations: List<Media> = emptyList(),
    val recommendations: List<Media> = emptyList(),
    val reviews: List<ReviewInfo> = emptyList(),
) {
    val totalUnits: Int?
        get() = if (isAnime) episodes else chapters

    val unitLabel: String
        get() = if (isAnime) "ep" else "ch"

    val unitName: String
        get() = if (isAnime) "Episode" else "Chapter"

    fun displayTitle(language: TitleLanguage = TitleLanguage.ENGLISH): String {
        val chosen = when (language) {
            TitleLanguage.ENGLISH -> titleEnglish ?: titlePreferred ?: titleRomaji ?: titleNative
            TitleLanguage.ROMAJI -> titleRomaji ?: titlePreferred ?: titleEnglish ?: titleNative
            TitleLanguage.NATIVE -> titleNative ?: titleRomaji ?: titlePreferred ?: titleEnglish
        }
        return chosen?.takeIf { it.isNotBlank() } ?: "Untitled"
    }

    val formattedFormat: String
        get() = format?.replace('_', ' ')
            ?.lowercase()
            ?.replaceFirstChar { it.uppercase() }
            ?.replace("Tv", "TV")
            ?.replace("Ova", "OVA")
            ?.replace("Ona", "ONA")
            ?: if (isAnime) "Anime" else "Manga"

    val formattedStatus: String
        get() = status?.replace('_', ' ')
            ?.lowercase()
            ?.split(' ')
            ?.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            ?: "Unknown"

    val formattedScore: String?
        get() = meanScore?.takeIf { it > 0 }?.let { String.format("%.1f", it / 10.0) }
}

data class MediaSection(
    val title: String,
    val items: List<Media>,
)

data class CalendarEntry(
    val media: Media,
    val episode: Int,
    val airingAtEpochSec: Long,
)

data class SearchFilter(
    val query: String = "",
    val type: SearchType = SearchType.ANIME,
    val sort: String = "TRENDING_DESC",
    val genres: Set<String> = emptySet(),
    val format: String? = null,
    val status: String? = null,
    val season: String? = null,
    val seasonYear: Int? = null,
    val countryOfOrigin: String? = null,
) {
    val hasActiveFilters: Boolean
        get() = genres.isNotEmpty() || format != null || status != null || season != null || seasonYear != null || countryOfOrigin != null

    val hasCriteria: Boolean
        get() = query.isNotBlank() || hasActiveFilters
}

data class SearchPage(
    val items: List<Media> = emptyList(),
    val characters: List<CharacterInfo> = emptyList(),
    val staff: List<StaffInfo> = emptyList(),
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
)

data class ViewerProfile(
    val id: Int,
    val name: String,
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val episodesWatched: Int = 0,
    val chaptersRead: Int = 0,
    val meanScore: Double = 0.0,
)

@Serializable
data class BackupPayload(
    val app: String = "Paimom",
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val entries: List<Media> = emptyList(),
)

data class AppPreferences(
    val themePalette: AppThemePalette = AppThemePalette.SAIKOU,
    val themeMode: ThemeModePref = ThemeModePref.DARK,
    val isOled: Boolean = false,
    val useDynamicColor: Boolean = false,
    val cardStyle: CardStyle = CardStyle.COZY,
    val titleLanguage: TitleLanguage = TitleLanguage.ENGLISH,
    val isIncognito: Boolean = false,
    val resultViewMode: ResultViewMode = ResultViewMode.GRID,
    val anilistToken: String = "",
    val viewerName: String = "",
    val viewerAvatar: String = "",
    val viewerBanner: String = "",
    val viewerId: Int = 0,
    val viewerEpisodesWatched: Int = 0,
    val viewerChaptersRead: Int = 0,
) {
    val isSignedIn: Boolean get() = anilistToken.isNotBlank() && viewerName.isNotBlank()
}
