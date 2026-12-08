package com.mge.radiohorizon.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class RadioStation(
    val stationuuid: String, 
    val name: String, 
    val tags: String, 
    val urlRaw: String,
    val lat: Float? = null,
    val lng: Float? = null,
    val language: String? = null,
    val country: String? = null
)

@Composable
fun StationItemDark(
    station: RadioStation, 
    isPlaying: Boolean, 
    isBuffering: Boolean, 
    isFavorite: Boolean = false,
    onPlayClick: () -> Unit,
    onFavoriteClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlayClick() }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    color = Color(0xFF00FF7F),
                    strokeWidth = 2.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) Color(0xFF00FF7F) else Color.White.copy(alpha = 0.1f))
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column {
                Text(
                    text = station.name,
                    style = BodyLg.copy(
                        color = if (isPlaying) Color.White else Color.White.copy(alpha = 0.8f), 
                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1
                )
                if (station.tags.isNotEmpty()) {
                    val formattedTags = station.tags.split(",").filter { it.isNotBlank() }.take(3).joinToString(" • ") { it.trim().substring(0, 1).uppercase() + it.trim().substring(1).lowercase() }
                    if (formattedTags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formattedTags,
                            style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f)),
                            maxLines = 1
                        )
                    }
                }
            }
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFF00FF7F) else Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(20.dp)
                )
            }
            
            if (isBuffering) {
                Icon(Icons.Filled.Stop, contentDescription = "Connecting", tint = Color(0xFF00FF7F))
            } else if (isPlaying) {
                Icon(Icons.Filled.Pause, contentDescription = "Playing", tint = Color(0xFF00FF7F))
            } else {
                Icon(Icons.Rounded.Radio, contentDescription = "Radio", tint = Color.White.copy(alpha = 0.15f))
            }
        }
    }
}

@Composable
fun MiniPlayerDark(
    station: RadioStation, 
    isPlaying: Boolean,
    isBuffering: Boolean, 
    isFavorite: Boolean = false,
    onTogglePlayback: () -> Unit,
    onStop: () -> Unit,
    onFavoriteClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF222228)),
        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0a1c11))
                        .clickable { onTogglePlayback() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color(0xFF00FF7F),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, 
                            contentDescription = if (isPlaying) "Pause" else "Play", 
                            tint = Color(0xFF00FF7F)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = if (isBuffering) "STABILIZING..." else if (isPlaying) "BROADCASTING" else "PAUSED", 
                        style = MetaSm.copy(color = Color(0xFF00FF7F).copy(alpha = if (isPlaying || isBuffering) 1f else 0.4f), letterSpacing = 1.sp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = station.name, style = BodyLg.copy(color = Color.White, fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onFavoriteClick) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color(0xFF00FF7F) else Color.White.copy(alpha = 0.3f)
                    )
                }
                IconButton(onClick = onStop) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = Color.White.copy(alpha=0.6f))
                }
            }
        }
    }
}

