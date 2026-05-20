package com.mallikarjunaiah.eventfinder.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mallikarjunaiah.eventfinder.data.FavoriteEvent
import com.mallikarjunaiah.eventfinder.network.ApiService
import com.mallikarjunaiah.eventfinder.network.Event
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    favorites: List<FavoriteEvent>,
    onAddFavorite: (Event) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onBack: () -> Unit,
    onEventClick: (Event) -> Unit
) {
    // ---------------- STATE ----------------
    var keyword by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Event>>(emptyList()) }

    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var showDropdown by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var hasSearched by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    var distance by remember { mutableStateOf(10) }

    // ----------- GENRE TABS -----------
    val genres = listOf("All", "Music", "Sports", "Arts & Theatre", "Miscellaneous")

    val genreSegmentIds = listOf(
        null,                               // All
        "KZFzniwnSyZfZ7v7nJ",               // Music
        "KZFzniwnSyZfZ7v7nE",               // Sports
        "KZFzniwnSyZfZ7v7na",              // Arts & Theatre
        "KZFzniwnSyZfZ7v7n1"                // Miscellaneous
    )

    val genrePagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { genres.size }
    )

    val selectedSegmentId = genreSegmentIds[genrePagerState.currentPage]

    val scope = rememberCoroutineScope()

    // ---------------- AUTOCOMPLETE (DEBOUNCED) ----------------
    LaunchedEffect(keyword) {
        if (keyword.length < 2) {
            suggestions = emptyList()
            showDropdown = false
            return@LaunchedEffect
        }

        delay(300)

        try {
            val res = ApiService.suggest(keyword)
            suggestions = res
            showDropdown = res.isNotEmpty()
        } catch (_: Exception) {
            suggestions = emptyList()
            showDropdown = false
        }
    }

    // ---------------- SEARCH FUNCTION ----------------
    fun runSearch() {
        if (keyword.isBlank()) {
            error = "Keyword is required"
            return
        }

        searchJob?.cancel()

        searchJob = scope.launch {
            isLoading = true
            error = null

            try {
                val (lat, lon) =
                    if (location.isBlank()) ApiService.autoDetectLocation()
                    else 0.0 to 0.0   // backend will geocode manually entered location

                results = ApiService.searchEvents(
                    keyword = keyword,
                    lat = lat,
                    lon = lon,
                    radius = distance,
                    segmentId = selectedSegmentId,
                    location = location.ifBlank { null }
                )

                hasSearched = true
            } catch (_: Exception) {
                error = "Search failed"
            } finally {
                isLoading = false
            }
        }
    }

    // Re-run search when genre or distance changes AFTER first search
    LaunchedEffect(genrePagerState.currentPage, distance) {
        if (hasSearched && keyword.isNotBlank()) {
            runSearch()
        }
    }

    // ---------------- UI ----------------
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {

            // Back button
            TextButton(onClick = onBack) {
                Text("← Back")
            }

            // Keyword
            Box {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    placeholder = { Text("Keyword *") },
                    modifier = Modifier.fillMaxWidth()
                )

                DropdownMenu(
                    expanded = showDropdown && suggestions.isNotEmpty(),
                    onDismissRequest = { showDropdown = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    suggestions.forEach { suggestion ->
                        DropdownMenuItem(
                            text = { Text(suggestion) },
                            onClick = {
                                keyword = suggestion
                                showDropdown = false
                                runSearch()
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Location
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                placeholder = { Text("Location (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            // Distance input ABOVE genres
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Distance")
                Spacer(Modifier.width(8.dp))
                TextField(
                    value = distance.toString(),
                    onValueChange = {
                        it.toIntOrNull()?.let { v ->
                            if (v in 1..1000) distance = v
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.width(90.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("miles", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(12.dp))

            // ----------- GENRE TABS -----------
            ScrollableTabRow(
                selectedTabIndex = genrePagerState.currentPage,
                edgePadding = 0.dp
            ) {
                genres.forEachIndexed { index, genre ->
                    Tab(
                        selected = genrePagerState.currentPage == index,
                        onClick = {
                            scope.launch { genrePagerState.animateScrollToPage(index) }
                        },
                        text = { Text(genre) }
                    )
                }
            }


            // Hidden pager for swipe gestures
            HorizontalPager(
                state = genrePagerState,
                modifier = Modifier.height(1.dp)
            ) {}

            Spacer(Modifier.height(12.dp))

            // Search button
            Button(
                onClick = { runSearch() },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Search")
            }

            if (isLoading) {
                Spacer(Modifier.height(8.dp))
                CircularProgressIndicator()
            }

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Color.Red)
            }

            Spacer(Modifier.height(12.dp))

            // Results
            if (!isLoading && results.isEmpty() && hasSearched) {
                Text(
                    "No events found",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            } else {
                LazyColumn {
                    items(results) { event ->

                        val isFavorite = favorites.any { it.id == event.id }

                        EventCard(
                            title = event.name,
                            venue = event.venue,
                            dateTime = buildString {
                                append(event.date)
                                if (!event.time.isNullOrBlank()) {
                                    append(" ")
                                    append(event.time)
                                }
                            },
                            genre = event.genre ?: "N/A",
                            imageUrl = event.imageUrl,
                            isFavorite = isFavorite,
                            onToggleFavorite = {
                                if (isFavorite) onRemoveFavorite(event.id)
                                else onAddFavorite(event)
                            },
                            onClick = { onEventClick(event) }
                        )
                    }
                }
            }
        }
    }
}
