package com.dartotsu.app.data.remote

import com.dartotsu.app.data.model.CharacterInfo
import com.dartotsu.app.data.model.FuzzyDate
import com.dartotsu.app.data.model.Media
import com.dartotsu.app.data.model.ReviewInfo
import com.dartotsu.app.data.model.StaffInfo
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

const val ANILIST_MEDIA_FRAGMENT = """
  id
  idMal
  isAdult
  status
  chapters
  episodes
  nextAiringEpisode { episode airingAt timeUntilAiring }
  type
  meanScore
  popularity
  favourites
  isFavourite
  format
  bannerImage
  countryOfOrigin
  genres
  coverImage { large extraLarge }
  title { english romaji userPreferred native }
  mediaListEntry { id progress private score(format: POINT_100) status repeat notes updatedAt }
"""

internal fun JsonObject?.strOrNull(key: String): String? {
    val el = this?.get(key) ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }
}

internal fun JsonObject?.intOrNull(key: String): Int? =
    (this?.get(key) as? JsonPrimitive)?.intOrNull

internal fun JsonObject?.longOrNull(key: String): Long? =
    (this?.get(key) as? JsonPrimitive)?.longOrNull

internal fun JsonObject?.doubleOrNull(key: String): Double? =
    (this?.get(key) as? JsonPrimitive)?.doubleOrNull

internal fun JsonObject?.boolOrDefault(key: String, default: Boolean): Boolean =
    (this?.get(key) as? JsonPrimitive)?.booleanOrNull ?: default

