package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {

    // --- FAVORITES ---
    @Query("SELECT * FROM favorites WHERE isFavorite = 1")
    fun getFavoritesFlow(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE songId = :songId LIMIT 1")
    suspend fun getFavorite(songId: String): FavoriteEntity?

    @Query("SELECT * FROM favorites WHERE songId = :songId LIMIT 1")
    fun getFavoriteFlow(songId: String): Flow<FavoriteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    // --- LYRICS ---
    @Query("SELECT * FROM lyrics WHERE songId = :songId LIMIT 1")
    suspend fun getLyrics(songId: String): LyricsEntity?

    @Query("SELECT * FROM lyrics WHERE songId = :songId LIMIT 1")
    fun getLyricsFlow(songId: String): Flow<LyricsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLyrics(lyrics: LyricsEntity)

    @Query("DELETE FROM lyrics WHERE songId = :songId")
    suspend fun deleteLyrics(songId: String)

    // --- TAG OVERRIDES ---
    @Query("SELECT * FROM tag_overrides")
    fun getTagOverridesFlow(): Flow<List<TagOverrideEntity>>

    @Query("SELECT * FROM tag_overrides WHERE songId = :songId LIMIT 1")
    suspend fun getTagOverride(songId: String): TagOverrideEntity?

    @Query("SELECT * FROM tag_overrides WHERE songId = :songId LIMIT 1")
    fun getTagOverrideFlow(songId: String): Flow<TagOverrideEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTagOverride(override: TagOverrideEntity)

    @Query("DELETE FROM tag_overrides WHERE songId = :songId")
    suspend fun deleteTagOverride(songId: String)

    // --- PLAY HISTORY ---
    @Query("SELECT * FROM play_history ORDER BY lastPlayed DESC")
    fun getHistoryFlow(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE songId = :songId LIMIT 1")
    suspend fun getHistoryItem(songId: String): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryItem(item: PlayHistoryEntity)

    // --- PLAYLISTS ---
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getPlaylistsFlow(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylistById(id: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun updatePlaylistName(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun deletePlaylistSongsOfPlaylist(playlistId: Long)

    // --- PLAYLIST SONGS ---
    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY orderIndex ASC")
    fun getPlaylistSongsFlow(playlistId: Long): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY orderIndex ASC")
    suspend fun getPlaylistSongsList(playlistId: Long): List<PlaylistSongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSong(playlistSong: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun deletePlaylistSong(playlistId: Long, songId: String)

    @Transaction
    suspend fun appendSongToPlaylist(playlistId: Long, songId: String) {
        val currentSongs = getPlaylistSongsList(playlistId)
        val nextIndex = (currentSongs.maxOfOrNull { it.orderIndex } ?: -1) + 1
        insertPlaylistSong(PlaylistSongEntity(playlistId, songId, nextIndex))
    }

    @Transaction
    suspend fun updatePlaylistSongsOrder(playlistId: Long, orderedSongIds: List<String>) {
        // Simple way to handle reordering is to clear and re-insert in order
        deletePlaylistSongsOfPlaylist(playlistId)
        orderedSongIds.forEachIndexed { index, songId ->
            insertPlaylistSong(PlaylistSongEntity(playlistId, songId, index))
        }
    }
}
