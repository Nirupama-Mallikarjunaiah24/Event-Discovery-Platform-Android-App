package com.mallikarjunaiah.eventfinder.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore("favorites_store")

object FavoritesDataStore {

    private val FAVORITES_KEY = stringPreferencesKey("favorites_json")

    fun getFavorites(context: Context): Flow<List<FavoriteEvent>> {
        return context.dataStore.data.map { prefs ->
            val json = prefs[FAVORITES_KEY] ?: "[]"
            val array = JSONArray(json)
            val list = mutableListOf<FavoriteEvent>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)

                list.add(
                    FavoriteEvent(
                        id = obj.optString("id", ""),
                        name = obj.optString("name", ""),
                        date = obj.optString("date", ""),
                        time = obj.optString("time", "").ifBlank { null },
                        venue = obj.optString("venue", ""),
                        genre = obj.optString("genre", "").ifBlank { null },
                        imageUrl = obj.optString("imageUrl", "").ifBlank { null },
                        addedAt = obj.optLong("addedAt", 0L)
                    )
                )
            }
            list
        }
    }

    suspend fun addFavorite(context: Context, event: FavoriteEvent) {
        context.dataStore.edit { prefs ->
            val array = JSONArray(prefs[FAVORITES_KEY] ?: "[]")

            val obj = JSONObject().apply {
                put("id", event.id)
                put("name", event.name)
                put("date", event.date)
                put("time", event.time ?: "")
                put("venue", event.venue)
                put("genre", event.genre ?: "")
                put("imageUrl", event.imageUrl ?: "")
                put("addedAt", event.addedAt)
            }

            array.put(obj)
            prefs[FAVORITES_KEY] = array.toString()
        }
    }

    suspend fun removeFavorite(context: Context, eventId: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[FAVORITES_KEY] ?: "[]"
            val array = JSONArray(json)

            val newArray = JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                if (obj.optString("id") != eventId) {
                    newArray.put(obj)
                }
            }
            prefs[FAVORITES_KEY] = newArray.toString()
        }
    }
}
