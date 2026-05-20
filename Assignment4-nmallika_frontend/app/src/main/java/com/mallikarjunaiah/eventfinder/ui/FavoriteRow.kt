package com.mallikarjunaiah.eventfinder.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mallikarjunaiah.eventfinder.data.FavoriteEvent
import com.mallikarjunaiah.eventfinder.ui.utils.timeAgo

@Composable
fun FavoriteRow(
    favorite: FavoriteEvent,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = favorite.imageUrl,
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .padding(end = 12.dp),
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = favorite.name,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${favorite.date}${if (!favorite.time.isNullOrBlank()) ", ${favorite.time}" else ""}",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // “X seconds ago”
        Text(
            text = timeAgo(favorite.addedAt),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(end = 8.dp)
        )

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null
        )
    }
}
