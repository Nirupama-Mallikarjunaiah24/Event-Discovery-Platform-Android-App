package com.mallikarjunaiah.eventfinder.network

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import org.json.JSONObject

object ApiService {

    private const val BASE_URL = "https://event-search-478004.uc.r.appspot.com"
    private val client = HttpClient(CIO)

    // ---------- AUTO-DETECT LOCATION (ipinfo.io) ----------
    suspend fun autoDetectLocation(): Pair<Double, Double> {
        val json = JSONObject(
            client.get("https://ipinfo.io/json").bodyAsText()
        )
        val (lat, lon) = json.getString("loc").split(",")
        return lat.toDouble() to lon.toDouble()
    }

    // ---------- AUTOSUGGEST ----------
    suspend fun suggest(keyword: String): List<String> {
        if (keyword.isBlank()) return emptyList()

        val root = JSONObject(
            client.get("$BASE_URL/api/suggest") {
                parameter("keyword", keyword)
            }.bodyAsText()
        )

        val arr = root
            .optJSONObject("_embedded")
            ?.optJSONArray("attractions")
            ?: return listOf(keyword)

        val names = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val a = arr.getJSONObject(i)
            val name = a.optString("name", "")
            if (name.isNotBlank()) names.add(name)
        }
        if (!names.contains(keyword)) names.add(0, keyword)

        return names.distinct().take(6)
    }

    // ---------- MAIN SEARCH API ----------
    suspend fun searchEvents(
        keyword: String,
        lat: Double,
        lon: Double,
        radius: Int,
        segmentId: String?,
        location: String?      // ✅ NEW: pass city name to backend
    ): List<Event> {

        val root = JSONObject(
            client.get("$BASE_URL/api/events") {
                parameter("keyword", keyword)
                parameter("lat", lat)
                parameter("lon", lon)
                parameter("radius", radius)
                segmentId?.let { parameter("segmentId", it) }
                if (!location.isNullOrBlank()) {
                    parameter("location", location)
                }
            }.bodyAsText()
        )

        val embedded = root.optJSONObject("_embedded") ?: return emptyList()
        val events = embedded.optJSONArray("events") ?: return emptyList()

        val results = mutableListOf<Event>()

        for (i in 0 until events.length()) {
            val e = events.getJSONObject(i)

            val datesObj = e.optJSONObject("dates")?.optJSONObject("start")
            val embeddedObj = e.optJSONObject("_embedded")

            val venueName = embeddedObj
                ?.optJSONArray("venues")
                ?.optJSONObject(0)
                ?.optString("name") ?: "Unknown"

            val genreName = e.optJSONArray("classifications")
                ?.optJSONObject(0)
                ?.optJSONObject("genre")
                ?.optString("name")

            val images = e.optJSONArray("images")
            var imageUrl: String? = null

            if (images != null) {
                for (j in 0 until images.length()) {
                    val img = images.optJSONObject(j)
                    val url = img?.optString("url")
                    if (!url.isNullOrBlank()) {
                        imageUrl = url
                        break
                    }
                }
            }
            println("DEBUG search imageUrl = $imageUrl")

            results.add(
                Event(
                    id = e.optString("id"),
                    name = e.optString("name"),
                    date = datesObj?.optString("localDate") ?: "N/A",
                    time = datesObj?.optString("localTime") ?: "",
                    venue = venueName,
                    genre = genreName,
                    imageUrl = imageUrl
                )
            )
            println("DEBUG Event.imageUrl = ${results.last().imageUrl}")

        }

        return results
    }

    // ---------- EVENT DETAILS (Details + Venue) ----------
    suspend fun getEventDetails(id: String): JSONObject {
        val response: HttpResponse =
            client.get("$BASE_URL/api/event/$id")

        return JSONObject(response.bodyAsText())
    }


    // ---------- SPOTIFY ARTIST ----------
    suspend fun getArtistDetails(name: String): JSONObject {
        return JSONObject(
            client.get("$BASE_URL/api/spotify/artist") {
                parameter("q", name)
            }.bodyAsText()
        )
    }
}
