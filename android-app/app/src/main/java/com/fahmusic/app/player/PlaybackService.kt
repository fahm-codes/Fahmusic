package com.fahmusic.app.player

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.LoudnessEnhancer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.fahmusic.app.MainActivity
import com.fahmusic.app.data.InnerTubeClient

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedAudioSessionId: Int = 0

    companion object {
        private const val NORMALIZATION_GAIN_MB = 250 // gentle +2.5 dB when user opts in
        @Volatile
        private var instance: PlaybackService? = null
        @Volatile
        private var normalizationEnabled: Boolean = false

        fun setVolumeNormalization(enabled: Boolean) {
            normalizationEnabled = enabled
            instance?.applyNormalization()
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyNormalization() {
        val sessionId = exoPlayer?.audioSessionId ?: 0
        if (!normalizationEnabled) {
            runCatching { loudnessEnhancer?.enabled = false }
            return
        }
        if (sessionId <= 0) return
        if (loudnessEnhancer == null || attachedAudioSessionId != sessionId) {
            releaseLoudnessEnhancer()
            loudnessEnhancer = runCatching {
                LoudnessEnhancer(sessionId).apply {
                    setTargetGain(NORMALIZATION_GAIN_MB)
                }
            }.getOrNull()
            attachedAudioSessionId = sessionId
        }
        runCatching { loudnessEnhancer?.enabled = true }
    }

    private fun releaseLoudnessEnhancer() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        attachedAudioSessionId = 0
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        instance = this
        // High-clarity music output: no speech processing, no downmix, no forced normalization.
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(InnerTubeClient.PLAYER_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) applyNormalization()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) applyNormalization()
            }
        })
        exoPlayer = player

        val sessionIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        releaseLoudnessEnhancer()
        mediaSession?.run {
            player.release()
            release()
        }
        exoPlayer = null
        mediaSession = null
        super.onDestroy()
    }
}
