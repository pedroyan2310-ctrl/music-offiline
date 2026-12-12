package com.pedroyan.musicplayer

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore

/**
 * Busca, no MediaStore do Android, todas as músicas já baixadas/salvas no aparelho
 * (não depende de internet: lê o que já está no armazenamento local).
 */
object MusicRepository {

    fun loadAllSongs(context: Context): List<Song> {
        val songs = mutableListOf<Song>()

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.IS_MUSIC
        )

        // Apenas arquivos de música de verdade (evita toques de notificação, alarmes etc.)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Desconhecido"
                val artist = cursor.getString(artistCol) ?: "Artista desconhecido"
                val duration = cursor.getLong(durationCol)
                val uri = ContentUris.withAppendedId(collection, id)

                songs.add(Song(id, title, artist, duration, uri))
            }
        }

        return songs
    }
}
