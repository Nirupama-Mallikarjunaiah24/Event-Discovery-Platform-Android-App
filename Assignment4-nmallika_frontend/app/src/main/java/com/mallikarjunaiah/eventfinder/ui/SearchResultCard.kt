package com.mallikarjunaiah.eventfinder.ui

import androidx.compose.runtime.Composable
import com.mallikarjunaiah.eventfinder.data.FavoriteEvent
import com.mallikarjunaiah.eventfinder.network.Event

@Composable
fun SearchResultCard(
    event: Event,
    favorites: List<FavoriteEvent>,
    onAddFavorite: (Event) -> Unit,
    onClick: (Event) -> Unit
) {
    val isFavorite = favorites.any { it.id == event.id }

    EventCard(
        title = event.name,
        venue = event.venue,
        dateTime = "${event.date} ${event.time ?: ""}",
        genre = event.genre ?: "N/A",
        imageUrl = event.imageUrl,
        isFavorite = isFavorite,
        onToggleFavorite = {
            if (!isFavorite) onAddFavorite(event)
        },
        onClick = { onClick(event) }
    )
}

