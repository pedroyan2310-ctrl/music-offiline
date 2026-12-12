package com.pedroyan.musicplayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle

/**
 * Serviço em primeiro plano responsável por tocar as músicas mesmo com o app
 * minimizado ou a tela bloqueada, exibindo uma notificação com os controles.
 */
class MusicService : Service() {

    companion object {
        const val CHANNEL_ID = "music_playback_channel"
        const val NOTIFICATION_ID = 1

        const val ACTION_PLAY_PAUSE = "com.pedroyan.musicplayer.PLAY_PAUSE"
        const val ACTION_NEXT = "com.pedroyan.musicplayer.NEXT"
        const val ACTION_PREVIOUS = "com.pedroyan.musicplayer.PREVIOUS"
        const val ACTION_STOP = "com.pedroyan.musicplayer.STOP"
    }

    interface PlaybackListener {
        fun onStateChanged(isPlaying: Boolean, song: Song?, position: Int)
        fun onProgress(currentMs: Int, totalMs: Int)
        fun onSongCompleted()
    }

    private val binder = MusicBinder()
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var mediaSession: MediaSessionCompat

    var playlist: List<Song> = emptyList()
        private set
    var currentIndex: Int = -1
        private set
    var isShuffleOn: Boolean = false
    var isRepeatOn: Boolean = false

    private var listener: PlaybackListener? = null

    inner class MusicBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSessionCompat(this, "OfflineMusicPlayerSession")
        mediaSession.isActive = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> togglePlayPause()
            ACTION_NEXT -> playNext()
            ACTION_PREVIOUS -> playPrevious()
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    fun setListener(listener: PlaybackListener?) {
        this.listener = listener
    }

    fun setPlaylist(songs: List<Song>) {
        playlist = songs
    }

    fun playAt(index: Int) {
        if (index !in playlist.indices) return
        currentIndex = index
        val song = playlist[index]

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(this@MusicService, song.uri)
            setOnPreparedListener {
                it.start()
                notifyState()
                startForeground(NOTIFICATION_ID, buildNotification(song, true))
            }
            setOnCompletionListener {
                listener?.onSongCompleted()
                if (isRepeatOn) {
                    playAt(currentIndex)
                } else {
                    playNext()
                }
            }
            prepareAsync()
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.start()
        }
        notifyState()
        currentSong()?.let {
            updateNotification(it, player.isPlaying)
        }
    }

    fun playNext() {
        if (playlist.isEmpty()) return
        val nextIndex = if (isShuffleOn) {
            playlist.indices.random()
        } else {
            (currentIndex + 1) % playlist.size
        }
        playAt(nextIndex)
    }

    fun playPrevious() {
        if (playlist.isEmpty()) return
        val prevIndex = if (isShuffleOn) {
            playlist.indices.random()
        } else {
            if (currentIndex - 1 < 0) playlist.size - 1 else currentIndex - 1
        }
        playAt(prevIndex)
    }

    fun seekTo(ms: Int) {
        mediaPlayer?.seekTo(ms)
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    fun currentPosition(): Int = mediaPlayer?.currentPosition ?: 0

    fun currentDuration(): Int = mediaPlayer?.duration ?: 0

    fun currentSong(): Song? = playlist.getOrNull(currentIndex)

    private fun notifyState() {
        listener?.onStateChanged(isPlaying(), currentSong(), currentIndex)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reprodução de música",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controles de reprodução da música atual"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun actionIntent(action: String): PendingIntent {
        val intent = Intent(this, MusicService::class.java).setAction(action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getService(this, action.hashCode(), intent, flags)
    }

    private fun buildNotification(song: Song, isPlaying: Boolean): android.app.Notification {
        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(song.title)
            .setContentText(song.artist)
            .setContentIntent(openAppIntent)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_media_previous, "Anterior", actionIntent(ACTION_PREVIOUS))
            .addAction(playPauseIcon, "Play/Pause", actionIntent(ACTION_PLAY_PAUSE))
            .addAction(android.R.drawable.ic_media_next, "Próxima", actionIntent(ACTION_NEXT))
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .setOngoing(isPlaying)
            .build()
    }

    private fun updateNotification(song: Song, isPlaying: Boolean) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(song, isPlaying))
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        mediaPlayer = null
        mediaSession.release()
        super.onDestroy()
    }
}
