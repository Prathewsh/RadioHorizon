package com.mge.radiohorizon.service

import android.content.ContentValues
import android.content.Intent
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecordingState(
    val isRecording: Boolean = false,
    val elapsedSeconds: Int = 0,
    val lastSavedFileName: String? = null
)

class RadioService : MediaSessionService() {

    companion object {
        private val _recordingState = MutableStateFlow(RecordingState())
        val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()
    }

    private var mediaSession: MediaSession? = null
    private lateinit var exoPlayer: ExoPlayer
    private var equalizer: Equalizer? = null
    private var currentEqPreset: String = "flat"
    private var currentStreamUrl: String? = null
    private var currentStationName: String = "Radio Horizon"

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordingJob: Job? = null
    private var timerJob: Job? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        
        // Initialize ExoPlayer
        exoPlayer = ExoPlayer.Builder(this).build().apply {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
            setAudioAttributes(audioAttributes, true)
            setHandleAudioBecomingNoisy(true)
            
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    super.onPlayerError(error)
                    error.printStackTrace()
                }

                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    super.onAudioSessionIdChanged(audioSessionId)
                    initEqualizer(audioSessionId)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    super.onMediaItemTransition(mediaItem, reason)
                    val newUrl = mediaItem?.mediaId ?: mediaItem?.localConfiguration?.uri?.toString()
                    if (newUrl != null && newUrl != currentStreamUrl) {
                        stopRecording()
                        currentStreamUrl = newUrl
                    }
                    val title = mediaItem?.mediaMetadata?.title?.toString()
                    if (!title.isNullOrBlank()) {
                        currentStationName = title
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    super.onIsPlayingChanged(isPlaying)
                    if (!isPlaying && _recordingState.value.isRecording && playbackState != Player.STATE_BUFFERING) {
                        stopRecording()
                    }
                }
            })
        }
        initEqualizer(exoPlayer.audioSessionId)

        // Initialize MediaSession
        val intent = Intent(this, com.mge.radiohorizon.MainActivity::class.java)
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, 0, intent, 
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(pendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    @OptIn(UnstableApi::class)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        
        when (action) {
            "PLAY" -> {
                val url = intent.getStringExtra("URL")
                val stationName = intent.getStringExtra("STATION_NAME") ?: "Radio Horizon"
                val stationTags = intent.getStringExtra("STATION_TAGS") ?: "Live Radio"
                if (url != null) {
                    if (url != currentStreamUrl) {
                        stopRecording()
                    }
                    currentStreamUrl = url
                    currentStationName = stationName
                    playStream(url, stationName, stationTags)
                }
            }
            "PAUSE" -> {
                stopRecording()
                exoPlayer.pause()
            }
            "STOP" -> {
                stopRecording()
                stopPlayback()
                stopSelf()
            }
            "SET_EQ_PRESET" -> {
                val preset = intent.getStringExtra("EQ_PRESET") ?: "flat"
                currentEqPreset = preset
                if (equalizer == null && ::exoPlayer.isInitialized) {
                    initEqualizer(exoPlayer.audioSessionId)
                } else {
                    applyEqualizerPreset(preset)
                }
            }
            "SET_VOLUME" -> {
                val vol = intent.getFloatExtra("VOLUME", 1.0f).coerceIn(0f, 1f)
                if (::exoPlayer.isInitialized) {
                    exoPlayer.volume = vol
                }
            }
            "START_RECORDING" -> {
                val extraUrl = intent.getStringExtra("URL")
                val extraName = intent.getStringExtra("STATION_NAME")
                if (!extraUrl.isNullOrBlank()) currentStreamUrl = extraUrl
                else if (currentStreamUrl.isNullOrBlank() && ::exoPlayer.isInitialized) {
                    currentStreamUrl = exoPlayer.currentMediaItem?.mediaId
                        ?: exoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
                }
                if (!extraName.isNullOrBlank()) currentStationName = extraName
                else if (::exoPlayer.isInitialized) {
                    exoPlayer.currentMediaItem?.mediaMetadata?.title?.toString()?.let {
                        if (it.isNotBlank()) currentStationName = it
                    }
                }
                startRecording()
            }
            "STOP_RECORDING" -> {
                stopRecording()
            }
        }
        
        // Let super handle Media3 session service stuff
        return super.onStartCommand(intent, flags, startId)
    }

    private fun playStream(url: String, stationName: String, stationTags: String) {
        try {
            val logoUri = android.net.Uri.parse("android.resource://com.mge.radiohorizon/drawable/logo")
            val mediaMetadata = MediaMetadata.Builder()
                .setTitle(stationName)
                .setArtist(stationTags.replace(",", " • "))
                .setArtworkUri(logoUri)
                .build()

            val mediaItem = MediaItem.Builder()
                .setMediaId(url)
                .setUri(url)
                .setMediaMetadata(mediaMetadata)
                .build()

            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.play()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopPlayback() {
        if (::exoPlayer.isInitialized) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    override fun onDestroy() {
        stopRecording()
        serviceScope.cancel()
        try {
            equalizer?.release()
        } catch (_: Exception) {}
        equalizer = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private fun initEqualizer(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        try {
            equalizer?.release()
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            applyEqualizerPreset(currentEqPreset)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun applyEqualizerPreset(preset: String) {
        val eq = equalizer ?: return
        try {
            eq.enabled = true
            val numBands = eq.numberOfBands
            val levelRange = eq.bandLevelRange
            val minLevel = levelRange[0]
            val maxLevel = levelRange[1]
            for (i in 0 until numBands) {
                val band = i.toShort()
                val centerFreqHz = eq.getCenterFreq(band) / 1000
                val targetLevel: Short = when (preset) {
                    "bass_boost" -> when {
                        centerFreqHz <= 150 -> (maxLevel * 0.85).toInt().toShort()
                        centerFreqHz <= 350 -> (maxLevel * 0.50).toInt().toShort()
                        centerFreqHz >= 2000 -> (minLevel * 0.25).toInt().toShort()
                        else -> 0
                    }
                    "voice" -> when {
                        centerFreqHz < 250 -> (minLevel * 0.55).toInt().toShort()
                        centerFreqHz in 800..4000 -> (maxLevel * 0.75).toInt().toShort()
                        centerFreqHz > 6000 -> (minLevel * 0.25).toInt().toShort()
                        else -> 0
                    }
                    else -> 0
                }
                eq.setBandLevel(band, targetLevel.coerceIn(minLevel, maxLevel))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun openStreamFollowingRedirects(urlStr: String): HttpURLConnection {
        var current = urlStr
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("User-Agent", "RadioHorizon/1.0")
                connect()
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (!loc.isNullOrBlank()) {
                    current = URL(URL(current), loc).toString()
                    return@repeat
                }
            }
            return conn
        }
        return (URL(current).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("User-Agent", "RadioHorizon/1.0")
            connect()
        }
    }

    private fun showToast(msg: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            android.widget.Toast.makeText(applicationContext, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun startRecording() {
        val urlStr = currentStreamUrl
        if (urlStr.isNullOrBlank()) {
            showToast("No active stream to record")
            return
        }
        if (_recordingState.value.isRecording) return

        _recordingState.value = RecordingState(isRecording = true, elapsedSeconds = 0, lastSavedFileName = null)

        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && _recordingState.value.isRecording) {
                delay(1000)
                if (_recordingState.value.isRecording) {
                    _recordingState.value = _recordingState.value.copy(
                        elapsedSeconds = _recordingState.value.elapsedSeconds + 1
                    )
                }
            }
        }

        recordingJob?.cancel()
        recordingJob = serviceScope.launch {
            val bufferOut = ByteArrayOutputStream()
            var connection: HttpURLConnection? = null
            try {
                connection = openStreamFollowingRedirects(urlStr)
                val input = connection.inputStream
                val buf = ByteArray(8192)
                while (isActive && _recordingState.value.isRecording) {
                    val read = input.read(buf)
                    if (read == -1) break
                    bufferOut.write(buf, 0, read)
                }
                input.close()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                connection?.disconnect()
                val bytes = bufferOut.toByteArray()
                if (bytes.isNotEmpty()) {
                    val savedName = saveRecordingToStorage(bytes, currentStationName)
                    _recordingState.value = RecordingState(
                        isRecording = false,
                        elapsedSeconds = 0,
                        lastSavedFileName = savedName
                    )
                    if (savedName != null) {
                        showToast("Saved $savedName")
                    } else {
                        showToast("Failed to save recording")
                    }
                } else {
                    _recordingState.value = RecordingState(isRecording = false, elapsedSeconds = 0)
                    showToast("Recording failed: stream not recordable")
                }
            }
        }
    }

    private fun stopRecording() {
        if (!_recordingState.value.isRecording) return
        _recordingState.value = _recordingState.value.copy(isRecording = false)
        timerJob?.cancel()
        timerJob = null
    }

    private fun saveRecordingToStorage(bytes: ByteArray, stationName: String): String? {
        val safeName = stationName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(30).ifBlank { "station" }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${safeName}_${timestamp}.mp3"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/RadioHorizon")
                }
                val uri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    fileName
                } else null
            } else {
                val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "RadioHorizon")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                fileName
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
