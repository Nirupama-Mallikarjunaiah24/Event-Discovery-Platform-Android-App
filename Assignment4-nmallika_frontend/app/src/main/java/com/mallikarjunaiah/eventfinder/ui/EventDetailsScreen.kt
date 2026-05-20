package com.mallikarjunaiah.eventfinder.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mallikarjunaiah.eventfinder.network.ApiService
import com.mallikarjunaiah.eventfinder.network.Event
import kotlinx.coroutines.launch
import org.json.JSONObject
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items

import androidx.compose.material.icons.outlined.Star
import com.mallikarjunaiah.eventfinder.data.FavoriteEvent
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EventDetailsScreen(
    event: Event,
    favorites: List<FavoriteEvent>,
    onAddFavorite: (Event) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onBack: () -> Unit
) {
    val pagerState = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isFavorite = favorites.any { it.id == event.id }

    var details by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(event.id) {
        details = ApiService.getEventDetails(event.id)
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text(
                        text = event.name,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isFavorite) {
                                onRemoveFavorite(event.id)
                            } else {
                                onAddFavorite(event)
                            }
                        }
                    ) {
                        Icon(
                            imageVector =
                                if (isFavorite) Icons.Filled.Star
                                else Icons.Outlined.Star,
                            tint =
                                if (isFavorite) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            contentDescription = "Favorite"
                        )
                    }
                }

            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            // ---------- TABS WITH ICONS ----------
            val tabs = listOf(
                Icons.Outlined.Info to "Details",
                Icons.Outlined.Person to "Artist",
                Icons.Outlined.Theaters to "Venue"
            )

            TabRow(selectedTabIndex = pagerState.currentPage) {
                tabs.forEachIndexed { index, (icon, title) ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        icon = { Icon(icon, contentDescription = title) },
                        text = { Text(title) }
                    )
                }
            }

            // ---------- PAGES ----------
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                if (loading || details == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    when (page) {
                        0 -> DetailsTab(details!!)
                        1 -> ArtistTab(details!!)
                        2 -> VenueTab(details!!)
                    }
                }
            }
        }
    }
}

/* ================= DETAILS TAB ================= */

