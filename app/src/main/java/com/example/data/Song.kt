package com.example.data

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = 0,
    val genre: String? = null,
    val duration: Long = 0,
    val path: String = "",
    val uriString: String = "",
    val dateAdded: Long = 0,
    val size: Long = 0,
    val isFavorite: Boolean = false,
    val lyrics: String? = null,
    val playCount: Int = 0,
    val lastPlayed: Long = 0
) {
    // Elegant fallback display logic
    val displayTitle: String get() = title.ifBlank { "Unknown Track" }
    val displayArtist: String get() = artist.ifBlank { "Unknown Artist" }
    val displayAlbum: String get() = album.ifBlank { "Unknown Album" }
}
