package com.dartotsu.app.data.remote

import com.dartotsu.app.data.model.CalendarEntry
import com.dartotsu.app.data.model.CharacterInfo
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.MediaSection
import com.dartotsu.app.data.model.SearchFilter
import com.dartotsu.app.data.model.SearchPage
import com.dartotsu.app.data.model.SearchType
import com.dartotsu.app.data.model.StaffInfo
import com.dartotsu.app.data.model.ViewerProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Calendar
import java.util.concurrent.TimeUnit

class AnilistException(message: String) : IOException(message)

class AnilistClient(
    private val tokenProvider: () -> String,
) {
    private val endpoint = "https://graphql.anilist.co/"
    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private suspend fun execute(
        query: String,
        variables: JsonObject = JsonObject(emptyMap()),
        useToken: Boolean = true,
    ): JsonObject = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("query", query.trim())
            put("variables", variables)
        }.toString()

        val token = tokenProvider().trim()
        val requestBuilder = Request.Builder()
            .url(endpoint)
            .header("Content-Type", "application/json; charset=UTF-8")
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMediaType))

        if (useToken && token.isNotEmpty()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        val request = requestBuilder.build()
        var lastError: Exception? = null
        for (attempt in 0..2) {
            try {
                httpClient.newCall(request).execute().use { response ->
                    if (response.code == 429 && attempt < 2) {
                        val retryAfter = response.header("Retry-After")?.toLongOrNull() ?: 2L
                        delay((retryAfter.coerceAtMost(8L)) * 1000L)
                        return@use
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        throw AnilistException("Empty response (${response.code})")
                    }
                    val root = json.parseToJsonElement(body).jsonObject
                    val errors = root["errors"] as? JsonArray
                    if (!errors.isNullOrEmpty()) {
                        val firstMsg = errors.firstOrNull()?.jsonObject?.get("message")?.jsonPrimitive?.content
                            ?: "AniList API error"
                        throw AnilistException(firstMsg)
                    }
                    if (!response.isSuccessful) {
                        throw AnilistException("HTTP ${response.code}")
                    }
                    return@withContext root["data"]?.jsonObject
                        ?: throw AnilistException("Malformed AniList response")
                }
            } catch (e: AnilistException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < 2) delay(600L * (attempt + 1))
            }
        }
        throw AnilistException(lastError?.message ?: "Network error")
    }

    suspend fun fetchBrowseSections(isAnime: Boolean): List<MediaSection> {
        return if (isAnime) fetchAnimeBrowse() else fetchMangaBrowse()
    }

    private suspend fun fetchAnimeBrowse(): List<MediaSection> {
        val (season, seasonYear) = currentAnilistSeason()
        val cutoff = System.currentTimeMillis() / 1000L - 10_000L
        val gql = """
            {
              recentUpdates: Page(page: 1, perPage: 36) {
                airingSchedules(airingAt_greater: 0, airingAt_lesser: $cutoff, sort: TIME_DESC) {
                  episode airingAt media { $ANILIST_MEDIA_FRAGMENT }
                }
              }
              trendingAnime: Page(page: 1, perPage: 20) {
                media(sort: TRENDING_DESC, type: ANIME, isAdult: false) { $ANILIST_MEDIA_FRAGMENT }
              }
              season: Page(page: 1, perPage: 24) {
                media(sort: POPULARITY_DESC, type: ANIME, isAdult: false, season: $season, seasonYear: $seasonYear) { $ANILIST_MEDIA_FRAGMENT }
              }
              movies: Page(page: 1, perPage: 20) {
                media(sort: POPULARITY_DESC, type: ANIME, isAdult: false, format: MOVIE) { $ANILIST_MEDIA_FRAGMENT }
              }
              topRated: Page(page: 1, perPage: 20) {
                media(sort: SCORE_DESC, type: ANIME, isAdult: false, format: TV) { $ANILIST_MEDIA_FRAGMENT }
              }
              mostFav: Page(page: 1, perPage: 20) {
                media(sort: FAVOURITES_DESC, type: ANIME, isAdult: false, format: TV) { $ANILIST_MEDIA_FRAGMENT }
              }
              popular: Page(page: 1, perPage: 24) {
                media(sort: POPULARITY_DESC, type: ANIME, isAdult: false) { $ANILIST_MEDIA_FRAGMENT }
              }
            }
        """.trimIndent()

        val data = execute(gql)
        val sections = mutableListOf<MediaSection>()
        val recent = parseRecentUpdates(data["recentUpdates"] as? JsonObject)
        if (recent.isNotEmpty()) sections += MediaSection("Recent Updates", recent)

        val defs = listOf(
            "trendingAnime" to "Trending Now",
            "season" to "Popular This Season",
            "movies" to "Trending Movies",
            "topRated" to "Top Rated Series",
            "mostFav" to "Most Favourite Series",
            "popular" to "Popular Anime",
        )
        for ((alias, title) in defs) {
            val items = parsePageMedia(data[alias] as? JsonObject)
            if (items.isNotEmpty()) sections += MediaSection(title, items)
        }
        return sections
    }

    private suspend fun fetchMangaBrowse(): List<MediaSection> {
        val gql = """
            {
              trending: Page(page: 1, perPage: 20) {
                media(sort: TRENDING_DESC, type: MANGA, isAdult: false, countryOfOrigin: JP) { $ANILIST_MEDIA_FRAGMENT }
              }
              manhwa: Page(page: 1, perPage: 20) {
                media(sort: POPULARITY_DESC, type: MANGA, isAdult: false, countryOfOrigin: KR) { $ANILIST_MEDIA_FRAGMENT }
              }
              novels: Page(page: 1, perPage: 20) {
                media(sort: POPULARITY_DESC, type: MANGA, isAdult: false, format: NOVEL, countryOfOrigin: JP) { $ANILIST_MEDIA_FRAGMENT }
              }
              topRated: Page(page: 1, perPage: 20) {
                media(sort: SCORE_DESC, type: MANGA, isAdult: false) { $ANILIST_MEDIA_FRAGMENT }
              }
              mostFav: Page(page: 1, perPage: 20) {
                media(sort: FAVOURITES_DESC, type: MANGA, isAdult: false) { $ANILIST_MEDIA_FRAGMENT }
              }
              popular: Page(page: 1, perPage: 24) {
                media(sort: POPULARITY_DESC, type: MANGA, isAdult: false, countryOfOrigin: JP) { $ANILIST_MEDIA_FRAGMENT }
              }
            }
        """.trimIndent()

        val data = execute(gql)
        val defs = listOf(
            "trending" to "Trending Now",
            "manhwa" to "Trending Manhwa",
            "novels" to "Trending Novels",
            "topRated" to "Top Rated Manga",
            "mostFav" to "Most Favourite Manga",
            "popular" to "Popular Manga",
        )
        return defs.mapNotNull { (alias, title) ->
            val items = parsePageMedia(data[alias] as? JsonObject)
            if (items.isNotEmpty()) MediaSection(title, items) else null
        }
    }

    suspend fun fetchHomeDiscovery(): List<MediaSection> {
        val gql = """
            {
              trendingAnime: Page(page: 1, perPage: 16) {
                media(sort: TRENDING_DESC, type: ANIME, isAdult: false) { $ANILIST_MEDIA_FRAGMENT }
              }
              trendingManga: Page(page: 1, perPage: 16) {
                media(sort: TRENDING_DESC, type: MANGA, isAdult: false) { $ANILIST_MEDIA_FRAGMENT }
              }
              topPicks: Page(page: 1, perPage: 16) {
                media(sort: SCORE_DESC, type: ANIME, isAdult: false, status: FINISHED) { $ANILIST_MEDIA_FRAGMENT }
              }
            }
        """.trimIndent()
        val data = execute(gql)
        return listOf(
            "trendingAnime" to "Trending Anime",
            "trendingManga" to "Trending Manga",
            "topPicks" to "Critically Acclaimed",
        ).mapNotNull { (alias, title) ->
            val items = parsePageMedia(data[alias] as? JsonObject)
            if (items.isNotEmpty()) MediaSection(title, items) else null
        }
    }

    suspend fun fetchMediaDetail(mediaId: String): Media {
        val idInt = mediaId.toIntOrNull() ?: throw AnilistException("Invalid media ID")
        val gql = """
            query (${'$'}id: Int!) {
              Media(id: ${'$'}id) {
                id idMal type favourites popularity meanScore episodes chapters duration status
                isFavourite siteUrl source countryOfOrigin format season seasonYear
                bannerImage genres synonyms description(asHtml: false)
                coverImage { large extraLarge }
                title { english romaji userPreferred native }
                startDate { year month day }
                endDate { year month day }
                nextAiringEpisode { episode airingAt timeUntilAiring }
                trailer { site id }
                tags { name rank isMediaSpoiler }
                studios(isMain: true) { nodes { id name siteUrl } }
                rankings { rank type allTime year season context }
                mediaListEntry {
                  id status score(format: POINT_100) progress private notes repeat updatedAt
                }
                characters(sort: [ROLE, FAVOURITES_DESC], perPage: 20, page: 1) {
                  edges {
                    role
                    voiceActors(language: JAPANESE, sort: [RELEVANCE]) {
                      id
                      name { userPreferred }
                      image { large medium }
                    }
                    node {
                      id
                      name { userPreferred }
                      image { large medium }
                    }
                  }
                }
                staff(perPage: 10, sort: [RELEVANCE, ID]) {
                  edges {
                    role
                    node {
                      id
                      name { userPreferred full }
                      image { large medium }
                    }
                  }
                }
                relations {
                  edges {
                    relationType(version: 2)
                    node { $ANILIST_MEDIA_FRAGMENT }
                  }
                }
                recommendations(sort: RATING_DESC, perPage: 14) {
                  nodes { mediaRecommendation { $ANILIST_MEDIA_FRAGMENT } }
                }
                reviews(perPage: 4, sort: SCORE_DESC) {
                  nodes {
                    id summary body(asHtml: false) rating score
                    user { name avatar { large medium } }
                  }
                }
              }
            }
        """.trimIndent()

        val vars = buildJsonObject { put("id", idInt) }
        val data = try {
            execute(gql, vars, useToken = true)
        } catch (e: AnilistException) {
            execute(gql, vars, useToken = false)
        }
        val node = data["Media"] as? JsonObject
            ?: throw AnilistException("Media not found")
        return mapAnilistDetail(node)
    }

    suspend fun search(filter: SearchFilter, page: Int = 1): SearchPage {
        return when (filter.type) {
            SearchType.CHARACTER -> searchCharacters(filter.query, page)
            SearchType.STAFF -> searchStaff(filter.query, page)
            else -> searchMedia(filter, page)
        }
    }

    private suspend fun searchMedia(filter: SearchFilter, page: Int): SearchPage {
        val isMangaType = filter.type == SearchType.MANGA || filter.type == SearchType.NOVEL
        val apiType = if (isMangaType) "MANGA" else "ANIME"
        val effectiveFormat = when {
            filter.format != null -> filter.format
            filter.type == SearchType.NOVEL -> "NOVEL"
            else -> null
        }

        val gql = """
            query (
              ${'$'}page: Int = 1,
              ${'$'}type: MediaType,
              ${'$'}search: String,
              ${'$'}format: [MediaFormat],
              ${'$'}status: MediaStatus,
              ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int,
              ${'$'}countryOfOrigin: CountryCode,
              ${'$'}genres: [String],
              ${'$'}sort: [MediaSort]
            ) {
              Page(page: ${'$'}page, perPage: 24) {
                pageInfo { currentPage hasNextPage }
                media(
                  type: ${'$'}type,
                  search: ${'$'}search,
                  format_in: ${'$'}format,
                  status: ${'$'}status,
                  season: ${'$'}season,
                  seasonYear: ${'$'}seasonYear,
                  countryOfOrigin: ${'$'}countryOfOrigin,
                  genre_in: ${'$'}genres,
                  sort: ${'$'}sort,
                  isAdult: false
                ) {
                  $ANILIST_MEDIA_FRAGMENT
                }
              }
            }
        """.trimIndent()

        val vars = buildJsonObject {
            put("page", page)
            put("type", apiType)
            if (filter.query.isNotBlank()) put("search", filter.query.trim())
            if (effectiveFormat != null) put("format", buildJsonArray { add(JsonPrimitive(effectiveFormat)) })
            if (filter.status != null) put("status", filter.status)
            if (filter.season != null && !isMangaType) put("season", filter.season)
            if (filter.seasonYear != null) put("seasonYear", filter.seasonYear)
            if (filter.countryOfOrigin != null) put("countryOfOrigin", filter.countryOfOrigin)
            if (filter.genres.isNotEmpty()) {
                put("genres", buildJsonArray { filter.genres.forEach { add(JsonPrimitive(it)) } })
            }
            put("sort", buildJsonArray { add(JsonPrimitive(filter.sort)) })
        }

        val data = execute(gql, vars)
        val pageObj = data["Page"] as? JsonObject ?: return SearchPage()
        val info = pageObj["pageInfo"] as? JsonObject
        return SearchPage(
            items = parsePageMedia(pageObj),
            currentPage = info.intOrNull("currentPage") ?: page,
            hasNextPage = info.boolOrDefault("hasNextPage", false),
        )
    }

    private suspend fun searchCharacters(query: String, page: Int): SearchPage {
        val gql = """
            query (${'$'}page: Int!, ${'$'}search: String) {
              Page(page: ${'$'}page, perPage: 24) {
                pageInfo { currentPage hasNextPage }
                characters(search: ${'$'}search, sort: FAVOURITES_DESC) {
                  id name { userPreferred full } image { large medium } gender
                }
              }
            }
        """.trimIndent()
        val vars = buildJsonObject {
            put("page", page)
            if (query.isNotBlank()) put("search", query.trim())
        }
        val data = execute(gql, vars)
        val pageObj = data["Page"] as? JsonObject ?: return SearchPage()
        val info = pageObj["pageInfo"] as? JsonObject
        val chars = (pageObj["characters"] as? JsonArray).orEmpty().mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val nameObj = obj["name"] as? JsonObject
            val imgObj = obj["image"] as? JsonObject
            CharacterInfo(
                id = obj.intOrNull("id")?.toString() ?: return@mapNotNull null,
                name = nameObj.strOrNull("userPreferred") ?: nameObj.strOrNull("full") ?: "Unknown",
                role = obj.strOrNull("gender"),
                imageUrl = imgObj.strOrNull("large") ?: imgObj.strOrNull("medium"),
            )
        }
        return SearchPage(
            characters = chars,
            currentPage = info.intOrNull("currentPage") ?: page,
            hasNextPage = info.boolOrDefault("hasNextPage", false),
        )
    }

    private suspend fun searchStaff(query: String, page: Int): SearchPage {
        val gql = """
            query (${'$'}page: Int!, ${'$'}search: String) {
              Page(page: ${'$'}page, perPage: 24) {
                pageInfo { currentPage hasNextPage }
                staff(search: ${'$'}search, sort: FAVOURITES_DESC) {
                  id name { userPreferred full } image { large medium } primaryOccupations
                }
              }
            }
        """.trimIndent()
        val vars = buildJsonObject {
            put("page", page)
            if (query.isNotBlank()) put("search", query.trim())
        }
        val data = execute(gql, vars)
        val pageObj = data["Page"] as? JsonObject ?: return SearchPage()
        val info = pageObj["pageInfo"] as? JsonObject
        val staff = (pageObj["staff"] as? JsonArray).orEmpty().mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val nameObj = obj["name"] as? JsonObject
            val imgObj = obj["image"] as? JsonObject
            val occ = (obj["primaryOccupations"] as? JsonArray)?.firstOrNull()?.let {
                (it as? JsonPrimitive)?.content
            }
            StaffInfo(
                id = obj.intOrNull("id")?.toString() ?: return@mapNotNull null,
                name = nameObj.strOrNull("userPreferred") ?: nameObj.strOrNull("full") ?: "Unknown",
                role = occ,
                imageUrl = imgObj.strOrNull("large") ?: imgObj.strOrNull("medium"),
            )
        }
        return SearchPage(
            staff = staff,
            currentPage = info.intOrNull("currentPage") ?: page,
            hasNextPage = info.boolOrDefault("hasNextPage", false),
        )
    }

    suspend fun fetchCalendar(): List<CalendarEntry> {
        val nowSec = System.currentTimeMillis() / 1000L
        val entries = mutableListOf<CalendarEntry>()
        for (page in 1..4) {
            val gql = """
                {
                  Page(page: $page, perPage: 50) {
                    pageInfo { hasNextPage }
                    airingSchedules(
                      airingAt_greater: ${nowSec - 86_400L},
                      airingAt_lesser: ${nowSec + 86_400L * 6L},
                      sort: TIME
                    ) {
                      episode airingAt
                      media { $ANILIST_MEDIA_FRAGMENT }
                    }
                  }
                }
            """.trimIndent()
            val data = execute(gql)
            val pageObj = data["Page"] as? JsonObject ?: break
            val schedules = (pageObj["airingSchedules"] as? JsonArray).orEmpty()
            for (el in schedules) {
                val obj = el as? JsonObject ?: continue
                val mediaObj = obj["media"] as? JsonObject ?: continue
                if (mediaObj.boolOrDefault("isAdult", false)) continue
                val origin = mediaObj.strOrNull("countryOfOrigin")
                if (origin != null && origin != "JP") continue
                val ep = obj.intOrNull("episode") ?: continue
                val airingAt = obj.longOrNull("airingAt") ?: continue
                entries += CalendarEntry(
                    media = mapAnilistMedia(mediaObj),
                    episode = ep,
                    airingAtEpochSec = airingAt,
                )
            }
            val hasNext = (pageObj["pageInfo"] as? JsonObject).boolOrDefault("hasNextPage", false)
            if (!hasNext) break
        }
        return entries
    }

    suspend fun fetchViewer(explicitToken: String? = null): ViewerProfile {
        val gql = """
            {
              Viewer {
                id
                name
                avatar { large medium }
                bannerImage
                statistics {
                  anime { episodesWatched meanScore }
                  manga { chaptersRead }
                }
              }
            }
        """.trimIndent()
        val data = if (explicitToken != null) {
            val payload = buildJsonObject { put("query", gql) }.toString()
            withContext(Dispatchers.IO) {
                val req = Request.Builder()
                    .url(endpoint)
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer ${explicitToken.trim()}")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val root = json.parseToJsonElement(body).jsonObject
                    val errors = root["errors"] as? JsonArray
                    if (!errors.isNullOrEmpty()) {
                        throw AnilistException(
                            errors.first().jsonObject["message"]?.jsonPrimitive?.content ?: "Invalid token",
                        )
                    }
                    root["data"]?.jsonObject ?: throw AnilistException("Invalid response")
                }
            }
        } else {
            execute(gql, useToken = true)
        }
        val viewer = data["Viewer"] as? JsonObject ?: throw AnilistException("Unable to load AniList profile")
        val avatar = viewer["avatar"] as? JsonObject
        val stats = viewer["statistics"] as? JsonObject
        val animeStats = stats?.get("anime") as? JsonObject
        val mangaStats = stats?.get("manga") as? JsonObject
        return ViewerProfile(
            id = viewer.intOrNull("id") ?: 0,
            name = viewer.strOrNull("name") ?: "AniList User",
            avatarUrl = avatar.strOrNull("large") ?: avatar.strOrNull("medium"),
            bannerUrl = viewer.strOrNull("bannerImage"),
            episodesWatched = animeStats.intOrNull("episodesWatched") ?: 0,
            chaptersRead = mangaStats.intOrNull("chaptersRead") ?: 0,
            meanScore = animeStats.doubleOrNull("meanScore") ?: 0.0,
        )
    }

    suspend fun fetchUserLibrary(userId: Int, isAnime: Boolean): List<Media> {
        val type = if (isAnime) "ANIME" else "MANGA"
        val gql = """
            {
              MediaListCollection(userId: $userId, type: $type) {
                lists {
                  entries {
                    id status progress score(format: POINT_100) repeat private notes updatedAt
                    media { $ANILIST_MEDIA_FRAGMENT }
                  }
                }
              }
            }
        """.trimIndent()
        val data = execute(gql, useToken = true)
        val collection = data["MediaListCollection"] as? JsonObject ?: return emptyList()
        val out = mutableListOf<Media>()
        val lists = (collection["lists"] as? JsonArray).orEmpty()
        for (listEl in lists) {
            val entries = (listEl as? JsonObject)?.get("entries") as? JsonArray ?: continue
            for (entryEl in entries) {
                val entryObj = entryEl as? JsonObject ?: continue
                val mediaObj = entryObj["media"] as? JsonObject ?: continue
                val base = mapAnilistMedia(mediaObj)
                out += base.copy(
                    userStatus = entryObj.strOrNull("status") ?: base.userStatus,
                    userProgress = entryObj.intOrNull("progress") ?: base.userProgress,
                    userScore = entryObj.intOrNull("score") ?: base.userScore,
                    userRepeat = entryObj.intOrNull("repeat") ?: base.userRepeat,
                    userNotes = entryObj.strOrNull("notes") ?: base.userNotes,
                    userPrivate = entryObj.boolOrDefault("private", base.userPrivate),
                    userUpdatedAt = (entryObj.longOrNull("updatedAt") ?: 0L) * 1000L,
                )
            }
        }
        return out
    }

    suspend fun saveRemoteListEntry(
        mediaId: String,
        status: String,
        progress: Int,
        scoreRaw: Int,
        repeat: Int,
        notes: String?,
        isPrivate: Boolean,
    ) {
        if (tokenProvider().isBlank()) return
        val idInt = mediaId.toIntOrNull() ?: return
        val gql = """
            mutation (
              ${'$'}mediaId: Int,
              ${'$'}status: MediaListStatus,
              ${'$'}progress: Int,
              ${'$'}scoreRaw: Int,
              ${'$'}repeat: Int,
              ${'$'}notes: String,
              ${'$'}private: Boolean
            ) {
              SaveMediaListEntry(
                mediaId: ${'$'}mediaId,
                status: ${'$'}status,
                progress: ${'$'}progress,
                scoreRaw: ${'$'}scoreRaw,
                repeat: ${'$'}repeat,
                notes: ${'$'}notes,
                private: ${'$'}private
              ) { id }
            }
        """.trimIndent()
        val vars = buildJsonObject {
            put("mediaId", idInt)
            put("status", status)
            put("progress", progress)
            put("scoreRaw", scoreRaw)
            put("repeat", repeat)
            if (notes != null) put("notes", notes) else put("notes", JsonNull)
            put("private", isPrivate)
        }
        runCatching { execute(gql, vars, useToken = true) }
    }

    private fun currentAnilistSeason(): Pair<String, Int> {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val season = when (month) {
            12, 1, 2 -> "WINTER"
            3, 4, 5 -> "SPRING"
            6, 7, 8 -> "SUMMER"
            else -> "FALL"
        }
        val seasonYear = if (month == 12) year + 1 else year
        return season to seasonYear
    }
}