@Composable
private fun DetailsTab(root: JSONObject) {
    val context = LocalContext.current

    val start = root.optJSONObject("dates")?.optJSONObject("start")
    val date = start?.optString("localDate") ?: "N/A"
    val time = start?.optString("localTime") ?: ""
    val statusRaw = root.optJSONObject("dates")
        ?.optJSONObject("status")
        ?.optString("code")
        ?: "N/A"

    // Nicely formatted status: ONSALE -> On Sale
    val status = statusRaw
        .lowercase()
        .replace('_', ' ')
        .split(' ')
        .joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }

    val eventUrl = root.optString("url", "")
    val seatMapUrl = root.optJSONObject("seatmap")?.optString("staticUrl")

    // Artists (comma-separated)
    val artists = buildString {
        val attractions = root.optJSONObject("_embedded")
            ?.optJSONArray("attractions")
        if (attractions != null) {
            for (i in 0 until attractions.length()) {
                val name = attractions
                    .optJSONObject(i)
                    ?.optString("name")
                    ?.takeIf { !it.isNullOrBlank() }
                if (name != null) {
                    if (isNotEmpty()) append(", ")
                    append(name)
                }
            }
        }
    }

    // Venue name
    val venueName = root.optJSONObject("_embedded")
        ?.optJSONArray("venues")
        ?.optJSONObject(0)
        ?.optString("name")
        ?: ""

    // Genres (segment + genre, skipping "Undefined"/blank)
    val genreTags = mutableListOf<String>()
    root.optJSONArray("classifications")
        ?.optJSONObject(0)
        ?.let { cls ->
            listOf(
                cls.optJSONObject("segment")?.optString("name"),
                cls.optJSONObject("genre")?.optString("name")
            ).forEach { g ->
                val v = g ?: ""
                if (v.isNotBlank() && !v.equals("Undefined", ignoreCase = true)) {
                    genreTags.add(v)
                }
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp) // smaller top gap
    ) {

        // --- Event card ---
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(16.dp)) {

                // Header row: title + icons (matches reference)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Event", style = MaterialTheme.typography.titleMedium)

                    if (eventUrl.startsWith("http")) {
                        Row {
                            IconButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(eventUrl))
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.OpenInNew,
                                    contentDescription = "Open event"
                                )
                            }
                            IconButton(
                                onClick = {
                                    val i = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, eventUrl)
                                    }
                                    context.startActivity(i)
                                }
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = "Share"
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Date
                Text("Date", fontWeight = FontWeight.Medium)
                Text(
                    text = if (time.isNotBlank()) "$date $time" else date,
                    style = MaterialTheme.typography.bodyLarge
                )

                // Artists
                if (artists.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Artists", fontWeight = FontWeight.Medium)
                    Text(
                        text = artists,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                // Venue
                if (venueName.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Venue", fontWeight = FontWeight.Medium)
                    Text(
                        text = venueName,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                // Genres as small chips
                if (genreTags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Genres", fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        genreTags.forEach { g ->
                            AssistChip(
                                onClick = {},
                                label = { Text(g) }
                            )
                        }
                    }
                }

                // Ticket status
                Spacer(Modifier.height(12.dp))
                Text("Ticket Status", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                AssistChip(
                    onClick = {},
                    label = { Text(status) }
                )
            }
        }

        // --- Seatmap section ---
        if (!seatMapUrl.isNullOrBlank()) {
            Spacer(Modifier.height(20.dp))
            Text("Seatmap", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            Card(shape = RoundedCornerShape(16.dp)) {
                AsyncImage(
                    model = seatMapUrl,
                    contentDescription = "Seat Map",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }
        }
    }
}

/* ================= ARTIST TAB ================= */

@Composable
private fun ArtistTab(root: JSONObject) {
    val context = LocalContext.current
    var artistData by remember { mutableStateOf<JSONObject?>(null) }

    LaunchedEffect(root) {
        val name = root.optJSONObject("_embedded")
            ?.optJSONArray("attractions")
            ?.optJSONObject(0)
            ?.optString("name")

        if (!name.isNullOrBlank()) {
            artistData = ApiService.getArtistDetails(name)
        }
    }

    val artist = artistData?.optJSONObject("artist") ?: return
    val albums = artistData?.optJSONArray("albums")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {


        Text("ARTIST", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        Card(shape = RoundedCornerShape(16.dp)) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = artist.optString("image"),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp)
                )

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    Text(artist.optString("name"), fontWeight = FontWeight.Bold)
                    Text("Followers: ${artist.optLong("followers")}")
                    Text("Popularity: ${artist.optInt("popularity")}%")
                }

                val url = artist.optString("spotify_url")
                if (url.startsWith("http")) {
                    IconButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open in Spotify")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("ALBUMS", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        if (albums != null) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(albums.length()) { i ->
                    val a = albums.getJSONObject(i)
                    val link = a.optString("spotify_url")

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(8.dp)
                                .fillMaxWidth()
                        ) {
                            AsyncImage(
                                model = a.optString("image"),
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = a.optString("name"),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2
                            )

                            Text(
                                text = a.optString("release_date"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (link.startsWith("http")) {
                                Spacer(Modifier.height(4.dp))
                                TextButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(link))
                                        )
                                    }
                                ) {
                                    Text("Open in Spotify")
                                }
                            }
                        }
                    }
                }
            }
        }

    }
}
/* ================= VENUE TAB ================= */

@Composable
private fun VenueTab(root: JSONObject) {
    val context = LocalContext.current

    // 1) Get the venue object from _embedded.venues[0]
    val venue = root
        .optJSONObject("_embedded")
        ?.optJSONArray("venues")
        ?.optJSONObject(0)

    if (venue == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No venue information available")
        }
        return
    }

    // 2) Extract fields (including url)
    val venueName = venue.optString("name", "Unknown venue")
    val addressLine = venue.optJSONObject("address")?.optString("line1", "") ?: ""
    val city = venue.optJSONObject("city")?.optString("name", "") ?: ""
    val state = venue.optJSONObject("state")?.optString("stateCode", "") ?: ""
    val postalCode = venue.optString("postalCode", "")
    val venueUrl = venue.optString("url", "").trim()   // 👈 IMPORTANT
    val venueImage = venue.optJSONArray("images")
        ?.optJSONObject(0)
        ?.optString("url", "")

    val fullAddress = listOf(addressLine, city, state, postalCode)
        .filter { it.isNotBlank() }
        .joinToString(", ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {

        Text("VENUE", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {

                if (!venueImage.isNullOrBlank()) {
                    AsyncImage(
                        model = venueImage,
                        contentDescription = venueName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Text(venueName, fontWeight = FontWeight.Bold)
                if (fullAddress.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(fullAddress)
                }

                // 3) Show link ONLY if url is really there
                if (venueUrl.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(venueUrl))
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = "Open venue"
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("More events at this venue")
                    }
                }
            }
        }
    }
}
