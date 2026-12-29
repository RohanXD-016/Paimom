package com.dartotsu.app.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable data object Main : Route
    @Serializable data class Detail(val mediaId: String, val isAnime: Boolean = true) : Route
    @Serializable data class Search(
        val typeName: String = "ANIME",
        val initialGenre: String? = null,
        val initialQuery: String? = null,
    ) : Route
    @Serializable data object Calendar : Route
    @Serializable data class MyLists(val isAnime: Boolean = true) : Route
    @Serializable data object Settings : Route
}
