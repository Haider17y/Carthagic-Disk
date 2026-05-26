package com.example.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao
) {
    private val mediaScanner = MediaScanner(context)
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    // Raw scanned tracks from MediaStore
    private val _rawSongs = MutableStateFlow<List<Song>>(emptyList())

    // Merged reactive flow of all tracks with favorites and tag overrides
    val allSongs: StateFlow<List<Song>> = combine(
        _rawSongs,
        dao.getFavoritesFlow().map { it.associateBy { fav -> fav.songId } },
        dao.getTagOverridesFlow().map { it.associateBy { tag -> tag.songId } },
        dao.getHistoryFlow().map { it.associateBy { hist -> hist.songId } }
    ) { raw, favMap, tagMap, histMap ->
        raw.map { song ->
            val fav = favMap[song.id]?.isFavorite ?: false
            val tag = tagMap[song.id]
            val hist = histMap[song.id]
            
            song.copy(
                title = tag?.title ?: song.title,
                artist = tag?.artist ?: song.artist,
                album = tag?.album ?: song.album,
                genre = tag?.genre ?: song.genre,
                isFavorite = fav,
                playCount = hist?.playCount ?: 0,
                lastPlayed = hist?.lastPlayed ?: 0L
            )
        }
    }.stateIn(
        scope = repositoryScope,
        started = SharingStarted.Lazily,
        initialValue = emptyList()
    )

    init {
        scanMusic()
    }

    fun scanMusic() {
        repositoryScope.launch {
            val scanned = mediaScanner.scanLocalMusic()
            _rawSongs.value = scanned
        }
    }

    // --- FAVORITES ---
    suspend fun toggleFavorite(songId: String) = withContext(Dispatchers.IO) {
        val currentFav = dao.getFavorite(songId)
        val newFavState = !(currentFav?.isFavorite ?: false)
        dao.insertFavorite(FavoriteEntity(songId, newFavState))
    }

    fun isFavoriteFlow(songId: String): Flow<Boolean> {
        return dao.getFavoriteFlow(songId).map { it?.isFavorite ?: false }
    }

    // --- LYRICS ---
    suspend fun saveLyrics(songId: String, text: String) = withContext(Dispatchers.IO) {
        if (text.isBlank()) {
            dao.deleteLyrics(songId)
        } else {
            dao.insertLyrics(LyricsEntity(songId, text))
        }
    }

    suspend fun getLyrics(songId: String): String? = withContext(Dispatchers.IO) {
        dao.getLyrics(songId)?.lyricsText
    }

    fun getLyricsFlow(songId: String): Flow<String?> {
        return dao.getLyricsFlow(songId).map { it?.lyricsText }
    }

    // --- PLAY HISTORY ---
    suspend fun incrementPlayCount(songId: String) = withContext(Dispatchers.IO) {
        val currentItem = dao.getHistoryItem(songId)
        val newCount = (currentItem?.playCount ?: 0) + 1
        dao.insertHistoryItem(PlayHistoryEntity(songId, System.currentTimeMillis(), newCount))
    }

    // --- TAG EDITOR ---
    suspend fun saveTagOverride(
        songId: String,
        title: String,
        artist: String,
        album: String,
        genre: String
    ) = withContext(Dispatchers.IO) {
        dao.insertTagOverride(
            TagOverrideEntity(
                songId = songId,
                title = title.ifBlank { null },
                artist = artist.ifBlank { null },
                album = album.ifBlank { null },
                genre = genre.ifBlank { null }
            )
        )
    }

    suspend fun deleteTagOverride(songId: String) = withContext(Dispatchers.IO) {
        dao.deleteTagOverride(songId)
    }

    // --- PLAYLISTS ---
    val playlists: Flow<List<PlaylistEntity>> = dao.getPlaylistsFlow()

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        dao.insertPlaylist(PlaylistEntity(name = name))
    }

    suspend fun renamePlaylist(id: Long, newName: String) = withContext(Dispatchers.IO) {
        dao.updatePlaylistName(id, newName)
    }

    suspend fun deletePlaylist(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylist(id)
        dao.deletePlaylistSongsOfPlaylist(id)
    }

    fun getPlaylistSongs(playlistId: Long): Flow<List<Song>> {
        return combine(
            dao.getPlaylistSongsFlow(playlistId),
            allSongs
        ) { playlistSongs, songsList ->
            val songMap = songsList.associateBy { it.id }
            playlistSongs.mapNotNull { playSong ->
                songMap[playSong.songId]
            }
        }
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: String) = withContext(Dispatchers.IO) {
        dao.appendSongToPlaylist(playlistId, songId)
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: String) = withContext(Dispatchers.IO) {
        dao.deletePlaylistSong(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<String>) = withContext(Dispatchers.IO) {
        dao.updatePlaylistSongsOrder(playlistId, orderedSongIds)
    }
}
