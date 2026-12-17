package com.mge.radiohorizon.ui.viewmodel

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.mge.radiohorizon.data.local.*
import com.mge.radiohorizon.ui.screens.RadioStation
import com.mge.radiohorizon.service.RadioService
import com.mge.radiohorizon.ui.screens.fetchGlobalStations
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class StationWeather(
    val temp: Int,
    val label: String,
    val timezone: String
)

data class ListeningStats(
    val totalSeconds: Int = 0,
    val countrySeconds: Map<String, Int> = emptyMap(),
    val genreSeconds: Map<String, Int> = emptyMap()
)

class RadioViewModel(
    private val context: Context,
    private val settingsManager: SettingsManager,
    private val stationDao: StationDao,
    private val historyDao: HistoryDao
) : ViewModel() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    val favoriteStations: StateFlow<List<RadioStation>> = stationDao.getAllFavorites()
        .map { entities -> entities.map { it.toRadioStation() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<RadioStation>> = historyDao.getRecentHistory()
        .map { entities -> entities.map { it.toRadioStation() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val globeQuality = settingsManager.globeQuality.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "low")
    val preferredLanguages = settingsManager.preferredLanguages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val preferredCountries = settingsManager.preferredCountries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val hopMode = settingsManager.hopMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val globeGlow = settingsManager.globeGlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val eqPreset = settingsManager.eqPreset.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "flat")

    val recordingState = RadioService.recordingState

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _stationWeather = MutableStateFlow<StationWeather?>(null)
    val stationWeather: StateFlow<StationWeather?> = _stationWeather.asStateFlow()

    val customStations: StateFlow<List<RadioStation>> = settingsManager.customStationsJson
        .map { json -> parseCustomStations(json) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listeningStats: StateFlow<ListeningStats> = settingsManager.listeningStatsJson
        .map { json -> parseListeningStats(json) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningStats())

    private val _globeStations = MutableStateFlow<List<RadioStation>>(emptyList())
    val globeStations: StateFlow<List<RadioStation>> = _globeStations.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _playingStation = MutableStateFlow<RadioStation?>(null)
    val playingStation: StateFlow<RadioStation?> = _playingStation.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    init {
        // Initialize MediaController
        val sessionToken = SessionToken(context, ComponentName(context, RadioService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                val controller = controllerFuture?.get()
                mediaController = controller
                syncWithController(controller)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())

        // Listening stats ticker (every 5 seconds while playing)
        viewModelScope.launch {
            while (true) {
                delay(5000)
                val station = _playingStation.value
                if (_isPlaying.value && station != null) {
                    recordListeningSeconds(station, 5)
                }
            }
        }

        // Automatically reload globe data if quality or filters change
        viewModelScope.launch {
            combine<String, Set<String>, Set<String>, Unit>(
                globeQuality, 
                preferredLanguages, 
                preferredCountries
            ) { _, _, _ -> 
                Unit 
            }.collect { 
                _globeStations.value = emptyList() // Force reload
                loadGlobeData() 
            }
        }
    }

    private fun syncWithController(controller: MediaController?) {
        if (controller == null) return
        
        // Listen for changes
        controller.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateStateFromController(controller)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                _isBuffering.value = playbackState == Player.STATE_BUFFERING
            }
        })
        
        // Initial sync
        updateStateFromController(controller)
    }

    private fun updateStateFromController(controller: MediaController) {
        val currentMediaItem = controller.currentMediaItem
        if (currentMediaItem != null) {
            val url = currentMediaItem.mediaId
            val existing = _playingStation.value
            if (existing != null && existing.urlRaw == url && existing.stationuuid.isNotBlank()) {
                _isPlaying.value = controller.isPlaying
                _isBuffering.value = controller.playbackState == Player.STATE_BUFFERING
                return
            }

            val extras = currentMediaItem.mediaMetadata.extras
            val extraUuid = extras?.getString("stationuuid") ?: ""
            val name = currentMediaItem.mediaMetadata.title?.toString() ?: "Unknown"
            val tags = currentMediaItem.mediaMetadata.artist?.toString()?.replace(" • ", ",") ?: ""

            val matched = _globeStations.value.find { it.urlRaw == url || (extraUuid.isNotBlank() && it.stationuuid == extraUuid) }
                ?: recentHistory.value.find { it.urlRaw == url || (extraUuid.isNotBlank() && it.stationuuid == extraUuid) }
                ?: favoriteStations.value.find { it.urlRaw == url || (extraUuid.isNotBlank() && it.stationuuid == extraUuid) }

            _playingStation.value = matched ?: RadioStation(
                stationuuid = extraUuid,
                name = name,
                tags = tags,
                urlRaw = url,
                lat = extras?.let { if (it.containsKey("lat")) it.getFloat("lat") else null },
                lng = extras?.let { if (it.containsKey("lng")) it.getFloat("lng") else null },
                language = extras?.getString("language"),
                country = extras?.getString("country")
            )
            _isPlaying.value = controller.isPlaying
            _isBuffering.value = controller.playbackState == Player.STATE_BUFFERING
        }
    }

    fun playStation(station: RadioStation) {
        _playingStation.value = station
        _stationWeather.value = null
        _isBuffering.value = true
        _isPlaying.value = true
        
        viewModelScope.launch {
            historyDao.addToHistory(station.toHistoryEntity())
        }
        fetchWeatherForStation(station)

        // Use MediaController if available
        val controller = mediaController
        if (controller != null) {
            val logoUri = android.net.Uri.parse("android.resource://com.mge.radiohorizon/drawable/logo")
            val extras = android.os.Bundle().apply {
                putString("stationuuid", station.stationuuid)
                station.lat?.let { putFloat("lat", it) }
                station.lng?.let { putFloat("lng", it) }
                station.language?.let { putString("language", it) }
                station.country?.let { putString("country", it) }
            }
            val metadata = MediaMetadata.Builder()
                .setTitle(station.name)
                .setArtist(station.tags.replace(",", " • "))
                .setArtworkUri(logoUri)
                .setExtras(extras)
                .build()
            
            val mediaItem = MediaItem.Builder()
                .setMediaId(station.urlRaw)
                .setUri(station.urlRaw)
                .setMediaMetadata(metadata)
                .build()

            controller.setMediaItem(mediaItem)
            controller.prepare()
            controller.play()
        } else {
            // Fallback to legacy Intent
            val intent = Intent(context, RadioService::class.java).apply {
                action = "PLAY"
                putExtra("URL", station.urlRaw)
                putExtra("STATION_NAME", station.name)
                putExtra("STATION_TAGS", station.tags)
            }
            ContextCompat.startForegroundService(context, intent)
        }
        
        viewModelScope.launch {
            delay(3000)
            _isBuffering.value = false
        }
        if (eqPreset.value != "flat") {
            setEqPreset(eqPreset.value)
        }
    }

    fun togglePlayback() {
        val controller = mediaController
        if (controller != null) {
            if (controller.isPlaying) {
                controller.pause()
                _isPlaying.value = false
            } else {
                controller.play()
                _isPlaying.value = true
                _isBuffering.value = true
                viewModelScope.launch {
                    delay(3000)
                    _isBuffering.value = false
                }
            }
            return
        }

        // Fallback
        val currentStation = _playingStation.value ?: return
        if (_isPlaying.value) {
            _isPlaying.value = false
            val intent = Intent(context, RadioService::class.java).apply {
                action = "PAUSE"
            }
            ContextCompat.startForegroundService(context, intent)
        } else {
            _isPlaying.value = true
            _isBuffering.value = true
            val intent = Intent(context, RadioService::class.java).apply {
                action = "PLAY"
                putExtra("URL", currentStation.urlRaw)
                putExtra("STATION_NAME", currentStation.name)
                putExtra("STATION_TAGS", currentStation.tags)
            }
            ContextCompat.startForegroundService(context, intent)
            
            viewModelScope.launch {
                delay(3000)
                _isBuffering.value = false
            }
        }
    }

    fun stopPlayback() {
        _playingStation.value = null
        _isBuffering.value = false
        _isPlaying.value = false
        
        val controller = mediaController
        if (controller != null) {
            controller.stop()
            controller.clearMediaItems()
        } else {
            val intent = Intent(context, RadioService::class.java).apply {
                action = "STOP"
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun setGlobeQuality(quality: String) {
        viewModelScope.launch {
            settingsManager.setGlobeQuality(quality)
        }
    }

    fun toggleLanguage(language: String) {
        viewModelScope.launch {
            settingsManager.toggleLanguage(language)
        }
    }

    fun toggleCountry(country: String) {
        viewModelScope.launch {
            settingsManager.toggleCountry(country)
        }
    }

    fun loadGlobeData() {
        viewModelScope.launch {
            try {
                _isScanning.value = true
                val limit = when(globeQuality.value) {
                    "low" -> 600
                    "medium" -> 1200
                    else -> 2400
                }
                val stations = com.mge.radiohorizon.ui.screens.fetchGlobalStations(
                    limit = limit,
                    languages = preferredLanguages.value,
                    countries = preferredCountries.value
                )
                _globeStations.value = stations
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch {
            if (isFavorite(station.stationuuid)) {
                stationDao.deleteFavorite(station.toEntity())
            } else {
                stationDao.insertFavorite(station.toEntity())
            }
        }
    }

    suspend fun isFavorite(stationId: String): Boolean = stationDao.isFavorite(stationId)

    fun clearWishlist() {
        viewModelScope.launch {
            stationDao.clearFavorites()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyDao.clearHistory()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            stationDao.clearFavorites()
            historyDao.clearHistory()
            settingsManager.resetAllPreferences()
            com.mge.radiohorizon.ui.screens.clearGlobalStationsCache()
            _globeStations.value = emptyList()
        }
    }

    fun setHopMode(enabled: Boolean) {
        viewModelScope.launch { settingsManager.setHopMode(enabled) }
    }

    fun setGlobeGlow(enabled: Boolean) {
        viewModelScope.launch { settingsManager.setGlobeGlow(enabled) }
    }

    fun setEqPreset(preset: String) {
        viewModelScope.launch {
            settingsManager.setEqPreset(preset)
            val intent = Intent(context, RadioService::class.java).apply {
                action = "SET_EQ_PRESET"
                putExtra("EQ_PRESET", preset)
            }
            context.startService(intent)
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _volume.value = clamped
        mediaController?.volume = clamped
        val intent = Intent(context, RadioService::class.java).apply {
            action = "SET_VOLUME"
            putExtra("VOLUME", clamped)
        }
        context.startService(intent)
    }

    fun startRecording() {
        val st = _playingStation.value
        val intent = Intent(context, RadioService::class.java).apply {
            action = "START_RECORDING"
            if (st != null) {
                putExtra("URL", st.urlRaw)
                putExtra("STATION_NAME", st.name)
            }
        }
        context.startService(intent)
    }

    fun stopRecording() {
        val intent = Intent(context, RadioService::class.java).apply {
            action = "STOP_RECORDING"
        }
        context.startService(intent)
    }

    fun addCustomStation(name: String, url: String, country: String, tags: String) {
        viewModelScope.launch {
            val current = customStations.value.toMutableList()
            val uuid = "custom-${System.currentTimeMillis()}"
            val newStation = RadioStation(
                stationuuid = uuid,
                name = name.trim(),
                urlRaw = url.trim(),
                country = country.trim().ifBlank { "Custom" },
                tags = tags.trim().ifBlank { "custom" }
            )
            current.add(0, newStation)
            settingsManager.setCustomStationsJson(serializeCustomStations(current))
        }
    }

    fun removeCustomStation(uuid: String) {
        viewModelScope.launch {
            val updated = customStations.value.filterNot { it.stationuuid == uuid }
            settingsManager.setCustomStationsJson(serializeCustomStations(updated))
        }
    }

    fun playRandomStation() {
        val list = _globeStations.value
        if (list.isEmpty()) return
        val currentId = _playingStation.value?.stationuuid
        val pool = if (list.size > 1 && currentId != null) {
            list.filter { it.stationuuid != currentId }
        } else list
        pool.randomOrNull()?.let { playStation(it) }
    }

    private fun fetchWeatherForStation(station: RadioStation) {
        val lat = station.lat ?: return
        val lng = station.lng ?: return
        val targetId = station.stationuuid
        viewModelScope.launch {
            val weather = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng&current=temperature_2m,weather_code&timezone=auto")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                    }
                    if (conn.responseCode == 200) {
                        val text = conn.inputStream.bufferedReader().use { it.readText() }
                        val obj = JSONObject(text)
                        val cur = obj.optJSONObject("current")
                        if (cur != null && cur.has("temperature_2m")) {
                            val temp = cur.optDouble("temperature_2m").roundToInt()
                            val code = cur.optInt("weather_code", 0)
                            val tz = obj.optString("timezone", "UTC")
                            StationWeather(temp, weatherCodeToLabel(code), tz)
                        } else null
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            if (_playingStation.value?.stationuuid == targetId) {
                _stationWeather.value = weather
            }
        }
    }

    private fun weatherCodeToLabel(code: Int): String = when {
        code == 0 -> "Clear"
        code in 1..3 -> "Partly Cloudy"
        code in 45..48 -> "Foggy"
        code in 51..67 -> "Rain"
        code in 71..77 -> "Snow"
        code in 80..82 -> "Showers"
        code >= 95 -> "Storm"
        else -> "Cloudy"
    }

    private suspend fun recordListeningSeconds(station: RadioStation, seconds: Int) {
        val current = listeningStats.value
        val newTotal = current.totalSeconds + seconds
        val newCountries = current.countrySeconds.toMutableMap()
        val country = station.country?.trim() ?: ""
        if (country.isNotBlank()) {
            newCountries[country] = (newCountries[country] ?: 0) + seconds
        }
        val newGenres = current.genreSeconds.toMutableMap()
        val firstTag = station.tags?.split(",")?.firstOrNull()?.trim()?.lowercase()
        if (!firstTag.isNullOrBlank()) {
            newGenres[firstTag] = (newGenres[firstTag] ?: 0) + seconds
        }
        val updated = ListeningStats(newTotal, newCountries, newGenres)
        settingsManager.setListeningStatsJson(serializeListeningStats(updated))
    }

    private fun parseCustomStations(json: String): List<RadioStation> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                RadioStation(
                    stationuuid = obj.optString("stationuuid"),
                    name = obj.optString("name"),
                    urlRaw = obj.optString("urlRaw", obj.optString("url")),
                    country = obj.optString("country", "Custom"),
                    tags = obj.optString("tags", "custom")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeCustomStations(stations: List<RadioStation>): String {
        val arr = JSONArray()
        stations.forEach { s ->
            arr.put(JSONObject().apply {
                put("stationuuid", s.stationuuid)
                put("name", s.name)
                put("urlRaw", s.urlRaw)
                put("country", s.country)
                put("tags", s.tags ?: "")
            })
        }
        return arr.toString()
    }

    private fun parseListeningStats(json: String): ListeningStats {
        return try {
            val obj = JSONObject(json)
            val total = obj.optInt("totalSeconds", 0)
            val cObj = obj.optJSONObject("countrySeconds")
            val countries = mutableMapOf<String, Int>()
            cObj?.keys()?.forEach { k -> countries[k] = cObj.optInt(k, 0) }
            val gObj = obj.optJSONObject("genreSeconds")
            val genres = mutableMapOf<String, Int>()
            gObj?.keys()?.forEach { k -> genres[k] = gObj.optInt(k, 0) }
            ListeningStats(total, countries, genres)
        } catch (_: Exception) {
            ListeningStats()
        }
    }

    private fun serializeListeningStats(stats: ListeningStats): String {
        return JSONObject().apply {
            put("totalSeconds", stats.totalSeconds)
            put("countrySeconds", JSONObject().apply {
                stats.countrySeconds.forEach { (k, v) -> put(k, v) }
            })
            put("genreSeconds", JSONObject().apply {
                stats.genreSeconds.forEach { (k, v) -> put(k, v) }
            })
        }.toString()
    }

    override fun onCleared() {
        super.onCleared()
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
    }

    class Factory(
        private val context: Context,
        private val settingsManager: SettingsManager,
        private val stationDao: StationDao,
        private val historyDao: HistoryDao
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RadioViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return RadioViewModel(context, settingsManager, stationDao, historyDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
