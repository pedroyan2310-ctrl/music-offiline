package com.pedroyan.musicplayer

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.activity.result.contract.ActivityResultContracts
import com.pedroyan.musicplayer.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity(), MusicService.PlaybackListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: SongAdapter

    private var musicService: MusicService? = null
    private var isBound = false

    private val progressHandler = Handler(Looper.getMainLooper())
    private val progressRunnable = object : Runnable {
        override fun run() {
            musicService?.let {
                binding.seekBar.max = it.currentDuration()
                binding.seekBar.progress = it.currentPosition()
                binding.textCurrentTime.text = formatMillis(it.currentPosition())
                binding.textTotalTime.text = formatMillis(it.currentDuration())
            }
            progressHandler.postDelayed(this, 500)
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            musicService?.setListener(this@MainActivity)
            isBound = true
            loadSongs()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            bindMusicService()
        } else {
            Toast.makeText(
                this,
                "Permissão necessária para ver suas músicas baixadas",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = SongAdapter { position -> onSongSelected(position) }
        binding.recyclerSongs.layoutManager = LinearLayoutManager(this)
        binding.recyclerSongs.adapter = adapter

        binding.buttonPlayPause.setOnClickListener { musicService?.togglePlayPause() }
        binding.buttonNext.setOnClickListener { musicService?.playNext() }
        binding.buttonPrevious.setOnClickListener { musicService?.playPrevious() }

        binding.buttonShuffle.setOnClickListener {
            val service = musicService ?: return@setOnClickListener
            service.isShuffleOn = !service.isShuffleOn
            updateToggleButtons()
        }

        binding.buttonRepeat.setOnClickListener {
            val service = musicService ?: return@setOnClickListener
            service.isRepeatOn = !service.isRepeatOn
            updateToggleButtons()
        }

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    binding.textCurrentTime.text = formatMillis(progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let { musicService?.seekTo(it.progress) }
            }
        })

        checkPermissionAndStart()
    }

    private fun checkPermissionAndStart() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            bindMusicService()
        } else {
            permissionLauncher.launch(permission)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun bindMusicService() {
        val intent = Intent(this, MusicService::class.java)
        startService(intent)
        bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    private fun loadSongs() {
        val songs = MusicRepository.loadAllSongs(this)
        musicService?.setPlaylist(songs)
        adapter.submitList(songs)

        if (songs.isEmpty()) {
            binding.textEmpty.visibility = android.view.View.VISIBLE
        } else {
            binding.textEmpty.visibility = android.view.View.GONE
        }
    }

    private fun onSongSelected(position: Int) {
        musicService?.playAt(position)
    }

    override fun onStateChanged(isPlaying: Boolean, song: Song?, position: Int) {
        runOnUiThread {
            binding.buttonPlayPause.setImageResource(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
            binding.textNowPlayingTitle.text = song?.title ?: getString(R.string.no_song_playing)
            binding.textNowPlayingArtist.text = song?.artist ?: ""
            adapter.setPlayingIndex(position)
            updateToggleButtons()
        }
    }

    override fun onProgress(currentMs: Int, totalMs: Int) {
        // Atualizado via progressRunnable
    }

    override fun onSongCompleted() {
        // Tratado no MusicService (próxima faixa / repetir)
    }

    private fun updateToggleButtons() {
        val service = musicService ?: return
        binding.buttonShuffle.alpha = if (service.isShuffleOn) 1.0f else 0.4f
        binding.buttonRepeat.alpha = if (service.isRepeatOn) 1.0f else 0.4f
    }

    private fun formatMillis(ms: Int): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }

    override fun onResume() {
        super.onResume()
        progressHandler.post(progressRunnable)
    }

    override fun onPause() {
        super.onPause()
        progressHandler.removeCallbacks(progressRunnable)
    }

    override fun onDestroy() {
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
        super.onDestroy()
    }
}
