package com.mge.radiohorizon.service

import android.content.Intent
import android.os.Bundle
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

class RadioService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var exoPlayer: ExoPlayer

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
                    // Log error or handle reconnect
                    error.printStackTrace()
                }
            })
        }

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
                    playStream(url, stationName, stationTags)
                }
            }
            "PAUSE" -> {
                exoPlayer.pause()
            }
            "STOP" -> {
                stopPlayback()
                stopSelf()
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
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
