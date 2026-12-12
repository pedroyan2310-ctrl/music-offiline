package com.pedroyan.musicplayer

import android.net.Uri

/**
 * Representa uma música encontrada no armazenamento do aparelho.
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val duration: Long,
    val uri: Uri
)
