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
            val name = currentMediaItem.mediaMetadata.title?.toString() ?: "Unknown"
            val tags = currentMediaItem.mediaMetadata.artist?.toString()?.replace(" • ", ",") ?: ""
            val url = currentMediaItem.mediaId // We used url as mediaId
            
            _playingStation.value = RadioStation(
                stationuuid = "", // We don't have UUID here but it's okay for UI
                name = name,
                tags = tags,
                urlRaw = url
            )
            _isPlaying.value = controller.isPlaying
            _isBuffering.value = controller.playbackState == Player.STATE_BUFFERING
        }
    }

    fun playStation(station: RadioStation) {
        _playingStation.value = station
        _isBuffering.value = true
        _isPlaying.value = true
        
        viewModelScope.launch {
            historyDao.addToHistory(station.toHistoryEntity())
        }

        // Use MediaController if available
        val controller = mediaController
        if (controller != null) {
            val logoUri = android.net.Uri.parse("android.resource://com.mge.radiohorizon/drawable/logo")
            val metadata = MediaMetadata.Builder()
                .setTitle(station.name)
                .setArtist(station.tags.replace(",", " • "))
                .setArtworkUri(logoUri)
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
            com.mge.radiohorizon.ui.screens.clearGlobalStationsCache()
            _globeStations.value = emptyList()
        }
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
