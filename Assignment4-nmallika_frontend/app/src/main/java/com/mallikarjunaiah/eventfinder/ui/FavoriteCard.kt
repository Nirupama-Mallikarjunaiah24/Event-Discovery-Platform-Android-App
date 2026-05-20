package com.mallikarjunaiah.eventfinder.ui

import androidx.compose.runtime.Composable
import com.mallikarjunaiah.eventfinder.data.FavoriteEvent

@Composable
fun FavoriteCard(
    favorite: FavoriteEvent,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    EventCard(
        title = favorite.name,
        venue = favorite.venue,
        dateTime = buildString {
            append(favorite.date)
            if (!favorite.time.isNullOrBlank()) {
                append(" ")
                append(favorite.time)
            }
        },
        genre = favorite.genre ?: "N/A",
        imageUrl = favorite.imageUrl,
        isFavorite = true,
        onToggleFavorite = onRemove, // HomeScreen passes no-op → read-only
        onClick = onClick
    )
}
