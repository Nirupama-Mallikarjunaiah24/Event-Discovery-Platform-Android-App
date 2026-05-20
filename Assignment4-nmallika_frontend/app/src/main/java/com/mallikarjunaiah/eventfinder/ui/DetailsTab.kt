package com.mallikarjunaiah.eventfinder.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mallikarjunaiah.eventfinder.network.Event

@Composable
fun DetailsTab(event: Event?) {
    if (event == null) return

    Card(
        modifier = Modifier.padding(16.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // -------- DATE & TIME --------
            Text(text = "Date", fontWeight = FontWeight.Bold)
            Text(
                text = buildString {
                    append(event.date)
                    if (!event.time.isNullOrBlank()) {
                        append(" ")
                        append(event.time)
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // -------- VENUE --------
            Text(text = "Venue", fontWeight = FontWeight.Bold)
            Text(text = event.venue)

            Spacer(modifier = Modifier.height(12.dp))

            // -------- GENRE --------
            Text(text = "Genres", fontWeight = FontWeight.Bold)

            Row {
                AssistChip(
                    onClick = {},
                    label = {
                        Text(text = event.genre ?: "N/A")
                    }
                )
            }
        }
    }
}
