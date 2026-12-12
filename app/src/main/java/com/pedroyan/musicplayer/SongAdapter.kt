package com.pedroyan.musicplayer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pedroyan.musicplayer.databinding.ItemSongBinding
import java.util.Locale

class SongAdapter(
    private val onSongClick: (Int) -> Unit
) : RecyclerView.Adapter<SongAdapter.SongViewHolder>() {

    private var songs: List<Song> = emptyList()
    private var playingIndex: Int = -1

    fun submitList(newSongs: List<Song>) {
        songs = newSongs
        notifyDataSetChanged()
    }

    fun setPlayingIndex(index: Int) {
        val old = playingIndex
        playingIndex = index
        if (old in songs.indices) notifyItemChanged(old)
        if (playingIndex in songs.indices) notifyItemChanged(playingIndex)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val binding = ItemSongBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SongViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        holder.bind(songs[position], position == playingIndex)
    }

    override fun getItemCount(): Int = songs.size

    inner class SongViewHolder(private val binding: ItemSongBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(song: Song, isPlaying: Boolean) {
            binding.textTitle.text = song.title
            binding.textArtist.text = song.artist
            binding.textDuration.text = formatDuration(song.duration)
            binding.root.isActivated = isPlaying
            binding.iconPlaying.visibility = if (isPlaying) android.view.View.VISIBLE else android.view.View.GONE

            binding.root.setOnClickListener {
                onSongClick(bindingAdapterPosition)
            }
        }

        private fun formatDuration(ms: Long): String {
            val totalSeconds = ms / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }
}
