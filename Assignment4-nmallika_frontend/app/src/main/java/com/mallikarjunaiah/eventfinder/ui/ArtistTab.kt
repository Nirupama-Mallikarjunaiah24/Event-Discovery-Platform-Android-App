package com.mallikarjunaiah.eventfinder.ui
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mallikarjunaiah.eventfinder.network.Event

@Composable
fun ArtistTab(event: Event?) {
    Text(
        "Artist information will appear here",
        modifier = Modifier.padding(16.dp)
    )
}
