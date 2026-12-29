package com.dartotsu.app.data.repository

import com.dartotsu.app.data.local.MediaEntryDao
import com.dartotsu.app.data.local.MediaEntryEntity
import com.dartotsu.app.data.local.PreferencesRepository
import com.dartotsu.app.data.local.SearchHistoryDao
import com.dartotsu.app.data.local.SearchHistoryEntity
import com.dartotsu.app.data.model.AppPreferences
import com.dartotsu.app.data.model.BackupPayload
import com.dartotsu.app.data.model.CalendarEntry
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.MediaSection
import com.dartotsu.app.data.model.SearchFilter
import com.dartotsu.app.data.model.SearchPage
import com.dartotsu.app.data.model.TrackStatus
import com.dartotsu.app.data.model.ViewerProfile
import com.dartotsu.app.data.remote.AnilistClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MediaRepository(
    private val anilistClient: AnilistClient,
    private val mediaEntryDao: MediaEntryDao,
    private val searchHistoryDao: SearchHistoryDao,
    val preferencesRepository: PreferencesRepository,
) {
    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private var animeBrowseCache: List<MediaSection>? = null
    private var mangaBrowseCache: List<MediaSection>? = null
    private var homeDiscoveryCache: List<MediaSection>? = null
    private var calendarCache: List<CalendarEntry>? = null

    val trackedMedia: Flow<List<Media>> = mediaEntryDao.observeAll().map { list ->
        list.map { it.toMedia() }
    }

    val searchHistory: Flow<List<String>> = searchHistoryDao.observeHistory().map { list ->
        list.map { it.term }
    }

    val preferences: Flow<AppPreferences> = preferencesRepository.preferences

    fun observeEntry(mediaId: String): Flow<Media?> =
        mediaEntryDao.observeById(mediaId).map { it?.toMedia() }

    suspend fun getBrowseSections(isAnime: Boolean, forceRefresh: Boolean = false): List<MediaSection> {
        val cached = if (isAnime) animeBrowseCache else mangaBrowseCache
        if (!forceRefresh && !cached.isNullOrEmpty()) return cached
        val fresh = anilistClient.fetchBrowseSections(isAnime)
        if (isAnime) animeBrowseCache = fresh else mangaBrowseCache = fresh
        return fresh
    }

    suspend fun getHomeDiscovery(forceRefresh: Boolean = false): List<MediaSection> {
        if (!forceRefresh && !homeDiscoveryCache.isNullOrEmpty()) return homeDiscoveryCache!!
        val fresh = anilistClient.fetchHomeDiscovery()
        homeDiscoveryCache = fresh
        return fresh
    }

    suspend fun getMediaDetail(mediaId: String): Media {
        val remote = anilistClient.fetchMediaDetail(mediaId)
        val local = mediaEntryDao.getById(mediaId)
        return if (local != null) {
            remote.copy(
                userStatus = local.userStatus,
                userProgress = local.userProgress,
                userScore = local.userScore,
                userRepeat = local.userRepeat,
                userNotes = local.userNotes,
                userPrivate = local.userPrivate,
                isFavourite = local.isFavourite || remote.isFavourite,
                userUpdatedAt = local.updatedAt,
            )
        } else {
            remote
        }
    }

    suspend fun search(filter: SearchFilter, page: Int = 1): SearchPage =
        anilistClient.search(filter, page)

    suspend fun getCalendar(forceRefresh: Boolean = false): List<CalendarEntry> {
        if (!forceRefresh && !calendarCache.isNullOrEmpty()) return calendarCache!!
        val fresh = anilistClient.fetchCalendar()
        calendarCache = fresh
        return fresh
    }

    suspend fun saveEntry(
        media: Media,
        status: String,
        progress: Int,
        score: Int,
        repeat: Int = media.userRepeat,
        notes: String? = media.userNotes,
        isPrivate: Boolean = media.userPrivate,
        isFavourite: Boolean = media.isFavourite,
    ) {
        val clampedProgress = media.totalUnits?.let { progress.coerceIn(0, it) } ?: progress.coerceAtLeast(0)
        val resolvedStatus = if (media.totalUnits != null && clampedProgress >= media.totalUnits!! && status == TrackStatus.CURRENT.apiValue) {
            TrackStatus.COMPLETED.apiValue
        } else {
            status
        }
        val entity = MediaEntryEntity.fromMedia(
            media = media,
            status = resolvedStatus,
            progress = clampedProgress,
            score = score,
            repeat = repeat,
            notes = notes,
            isPrivate = isPrivate,
            isFavourite = isFavourite,
            updatedAt = System.currentTimeMillis(),
        )
        mediaEntryDao.upsert(entity)
        val prefs = preferencesRepository.preferences.first()
        if (prefs.isSignedIn && !prefs.isIncognito) {
            anilistClient.saveRemoteListEntry(
                mediaId = media.id,
                status = resolvedStatus,
                progress = clampedProgress,
                scoreRaw = score,
                repeat = repeat,
                notes = notes,
                isPrivate = isPrivate,
            )
        }
    }

    suspend fun incrementProgress(media: Media) {
        val next = media.userProgress + 1
        val status = media.userStatus ?: TrackStatus.CURRENT.apiValue
        saveEntry(
            media = media,
            status = status,
            progress = next,
            score = media.userScore,
        )
    }

    suspend fun toggleFavourite(media: Media) {
        val existing = mediaEntryDao.getById(media.id)
        val nextFav = !(existing?.isFavourite ?: media.isFavourite)
        val status = existing?.userStatus ?: media.userStatus ?: TrackStatus.PLANNING.apiValue
        val entity = MediaEntryEntity.fromMedia(
            media = media,
            status = status,
            progress = existing?.userProgress ?: media.userProgress,
            score = existing?.userScore ?: media.userScore,
            repeat = existing?.userRepeat ?: media.userRepeat,
            notes = existing?.userNotes ?: media.userNotes,
            isPrivate = existing?.userPrivate ?: media.userPrivate,
            isFavourite = nextFav,
            updatedAt = System.currentTimeMillis(),
        )
        mediaEntryDao.upsert(entity)
    }

    suspend fun removeEntry(mediaId: String) {
        mediaEntryDao.deleteById(mediaId)
    }

    suspend fun addSearchTerm(term: String) {
        val cleaned = term.trim()
        if (cleaned.isNotEmpty()) {
            searchHistoryDao.insert(SearchHistoryEntity(term = cleaned))
        }
    }

    suspend fun removeSearchTerm(term: String) = searchHistoryDao.delete(term)

    suspend fun clearSearchHistory() = searchHistoryDao.clear()

    suspend fun connectAnilistToken(token: String): ViewerProfile {
        val profile = anilistClient.fetchViewer(explicitToken = token.trim())
        preferencesRepository.saveViewerSession(token.trim(), profile)
        syncFromAnilist(profile.id)
        return profile
    }

    suspend fun syncFromAnilist(userId: Int) {
        if (userId <= 0) return
        val animeList = runCatching { anilistClient.fetchUserLibrary(userId, isAnime = true) }.getOrDefault(emptyList())
        val mangaList = runCatching { anilistClient.fetchUserLibrary(userId, isAnime = false) }.getOrDefault(emptyList())
        val entities = (animeList + mangaList).mapNotNull { m ->
            val st = m.userStatus ?: return@mapNotNull null
            MediaEntryEntity.fromMedia(
                media = m,
                status = st,
                progress = m.userProgress,
                score = m.userScore,
                repeat = m.userRepeat,
                notes = m.userNotes,
                isPrivate = m.userPrivate,
                isFavourite = m.isFavourite,
                updatedAt = if (m.userUpdatedAt > 0L) m.userUpdatedAt else System.currentTimeMillis(),
            )
        }
        if (entities.isNotEmpty()) {
            mediaEntryDao.upsertAll(entities)
        }
    }

    suspend fun disconnectAnilist() {
        preferencesRepository.clearViewerSession()
    }

    suspend fun exportBackupJson(): String {
        val entries = mediaEntryDao.getAll().map { it.toMedia() }
        val payload = BackupPayload(entries = entries)
        return backupJson.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Int {
        val payload = backupJson.decodeFromString<BackupPayload>(rawJson)
        val entities = payload.entries.map { m ->
            MediaEntryEntity.fromMedia(
                media = m,
                status = m.userStatus ?: TrackStatus.PLANNING.apiValue,
                progress = m.userProgress,
                score = m.userScore,
                repeat = m.userRepeat,
                notes = m.userNotes,
                isPrivate = m.userPrivate,
                isFavourite = m.isFavourite,
                updatedAt = if (m.userUpdatedAt > 0L) m.userUpdatedAt else System.currentTimeMillis(),
            )
        }
        if (entities.isNotEmpty()) mediaEntryDao.upsertAll(entities)
        return entities.size
    }

    fun clearMemoryCaches() {
        animeBrowseCache = null
        mangaBrowseCache = null
        homeDiscoveryCache = null
        calendarCache = null
    }
}