fun stripHtml(input: String?): String {
    if (input.isNullOrBlank()) return ""
    return input
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&#039;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

private fun parseFuzzyDate(obj: JsonObject?): FuzzyDate? {
    if (obj == null) return null
    val y = obj.intOrNull("year")
    val m = obj.intOrNull("month")
    val d = obj.intOrNull("day")
    if (y == null && m == null && d == null) return null
    return FuzzyDate(y, m, d)
}

fun parsePageMedia(pageObj: JsonObject?): List<Media> {
    val arr = pageObj?.get("media") as? JsonArray ?: return emptyList()
    return arr.mapNotNull { (it as? JsonObject)?.let { node -> mapAnilistMedia(node) } }
}

fun parseRecentUpdates(pageObj: JsonObject?): List<Media> {
    val arr = pageObj?.get("airingSchedules") as? JsonArray ?: return emptyList()
    val seen = mutableSetOf<String>()
    val result = mutableListOf<Media>()
    for (el in arr) {
        val obj = el as? JsonObject ?: continue
        val mediaObj = obj["media"] as? JsonObject ?: continue
        if (mediaObj.boolOrDefault("isAdult", false)) continue
        val id = mediaObj.intOrNull("id")?.toString() ?: continue
        if (seen.add(id)) {
            val ep = obj.intOrNull("episode")
            val m = mapAnilistMedia(mediaObj)
            result += if (ep != null) m.copy(nextAiringEpisode = ep) else m
        }
    }
    return result
}

fun mapAnilistMedia(node: JsonObject, relationType: String? = null): Media {
    val id = node.intOrNull("id")?.toString() ?: "0"
    val type = node.strOrNull("type")
    val isAnime = type != "MANGA"
    val title = node["title"] as? JsonObject
    val cover = node["coverImage"] as? JsonObject
    val entry = node["mediaListEntry"] as? JsonObject
    val airing = node["nextAiringEpisode"] as? JsonObject
    val genres = (node["genres"] as? JsonArray)?.mapNotNull {
        (it as? JsonPrimitive)?.content
    }.orEmpty()

    return Media(
        id = id,
        idMal = node.intOrNull("idMal"),
        isAnime = isAnime,
        titleEnglish = title.strOrNull("english"),
        titleRomaji = title.strOrNull("romaji"),
        titleNative = title.strOrNull("native"),
        titlePreferred = title.strOrNull("userPreferred"),
        coverUrl = cover.strOrNull("extraLarge") ?: cover.strOrNull("large"),
        bannerUrl = node.strOrNull("bannerImage"),
        description = stripHtml(node.strOrNull("description")).ifBlank { null },
        status = node.strOrNull("status"),
        format = node.strOrNull("format"),
        countryOfOrigin = node.strOrNull("countryOfOrigin"),
        meanScore = node.intOrNull("meanScore"),
        popularity = node.intOrNull("popularity"),
        favourites = node.intOrNull("favourites"),
        episodes = node.intOrNull("episodes"),
        chapters = node.intOrNull("chapters"),
        nextAiringEpisode = airing.intOrNull("episode"),
        timeUntilAiring = airing.intOrNull("timeUntilAiring"),
        airingAt = airing.longOrNull("airingAt"),
        genres = genres,
        siteUrl = node.strOrNull("siteUrl") ?: "https://anilist.co/${if (isAnime) "anime" else "manga"}/$id",
        relationType = relationType,
        isAdult = node.boolOrDefault("isAdult", false),
        isFavourite = node.boolOrDefault("isFavourite", false),
        userStatus = entry.strOrNull("status"),
        userProgress = entry.intOrNull("progress") ?: 0,
        userScore = entry.intOrNull("score") ?: 0,
        userRepeat = entry.intOrNull("repeat") ?: 0,
        userNotes = entry.strOrNull("notes"),
        userPrivate = entry.boolOrDefault("private", false),
        userUpdatedAt = (entry.longOrNull("updatedAt") ?: 0L) * 1000L,
    )
}

fun mapAnilistDetail(node: JsonObject): Media {
    val base = mapAnilistMedia(node)
    val trailerObj = node["trailer"] as? JsonObject
    val trailerUrl = if (trailerObj.strOrNull("site") == "youtube") {
        trailerObj.strOrNull("id")?.let { "https://www.youtube.com/watch?v=$it" }
    } else {
        null
    }

    val tags = (node["tags"] as? JsonArray).orEmpty().mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        if (obj.boolOrDefault("isMediaSpoiler", false)) return@mapNotNull null
        val name = obj.strOrNull("name") ?: return@mapNotNull null
        val rank = obj.intOrNull("rank")
        if (rank != null) "$name · $rank%" else name
    }.take(16)

    val rankings = (node["rankings"] as? JsonArray).orEmpty().mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val rank = obj.intOrNull("rank") ?: return@mapNotNull null
        val context = obj.strOrNull("context")?.replaceFirstChar { it.uppercase() } ?: return@mapNotNull null
        val period = when {
            obj.boolOrDefault("allTime", false) -> "All Time"
            obj.strOrNull("season") != null && obj.intOrNull("year") != null ->
                "${obj.strOrNull("season")!!.lowercase().replaceFirstChar { it.uppercase() }} ${obj.intOrNull("year")}"
            obj.intOrNull("year") != null -> obj.intOrNull("year").toString()
            else -> ""
        }
        "#$rank $context${if (period.isNotEmpty()) " ($period)" else ""}"
    }.take(4)

    val studioName = ((node["studios"] as? JsonObject)?.get("nodes") as? JsonArray)
        ?.firstOrNull()
        ?.let { (it as? JsonObject).strOrNull("name") }

    val characters = ((node["characters"] as? JsonObject)?.get("edges") as? JsonArray).orEmpty().mapNotNull { el ->
        val edge = el as? JsonObject ?: return@mapNotNull null
        val charNode = edge["node"] as? JsonObject ?: return@mapNotNull null
        val va = (edge["voiceActors"] as? JsonArray)?.firstOrNull() as? JsonObject
        CharacterInfo(
            id = charNode.intOrNull("id")?.toString() ?: return@mapNotNull null,
            name = (charNode["name"] as? JsonObject).strOrNull("userPreferred") ?: "Unknown",
            role = edge.strOrNull("role")?.lowercase()?.replaceFirstChar { it.uppercase() },
            imageUrl = (charNode["image"] as? JsonObject).let { it.strOrNull("large") ?: it.strOrNull("medium") },
            voiceActorName = (va?.get("name") as? JsonObject).strOrNull("userPreferred"),
            voiceActorImage = (va?.get("image") as? JsonObject).let { it.strOrNull("large") ?: it.strOrNull("medium") },
        )
    }

    val staff = ((node["staff"] as? JsonObject)?.get("edges") as? JsonArray).orEmpty().mapNotNull { el ->
        val edge = el as? JsonObject ?: return@mapNotNull null
        val sNode = edge["node"] as? JsonObject ?: return@mapNotNull null
        StaffInfo(
            id = sNode.intOrNull("id")?.toString() ?: return@mapNotNull null,
            name = (sNode["name"] as? JsonObject).strOrNull("userPreferred") ?: "Unknown",
            role = edge.strOrNull("role"),
            imageUrl = (sNode["image"] as? JsonObject).let { it.strOrNull("large") ?: it.strOrNull("medium") },
        )
    }

    val relations = ((node["relations"] as? JsonObject)?.get("edges") as? JsonArray).orEmpty().mapNotNull { el ->
        val edge = el as? JsonObject ?: return@mapNotNull null
        val rNode = edge["node"] as? JsonObject ?: return@mapNotNull null
        val rel = edge.strOrNull("relationType")
            ?.replace('_', ' ')
            ?.lowercase()
            ?.replaceFirstChar { it.uppercase() }
        mapAnilistMedia(rNode, relationType = rel)
    }.sortedByDescending { it.popularity ?: 0 }

    val recommendations = ((node["recommendations"] as? JsonObject)?.get("nodes") as? JsonArray).orEmpty().mapNotNull { el ->
        val rNode = (el as? JsonObject)?.get("mediaRecommendation") as? JsonObject ?: return@mapNotNull null
        mapAnilistMedia(rNode)
    }

    val reviews = ((node["reviews"] as? JsonObject)?.get("nodes") as? JsonArray).orEmpty().mapNotNull { el ->
        val rObj = el as? JsonObject ?: return@mapNotNull null
        val uObj = rObj["user"] as? JsonObject
        ReviewInfo(
            id = rObj.intOrNull("id") ?: return@mapNotNull null,
            userName = uObj.strOrNull("name") ?: "Reviewer",
            userAvatar = (uObj?.get("avatar") as? JsonObject).let { it.strOrNull("large") ?: it.strOrNull("medium") },
            summary = stripHtml(rObj.strOrNull("summary")).ifBlank { null },
            body = stripHtml(rObj.strOrNull("body")).ifBlank { null },
            score = rObj.intOrNull("score"),
            rating = rObj.intOrNull("rating"),
        )
    }

    return base.copy(
        source = node.strOrNull("source")
            ?.replace('_', ' ')
            ?.lowercase()
            ?.split(' ')
            ?.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } },
        season = node.strOrNull("season")?.lowercase()?.replaceFirstChar { it.uppercase() },
        seasonYear = node.intOrNull("seasonYear"),
        duration = node.intOrNull("duration"),
        startDate = parseFuzzyDate(node["startDate"] as? JsonObject),
        endDate = parseFuzzyDate(node["endDate"] as? JsonObject),
        trailerUrl = trailerUrl,
        studioName = studioName,
        tags = tags,
        rankings = rankings,
        characters = characters,
        staff = staff,
        relations = relations,
        recommendations = recommendations,
        reviews = reviews,
    )
}
