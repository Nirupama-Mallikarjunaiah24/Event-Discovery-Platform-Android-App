package com.mallikarjunaiah.eventfinder.data
data class FavoriteEvent(
    val id: String,
    val name: String,
    val date: String,
    val time: String? = null,
    val venue: String,
    val genre: String? = null,
    val imageUrl: String? = null,
    val addedAt: Long
)


