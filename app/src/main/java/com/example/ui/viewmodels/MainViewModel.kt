package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CarthagicApplication
import com.example.data.PlaylistEntity
import com.example.data.Song
import com.example.player.PlaybackRepeatMode
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CarthagicApplication
    private val repository = app.repository
    private val audioEngine = app.audioEngine

    init {
        viewModelScope.launch {
            repository.allSongs.collect { songs ->
                if (songs.isNotEmpty() && audioEngine.queue.value.isEmpty()) {
                    // Preload first song silently without autoplay on startup
                    audioEngine.setQueue(songs, 0, playOnReady = false)
                }
            }
        }
    }

    // --- STATE FLOWS ---
    val allSongs: StateFlow<List<Song>> = repository.allSongs
    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentSong: StateFlow<Song?> = audioEngine.currentSong
    val isPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    val playbackPosition: StateFlow<Long> = audioEngine.playbackPosition
    val playbackDuration: StateFlow<Long> = audioEngine.playbackDuration
    val queue: StateFlow<List<Song>> = audioEngine.queue
    val currentQueueIndex: StateFlow<Int> = audioEngine.currentQueueIndex
    val isShuffleEnabled: StateFlow<Boolean> = audioEngine.isShuffleEnabled
    val repeatMode: StateFlow<PlaybackRepeatMode> = audioEngine.repeatMode
    val volume: StateFlow<Float> = audioEngine.volume
    val crossfadeDuration: StateFlow<Int> = audioEngine.crossfadeDuration
    val visualizerMode: StateFlow<Int> = audioEngine.visualizerMode
    val is3dModeEnabled: StateFlow<Boolean> = audioEngine.is3dModeEnabled
    val is8dModeEnabled: StateFlow<Boolean> = audioEngine.is8dModeEnabled
    val sleepTimerRemaining: StateFlow<Long> = audioEngine.sleepTimerRemaining
    val isGaplessEnabled: StateFlow<Boolean> = audioEngine.isGaplessEnabled
    val visualizerAmplitudes: StateFlow<List<Float>> = audioEngine.visualizerAmplitudes

    // Selected playlist songs
    private val _selectedPlaylistId = MutableStateFlow<Long?>(null)
    val selectedPlaylistId: StateFlow<Long?> = _selectedPlaylistId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val playlistSongs: StateFlow<List<Song>> = _selectedPlaylistId
        .flatMapLatest { id ->
            if (id != null) repository.getPlaylistSongs(id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Search & Sort States
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val prefs = application.getSharedPreferences("carthagic_player_prefs", android.content.Context.MODE_PRIVATE)

    // Dynamic Player UI Styling & Background Preset Controllers
    private val _playerTheme = MutableStateFlow(prefs.getString("player_theme", "Carthage Gold") ?: "Carthage Gold")
    val playerTheme: StateFlow<String> = _playerTheme.asStateFlow()

    private val _playerBackground = MutableStateFlow(prefs.getString("player_bg", "Astral Gold") ?: "Astral Gold")
    val playerBackground: StateFlow<String> = _playerBackground.asStateFlow()

    fun setPlayerTheme(theme: String) {
        _playerTheme.value = theme
        prefs.edit().putString("player_theme", theme).apply()
    }

    fun setPlayerBackground(bg: String) {
        _playerBackground.value = bg
        prefs.edit().putString("player_bg", bg).apply()
    }

    private val _sortOrder = MutableStateFlow(SongSortOrder.TITLE)
    val sortOrder: StateFlow<SongSortOrder> = _sortOrder.asStateFlow()

    // Filtered & Sorted Songs Row Flow
    val filteredSongs: StateFlow<List<Song>> = combine(
        allSongs,
        _searchQuery,
        _sortOrder
    ) { songs, query, order ->
        val filtered = if (query.isBlank()) {
            songs
        } else {
            songs.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.artist.contains(query, ignoreCase = true) ||
                        it.album.contains(query, ignoreCase = true)
            }
        }
        when (order) {
            SongSortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SongSortOrder.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SongSortOrder.DURATION -> filtered.sortedBy { it.duration }
            SongSortOrder.DATE_ADDED -> filtered.sortedByDescending { it.dateAdded }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Frequently Used Play / History Lists
    val recentlyAdded: StateFlow<List<Song>> = allSongs
        .map { songs -> songs.sortedByDescending { it.dateAdded }.take(8) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastPlayed: StateFlow<List<Song>> = allSongs
        .map { songs -> songs.filter { it.lastPlayed > 0 }.sortedByDescending { it.lastPlayed }.take(8) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live lyrics flow matching Now Playing Track
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentSongLyrics: StateFlow<String?> = currentSong
        .flatMapLatest { song ->
            if (song != null) repository.getLyricsFlow(song.id)
            else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- CONTROLLER HANDLERS ---
    fun togglePlayPause() = audioEngine.togglePlayPause()
    fun playNext() = audioEngine.playNext()
    fun playPrevious() = audioEngine.playPrevious()
    fun playAtIndex(index: Int) = audioEngine.playAtIndex(index)
    fun skipForward10s() = audioEngine.skipForward10s()
    fun skipBackward10s() = audioEngine.skipBackward10s()
    fun seekTo(position: Long) = audioEngine.seekTo(position)
    
    fun playSongWithQueue(target: Song, fullList: List<Song>) {
        val index = fullList.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
        audioEngine.setQueue(fullList, index)
    }

    fun addSongToQueue(song: Song) {
        val currentQueue = audioEngine.queue.value.toMutableList()
        currentQueue.add(song)
        audioEngine.setQueue(currentQueue, audioEngine.currentQueueIndex.value)
    }

    fun removeSongFromQueue(songId: String) = audioEngine.removeFromQueue(songId)
    fun reorderQueue(fromIndex: Int, toIndex: Int) = audioEngine.reorderQueue(fromIndex, toIndex)
    fun clearQueue() = audioEngine.clearQueue()

    fun toggleShuffle() = audioEngine.setShuffleEnabled(!audioEngine.isShuffleEnabled.value)
    fun cycleRepeatMode() = audioEngine.cycleRepeatMode()
    fun setVolume(vol: Float) = audioEngine.setVolume(vol)
    fun setCrossfade(seconds: Int) = audioEngine.setCrossfadeDuration(seconds)
    fun setGaplessEnabled(enabled: Boolean) = audioEngine.setGaplessEnabled(enabled)
    fun set3dModeEnabled(enabled: Boolean) = audioEngine.set3dModeEnabled(enabled)
    fun set8dModeEnabled(enabled: Boolean) = audioEngine.set8dModeEnabled(enabled)
    fun cycleVisualizerMode() = audioEngine.cycleVisualizerMode()
    fun setVisualizerMode(mode: Int) = audioEngine.setVisualizerMode(mode)

    fun toggleFavorite(songId: String) {
        viewModelScope.launch { repository.toggleFavorite(songId) }
    }

    // --- LYRICS ---
    fun editLyrics(songId: String, text: String) {
        viewModelScope.launch { repository.saveLyrics(songId, text) }
    }

    // --- TAG EDITOR ---
    fun updateSongTags(songId: String, title: String, artist: String, album: String, genre: String) {
        viewModelScope.launch {
            repository.saveTagOverride(songId, title, artist, album, genre)
        }
    }

    fun deleteSongTagsOverride(songId: String) {
        viewModelScope.launch {
            repository.deleteTagOverride(songId)
        }
    }

    // --- PLAYLIST ACTIONS ---
    fun createPlaylist(name: String) {
        viewModelScope.launch { repository.createPlaylist(name) }
    }

    fun selectPlaylist(id: Long?) {
        _selectedPlaylistId.value = id
    }

    fun addSongToPlaylist(playlistId: Long, songId: String) {
        viewModelScope.launch { repository.addSongToPlaylist(playlistId, songId) }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: String) {
        viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun reorderPlaylist(playlistId: Long, orderedSongIds: List<String>) {
        viewModelScope.launch { repository.reorderPlaylistSongs(playlistId, orderedSongIds) }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch { repository.renamePlaylist(playlistId, newName) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    // --- EQ & EFFECTS ---
    fun getEqualizerController() = audioEngine.effectsController

    // --- SEARCH / SORT GETTERS ---
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: SongSortOrder) {
        _sortOrder.value = order
    }

    // --- RE-SCAN MEDIASTORE ---
    fun triggerMediaScan() {
        repository.scanMusic()
    }

    // --- SLEEP TIMER ---
    fun setSleepTimer(minutes: Int) {
        audioEngine.startSleepTimer(minutes)
    }

    fun cancelSleepTimer() {
        audioEngine.cancelSleepTimer()
    }

    // --- DELETE SONG ---
    fun deleteSongCompletely(songId: String) {
        // Remove from current queue
        audioEngine.removeFromQueue(songId)
        // Clean overrides / favorites / history in background
        viewModelScope.launch {
            repository.saveLyrics(songId, "")
            repository.deleteTagOverride(songId)
            // Note: Scanned files cannot be deleted from write-protected media on Android >= 10 without MediaStore scoped-delete permission dialog,
            // but we suppress/remove them immediately from our active lists.
        }
    }

    override fun onCleared() {
        // Keep service alive, but clean if application closes
        super.onCleared()
    }
}

enum class SongSortOrder {
    TITLE, ARTIST, DURATION, DATE_ADDED
}
