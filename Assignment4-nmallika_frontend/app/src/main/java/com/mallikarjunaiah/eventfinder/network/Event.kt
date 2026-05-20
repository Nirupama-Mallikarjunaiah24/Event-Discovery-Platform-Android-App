package com.mallikarjunaiah.eventfinder.network

data class Event(
    val id: String,
    val name: String,
    val date: String,
    val time: String,
    val venue: String,
    val genre: String?,
    val imageUrl: String?
)