suspend fun fetchStations(country: String, nameSearch: String = "", languages: Set<String> = emptySet(), countries: Set<String> = emptySet(), limit: Int = 100, offset: Int = 0): List<RadioStation> = withContext(Dispatchers.IO) {
    try {
        val baseUrl = "https://de1.api.radio-browser.info/json/stations/search"
        val countryQuery = if (countries.size == 1) countries.first().replace(" ", "%20") else country.replace(" ", "%20")
        val nameQuery = nameSearch.trim().replace(" ", "%20")
        val langQuery = if (languages.size == 1) "&language=${languages.first().lowercase()}" else ""
        
        val urlString = if (nameSearch.isNotBlank()) {
            "$baseUrl?country=$countryQuery&name=$nameQuery&limit=$limit&offset=$offset&order=clickcount&reverse=true$langQuery"
        } else {
            "$baseUrl?country=$countryQuery&limit=$limit&offset=$offset&order=clickcount&reverse=true$langQuery"
        }
        
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        
        if (connection.responseCode == 200) {
            val responseText = connection.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(responseText)
            val list = mutableListOf<RadioStation>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val name = obj.optString("name", "Unknown").trim()
                val stationLang = obj.optString("language", "").lowercase()
                val stationCountry = obj.optString("country", "").lowercase()
                
                // Multi-filter locally if more than one selected
                val passLang = languages.isEmpty() || languages.any { stationLang.contains(it.lowercase()) }
                val passCountry = countries.isEmpty() || countries.any { stationCountry.contains(it.lowercase()) }
                
                if (name.isNotBlank() && passLang && passCountry) {
                    list.add(
                        RadioStation(
                            stationuuid = obj.optString("stationuuid"),
                            name = name,
                            tags = obj.optString("tags", ""),
                            urlRaw = obj.optString("url_resolved", ""),
                            lat = if (obj.has("geo_lat") && !obj.isNull("geo_lat")) obj.optDouble("geo_lat").toFloat() else null,
                            lng = if (obj.has("geo_long") && !obj.isNull("geo_long")) obj.optDouble("geo_long").toFloat() else null
                        )
                    )
                }
            }
            list
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}

private var globalStationsCache: List<RadioStation>? = null
private var lastGlobeResult: List<RadioStation> = emptyList()

fun clearGlobalStationsCache() {
    globalStationsCache = null
}

suspend fun fetchGlobalStations(limit: Int = 1000, languages: Set<String> = emptySet(), countries: Set<String> = emptySet()): List<RadioStation> = withContext(Dispatchers.IO) {
    // If we have specific filters, we should do a targeted search instead of filtering the top 1000
    if (languages.isNotEmpty() || countries.isNotEmpty()) {
        try {
            val langQuery = if (languages.isNotEmpty()) "&language=${languages.first().lowercase()}" else ""
            val countryQuery = if (countries.isNotEmpty()) "&country=${countries.first().replace(" ", "%20")}" else ""
            
            // Note: RadioBrowser search works best with one language/country at a time for API calls
            // For multiple, we fetch a larger set and filter locally
            val url = URL("https://de1.api.radio-browser.info/json/stations/search?has_geo_info=true&limit=$limit&order=clickcount&reverse=true$langQuery$countryQuery")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            
            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(responseText)
                val list = mutableListOf<RadioStation>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val name = obj.optString("name", "Unknown").trim()
                    val lat = obj.optDouble("geo_lat", 0.0).toFloat()
                    val lng = obj.optDouble("geo_long", 0.0).toFloat()
                    val stationLang = obj.optString("language", "").lowercase()
                    val stationCountry = obj.optString("country", "").lowercase()
                    
                    if (name.isNotBlank() && lat != 0f && lng != 0f) {
                        list.add(
                            RadioStation(
                                stationuuid = obj.optString("stationuuid"),
                                name = name,
                                tags = obj.optString("tags", ""),
                                urlRaw = obj.optString("url_resolved", ""),
                                lat = lat,
                                lng = lng,
                                language = stationLang.ifBlank { null },
                                country = stationCountry.ifBlank { null }
                            )
                        )
                    }
                }
                // We don't cache filtered results as the main globalStationsCache
                return@withContext list
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Default global logic (No filters)
    if (globalStationsCache != null && globalStationsCache!!.size >= limit) {
        return@withContext globalStationsCache!!.take(limit)
    }
    
    try {
        val url = URL("https://de1.api.radio-browser.info/json/stations/search?has_geo_info=true&limit=$limit&order=clickcount&reverse=true")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        
        if (connection.responseCode == 200) {
            val responseText = connection.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(responseText)
            val list = mutableListOf<RadioStation>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val name = obj.optString("name", "Unknown").trim()
                val lat = obj.optDouble("geo_lat", 0.0).toFloat()
                val lng = obj.optDouble("geo_long", 0.0).toFloat()
                val stationLang = obj.optString("language", "").lowercase()
                val stationCountry = obj.optString("country", "").lowercase()
                
                if (name.isNotBlank() && lat != 0f && lng != 0f) {
                    list.add(
                        RadioStation(
                            stationuuid = obj.optString("stationuuid"),
                            name = name,
                            tags = obj.optString("tags", ""),
                            urlRaw = obj.optString("url_resolved", ""),
                            lat = lat,
                            lng = lng,
                            language = stationLang.ifBlank { null },
                            country = stationCountry.ifBlank { null }
                        )
                    )
                }
            }
            globalStationsCache = list
            list
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}
