package com.mallikarjunaiah.eventfinder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mallikarjunaiah.eventfinder.data.FavoriteEvent
import com.mallikarjunaiah.eventfinder.data.FavoritesDataStore
import com.mallikarjunaiah.eventfinder.network.Event
import com.mallikarjunaiah.eventfinder.ui.EventDetailsScreen
import com.mallikarjunaiah.eventfinder.ui.FavoriteRow
import com.mallikarjunaiah.eventfinder.ui.SearchScreen
import com.mallikarjunaiah.eventfinder.ui.theme.EventFinderTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class Screen {
    HOME,
    SEARCH,
    DETAILS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EventFinderTheme {
                val context = LocalContext.current
                val coroutineScope = rememberCoroutineScope()

                var currentScreen by remember { mutableStateOf(Screen.HOME) }
                var previousScreen by remember { mutableStateOf(Screen.HOME) }

                // All favorites state hoisted here
                val favorites by FavoritesDataStore
                    .getFavorites(context)
                    .collectAsState(initial = emptyList())

                // Currently selected event for details screen
                var selectedEvent by remember { mutableStateOf<Event?>(null) }

                // Handle system back button in a way consistent with our custom navigation
                BackHandler(enabled = currentScreen != Screen.HOME) {
                    currentScreen = when (currentScreen) {
                        Screen.DETAILS -> previousScreen
                        Screen.SEARCH -> Screen.HOME
                        Screen.HOME -> Screen.HOME
                    }
                }

                when (currentScreen) {
                    Screen.HOME -> {
                        HomeScreen(
                            favorites = favorites,
                            onSearchClick = { currentScreen = Screen.SEARCH },
                            onFavoriteClick = { fav ->
                                // User came from HOME
                                previousScreen = Screen.HOME
                                // Map FavoriteEvent -> Event for details screen
                                selectedEvent = Event(
                                    id = fav.id,
                                    name = fav.name,
                                    date = fav.date,
                                    time = fav.time ?: "",
                                    venue = fav.venue,
                                    genre = fav.genre,
                                    imageUrl = fav.imageUrl
                                )
                                currentScreen = Screen.DETAILS
                            }
                        )
                    }

                    Screen.SEARCH -> {
                        SearchScreen(
                            favorites = favorites,
                            onAddFavorite = { event ->
                                coroutineScope.launch {
                                    if (favorites.none { fav -> fav.id == event.id }) {
                                        println("DEBUG add favorite imageUrl = ${event.imageUrl}")

                                        FavoritesDataStore.addFavorite(
                                            context,
                                            FavoriteEvent(
                                                id = event.id,
                                                name = event.name,
                                                date = event.date,
                                                venue = event.venue,
                                                time = event.time,
                                                genre = event.genre,
                                                imageUrl = event.imageUrl,
                                                addedAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            },
                            onRemoveFavorite = { id ->
                                coroutineScope.launch {
                                    FavoritesDataStore.removeFavorite(context, id)
                                }
                            },
                            onBack = {
                                currentScreen = Screen.HOME
                            },
                            onEventClick = { event ->
                                // User came from SEARCH
                                previousScreen = Screen.SEARCH
                                selectedEvent = event
                                currentScreen = Screen.DETAILS
                            }
                        )
                    }

                    Screen.DETAILS -> {
                        val e = selectedEvent
                        if (e != null) {
                            EventDetailsScreen(
                                event = e,
                                favorites = favorites,
                                onAddFavorite = { event ->
                                    coroutineScope.launch {
                                        if (favorites.none { it.id == event.id }) {
                                            FavoritesDataStore.addFavorite(
                                                context,
                                                FavoriteEvent(
                                                    id = event.id,
                                                    name = event.name,
                                                    date = event.date,
                                                    venue = event.venue,
                                                    time = event.time,
                                                    genre = event.genre,
                                                    imageUrl = event.imageUrl,
                                                    addedAt = System.currentTimeMillis()
                                                )
                                            )
                                        }
                                    }
                                },
                                onRemoveFavorite = { id ->
                                    coroutineScope.launch {
                                        FavoritesDataStore.removeFavorite(context, id)
                                    }
                                },
                                onBack = {
                                    currentScreen = previousScreen
                                }
                            )
                        } else {
                            currentScreen = Screen.HOME
                        }
                    }

                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    favorites: List<FavoriteEvent>,
    onSearchClick: () -> Unit,
    onFavoriteClick: (FavoriteEvent) -> Unit
) {
    val context = LocalContext.current
    val todayDate = remember {
        // Slightly more "formal" style; adjust if prof wants exact match
        LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy"))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Event Search",
                        fontWeight = FontWeight.Medium
                    )
                },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = todayDate,
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Favorites",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Favorites area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (favorites.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No favorites",
                                color = Color.Gray
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                    ) {
                        items(favorites) { fav ->
                            FavoriteRow(
                                favorite = fav,
                                // Home screen star must be READ-ONLY:
                                // we pass a no-op so tapping star doesn't actually remove it.
                                onClick = {
                                    onFavoriteClick(fav)
                                }
                            )
                        }
                    }
                }
            }

            // Ticketmaster footer
            Text(
                text = "Powered by Ticketmaster",
                color = Color.Gray,
                fontStyle = FontStyle.Italic,
                modifier = Modifier
                    .padding(16.dp)
                    .align(Alignment.CenterHorizontally)
                    .clickable {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.ticketmaster.com")
                        )
                        context.startActivity(intent)
                    }
            )
        }
    }
}
