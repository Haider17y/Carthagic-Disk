package com.example.player

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.MusicRepository
import com.example.data.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sin

@OptIn(UnstableApi::class)
class CarthagicAudioEngine(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    // Audio Effects Controller
    val effectsController = AudioEffectsController()

    // 8D pan processor
    val panAudioProcessor = PanAudioProcessor()

    // Real audio-spectrum frequency visualizer processor
    val visualizerAudioProcessor = VisualizerAudioProcessor()

    // ExoPlayer Core with custom renderers factory to process audio through audio processors
    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setRenderersFactory(
            object : androidx.media3.exoplayer.DefaultRenderersFactory(context) {
                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean
                ): androidx.media3.exoplayer.audio.AudioSink? {
                    return androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                        .setAudioProcessors(arrayOf(visualizerAudioProcessor, panAudioProcessor))
                        .build()
                }
            }
        )
        .build().apply {
            val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
                .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                .build()
            setAudioAttributes(audioAttributes, true)
            setWakeMode(androidx.media3.common.C.WAKE_MODE_LOCAL)
        }

    private val prefs = context.getSharedPreferences("carthagic_player_prefs", Context.MODE_PRIVATE)

    // --- PLAYBACK STATES ---
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackPosition = MutableStateFlow(0L)
    val playbackPosition: StateFlow<Long> = _playbackPosition.asStateFlow()

    private val _playbackDuration = MutableStateFlow(0L)
    val playbackDuration: StateFlow<Long> = _playbackDuration.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentQueueIndex = MutableStateFlow(-1)
    val currentQueueIndex: StateFlow<Int> = _currentQueueIndex.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(prefs.getBoolean("shuffle_enabled", false))
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(
        PlaybackRepeatMode.valueOf(prefs.getString("repeat_mode", PlaybackRepeatMode.OFF.name) ?: PlaybackRepeatMode.OFF.name)
    )
    val repeatMode: StateFlow<PlaybackRepeatMode> = _repeatMode.asStateFlow()

    // 3D and 8D Audio Modes
    private val _is3dModeEnabled = MutableStateFlow(prefs.getBoolean("is_3d_mode_enabled", false))
    val is3dModeEnabled: StateFlow<Boolean> = _is3dModeEnabled.asStateFlow()

    private val _is8dModeEnabled = MutableStateFlow(prefs.getBoolean("is_8d_mode_enabled", false))
    val is8dModeEnabled: StateFlow<Boolean> = _is8dModeEnabled.asStateFlow()

    // Slide States
    private val _volume = MutableStateFlow(prefs.getFloat("playback_volume", 1.0f))
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _crossfadeDuration = MutableStateFlow(prefs.getInt("crossfade_duration", 0))
    val crossfadeDuration: StateFlow<Int> = _crossfadeDuration.asStateFlow()

    private val _visualizerMode = MutableStateFlow(prefs.getInt("visualizer_mode", 0))
    val visualizerMode: StateFlow<Int> = _visualizerMode.asStateFlow()

    // Sleep Timer Remaining in milliseconds (0 if finished / inactive)
    private val _sleepTimerRemaining = MutableStateFlow(0L)
    val sleepTimerRemaining: StateFlow<Long> = _sleepTimerRemaining.asStateFlow()
    private var sleepTimerJob: Job? = null

    // System gapless playback state
    private val _isGaplessEnabled = MutableStateFlow(prefs.getBoolean("is_gapless_enabled", true))
    val isGaplessEnabled: StateFlow<Boolean> = _isGaplessEnabled.asStateFlow()

    // Live Visualizer Wave Amplitudes (StateFlow of levels, 0f to 1f)
    private val _visualizerAmplitudes = MutableStateFlow<List<Float>>(List(16) { 0.1f })
    val visualizerAmplitudes: StateFlow<List<Float>> = _visualizerAmplitudes.asStateFlow()

    private var crossfadeJob: Job? = null
    private var progressTrackingJob: Job? = null
    private var visualizerJob: Job? = null
    var audioServiceStarted = false

    init {
        setupPlayerListeners()
        startProgressTracking()
        startVisualizerGeneration()
        
        // Connect real audio FFT visualizer update stream
        visualizerAudioProcessor.onVisualizerDataListener = object : VisualizerAudioProcessor.OnVisualizerDataListener {
            override fun onVisualizerUpdate(amplitudes: List<Float>) {
                _visualizerAmplitudes.value = amplitudes
            }
        }

        // Initialize processors
        panAudioProcessor.is8dEnabled = _is8dModeEnabled.value
    }

    private fun setupPlayerListeners() {
        exoPlayer.volume = _volume.value
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) {
                    _playbackDuration.value = exoPlayer.duration.coerceAtLeast(0L)
                    // Auto records in History
                    _currentSong.value?.let { song ->
                        scope.launch {
                            repository.incrementPlayCount(song.id)
                        }
                    }
                    if (!audioServiceStarted) {
                        startAudioService()
                        audioServiceStarted = true
                    }
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    _playbackDuration.value = exoPlayer.duration.coerceAtLeast(0L)
                    // Setup Equalizer with correct session
                    val sessionId = exoPlayer.audioSessionId
                    if (sessionId != 0 && !effectsController.isInitialized) {
                        effectsController.initialize(sessionId)
                        if (_is3dModeEnabled.value) {
                            effectsController.setVirtualizerStrength(1000)
                            effectsController.setReverbPreset(5) // Large Hall
                        }
                    }
                } else if (state == Player.STATE_ENDED) {
                    handlePlaybackEnded()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val index = exoPlayer.currentMediaItemIndex
                if (index in _queue.value.indices) {
                    _currentQueueIndex.value = index
                    _currentSong.value = _queue.value[index]
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0) {
                    effectsController.release()
                    effectsController.initialize(audioSessionId)
                    if (_is3dModeEnabled.value) {
                        effectsController.setVirtualizerStrength(1000)
                        effectsController.setReverbPreset(5) // Large Hall
                    }
                }
            }
        })
    }

    private fun handlePlaybackEnded() {
        when (_repeatMode.value) {
            PlaybackRepeatMode.OFF -> {
                if (_currentQueueIndex.value < _queue.value.lastIndex) {
                    playNext()
                } else {
                    exoPlayer.pause()
                    exoPlayer.seekTo(0)
                    _playbackPosition.value = 0
                }
            }
            PlaybackRepeatMode.REPEAT_ONE -> {
                exoPlayer.seekTo(0)
                exoPlayer.play()
            }
            PlaybackRepeatMode.REPEAT_ALL -> {
                if (_currentQueueIndex.value < _queue.value.lastIndex) {
                    playNext()
                } else {
                    playAtIndex(0)
                }
            }
        }
    }

    // --- PLAYBACK ACTIONS ---
    fun setQueue(songs: List<Song>, startIndex: Int = 0, playOnReady: Boolean = true) {
        if (songs.isEmpty()) {
            _queue.value = emptyList()
            _currentSong.value = null
            _currentQueueIndex.value = -1
            exoPlayer.clearMediaItems()
            return
        }

        val finalQueue: List<Song>
        val finalIndex: Int

        if (_isShuffleEnabled.value && songs.size > 1) {
            val safeIdx = startIndex.coerceIn(songs.indices)
            val startSong = songs[safeIdx]
            val otherSongs = songs.toMutableList().apply { removeAt(safeIdx) }.shuffled()
            finalQueue = listOf(startSong) + otherSongs
            finalIndex = 0
        } else {
            finalQueue = songs
            finalIndex = startIndex.coerceIn(songs.indices)
        }

        _queue.value = finalQueue
        _currentQueueIndex.value = finalIndex
        _currentSong.value = finalQueue[finalIndex]

        // Populate ExoPlayer Concatenating playlist
        exoPlayer.clearMediaItems()
        val mediaItems = finalQueue.map { song ->
            buildMediaItem(song)
        }
        exoPlayer.setMediaItems(mediaItems)
        exoPlayer.seekTo(finalIndex, 0L)
        exoPlayer.prepare()
        if (playOnReady) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    fun playAtIndex(index: Int) {
        if (index in _queue.value.indices) {
            _currentQueueIndex.value = index
            _currentSong.value = _queue.value[index]
            
            // Check crossfade setup
            val crossfadeS = _crossfadeDuration.value
            if (crossfadeS > 0) {
                cancelCrossfade()
                fadeVolumeIn(crossfadeS)
            } else {
                exoPlayer.volume = _volume.value
            }

            exoPlayer.seekTo(index, 0L)
            exoPlayer.play()
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            // Apply volume fade-in if crossfade is set
            val crossfadeS = _crossfadeDuration.value
            if (crossfadeS > 0) {
                fadeVolumeIn(crossfadeS)
            } else {
                exoPlayer.volume = _volume.value
            }
            exoPlayer.play()
        }
    }

    fun playNext() {
        val q = _queue.value
        if (q.isEmpty()) return
        
        val currIdx = _currentQueueIndex.value
        val nextIdx = when (_repeatMode.value) {
            PlaybackRepeatMode.REPEAT_ONE -> currIdx
            else -> {
                if (currIdx < q.lastIndex) currIdx + 1 
                else if (_repeatMode.value == PlaybackRepeatMode.REPEAT_ALL) 0 
                else q.lastIndex
            }
        }

        if (nextIdx != currIdx && nextIdx in q.indices) {
            playAtIndex(nextIdx)
        } else if (_repeatMode.value == PlaybackRepeatMode.REPEAT_ONE && currIdx in q.indices) {
            exoPlayer.seekTo(0)
            exoPlayer.play()
        }
    }

    fun playPrevious() {
        val q = _queue.value
        if (q.isEmpty()) return
        
        val currIdx = _currentQueueIndex.value
        val prevIdx = if (currIdx > 0) currIdx - 1 else if (_repeatMode.value == PlaybackRepeatMode.REPEAT_ALL) q.lastIndex else 0
        if (prevIdx in q.indices) {
            playAtIndex(prevIdx)
        }
    }

    fun skipForward10s() {
        val nextPos = (exoPlayer.currentPosition + 10000L).coerceAtMost(exoPlayer.duration)
        exoPlayer.seekTo(nextPos)
    }

    fun skipBackward10s() {
        val prevPos = (exoPlayer.currentPosition - 10000L).coerceAtLeast(0L)
        exoPlayer.seekTo(prevPos)
    }

    fun seekTo(position: Long) {
        exoPlayer.seekTo(position)
        _playbackPosition.value = position
    }

    // --- SHUFFLE MECHANISM ---
    // Rule: Shuffling does not interrupt or change the current song, but shuffles the future/upcoming queue.
    fun setShuffleEnabled(enabled: Boolean) {
        _isShuffleEnabled.value = enabled
        prefs.edit().putBoolean("shuffle_enabled", enabled).apply()
        val q = _queue.value.toMutableList()
        val currIdx = _currentQueueIndex.value
        val current = _currentSong.value

        if (enabled && q.isNotEmpty() && currIdx in q.indices && current != null) {
            // Keep playback history where it is, and shuffle only the upcoming items!
            val playedPart = q.subList(0, currIdx + 1)
            val upcomingPart = q.subList(currIdx + 1, q.size).shuffled()
            val shuffledQueue = playedPart + upcomingPart

            // Update queue flow state without triggering restarts
            _queue.value = shuffledQueue

            // Convert and replace upcoming items inside ExoPlayer
            val upcomingMediaItems = upcomingPart.map { song ->
                buildMediaItem(song)
            }

            // Slice out and clear old future items and append the newly randomized future items
            val removeCount = q.size - (currIdx + 1)
            if (removeCount > 0) {
                exoPlayer.removeMediaItems(currIdx + 1, q.size)
            }
            if (upcomingMediaItems.isNotEmpty()) {
                exoPlayer.addMediaItems(upcomingMediaItems)
            }
        } else if (!enabled && q.isNotEmpty() && currIdx in q.indices && current != null) {
            // Revert state back to natural library ordering while keeping current song playing seamlessly
            scope.launch {
                val naturalList = repository.allSongs.value
                val remainingSorted = naturalList.filter { s -> q.any { it.id == s.id } && s.id != current.id }
                val restoredQueue = listOf(current) + remainingSorted
                _queue.value = restoredQueue
                _currentQueueIndex.value = 0

                val currentPos = exoPlayer.currentPosition
                val isPlayingSaved = exoPlayer.isPlaying
                exoPlayer.clearMediaItems()
                val mediaItems = restoredQueue.map { song ->
                    buildMediaItem(song)
                }
                exoPlayer.setMediaItems(mediaItems)
                exoPlayer.seekTo(0, currentPos)
                exoPlayer.prepare()
                if (isPlayingSaved) {
                    exoPlayer.play()
                }
            }
        }
    }

    fun cycleRepeatMode() {
        val nextMode = when (_repeatMode.value) {
            PlaybackRepeatMode.OFF -> PlaybackRepeatMode.REPEAT_ONE
            PlaybackRepeatMode.REPEAT_ONE -> PlaybackRepeatMode.REPEAT_ALL
            PlaybackRepeatMode.REPEAT_ALL -> PlaybackRepeatMode.OFF
        }
        _repeatMode.value = nextMode
        prefs.edit().putString("repeat_mode", nextMode.name).apply()
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0.0f, 1.0f)
        _volume.value = clamped
        prefs.edit().putFloat("playback_volume", clamped).apply()
        if (crossfadeJob?.isActive != true) {
            exoPlayer.volume = clamped
        }
    }

    fun setCrossfadeDuration(seconds: Int) {
        val coerced = seconds.coerceIn(0, 10)
        _crossfadeDuration.value = coerced
        prefs.edit().putInt("crossfade_duration", coerced).apply()
    }

    fun cycleVisualizerMode() {
        val nextMode = (_visualizerMode.value + 1) % 9
        _visualizerMode.value = nextMode
        prefs.edit().putInt("visualizer_mode", nextMode).apply()
    }

    fun setVisualizerMode(mode: Int) {
        val coerced = mode.coerceIn(0, 8)
        _visualizerMode.value = coerced
        prefs.edit().putInt("visualizer_mode", coerced).apply()
    }

    fun set3dModeEnabled(enabled: Boolean) {
        _is3dModeEnabled.value = enabled
        prefs.edit().putBoolean("is_3d_mode_enabled", enabled).apply()
        if (effectsController.isInitialized) {
            if (enabled) {
                effectsController.setVirtualizerStrength(1000)
                effectsController.setReverbPreset(5) // Large Hall
            } else {
                effectsController.setVirtualizerStrength(0)
                effectsController.setReverbPreset(0) // None
            }
        }
    }

    fun set8dModeEnabled(enabled: Boolean) {
        _is8dModeEnabled.value = enabled
        prefs.edit().putBoolean("is_8d_mode_enabled", enabled).apply()
        panAudioProcessor.is8dEnabled = enabled
    }

    fun setGaplessEnabled(enabled: Boolean) {
        _isGaplessEnabled.value = enabled
        prefs.edit().putBoolean("is_gapless_enabled", enabled).apply()
    }

    // --- REORDER QUEUE ---
    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val list = _queue.value.toMutableList()
        if (fromIndex in list.indices && toIndex in list.indices) {
            val moved = list.removeAt(fromIndex)
            list.add(toIndex, moved)
            _queue.value = list
            
            // Adjust current index
            val current = _currentSong.value
            _currentQueueIndex.value = list.indexOfFirst { it.id == current?.id }
            
            // Sync with ExoPlayer list
            val currentPos = exoPlayer.currentPosition
            val isPlayingSaved = exoPlayer.isPlaying
            exoPlayer.clearMediaItems()
            val mediaItems = list.map { song ->
                buildMediaItem(song)
            }
            exoPlayer.setMediaItems(mediaItems)
            exoPlayer.seekTo(_currentQueueIndex.value, currentPos)
            exoPlayer.prepare()
            if (isPlayingSaved) {
                exoPlayer.play()
            }
        }
    }

    fun removeFromQueue(songId: String) {
        val list = _queue.value.toMutableList()
        val indexToRemove = list.indexOfFirst { it.id == songId }
        if (indexToRemove != -1) {
            list.removeAt(indexToRemove)
            _queue.value = list
            
            if (list.isEmpty()) {
                setQueue(emptyList())
                return
            }

            // Sync with Player
            val current = _currentSong.value
            if (current?.id == songId) {
                // If removing now playing, play next
                playNext()
            } else {
                // Adjust index
                _currentQueueIndex.value = list.indexOfFirst { it.id == current?.id }
                exoPlayer.removeMediaItem(indexToRemove)
            }
        }
    }

    fun clearQueue() {
        setQueue(emptyList())
    }

    // --- SLEEP TIMER ---
    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemaining.value = 0L
            return
        }

        val durationMs = minutes * 60 * 1000L
        val triggerTime = System.currentTimeMillis() + durationMs

        sleepTimerJob = scope.launch(Dispatchers.Main) {
            while (System.currentTimeMillis() < triggerTime) {
                val remaining = triggerTime - System.currentTimeMillis()
                _sleepTimerRemaining.value = remaining.coerceAtLeast(0L)
                delay(1000)
            }
            // Timer expired, fade out music and pause!
            _sleepTimerRemaining.value = 0L
            fadeVolumeOutAndPause()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerRemaining.value = 0L
    }

    // --- AUXILIARY FADERS & PROCESSORS ---
    private fun cancelCrossfade() {
        crossfadeJob?.cancel()
        crossfadeJob = null
    }

    private fun fadeVolumeIn(durationSeconds: Int) {
        cancelCrossfade()
        crossfadeJob = scope.launch(Dispatchers.Main) {
            val steps = 15
            val stepDelay = (durationSeconds * 1000L) / steps
            for (i in 1..steps) {
                val progress = i.toFloat() / steps
                exoPlayer.volume = progress * _volume.value
                delay(stepDelay)
            }
            exoPlayer.volume = _volume.value
        }
    }

    private fun fadeVolumeOutAndPause() {
        cancelCrossfade()
        crossfadeJob = scope.launch(Dispatchers.Main) {
            val steps = 15
            val stepDelay = 100L
            val currentVol = exoPlayer.volume
            for (i in steps downTo 0) {
                val progress = i.toFloat() / steps
                exoPlayer.volume = progress * currentVol
                delay(stepDelay)
            }
            exoPlayer.pause()
            exoPlayer.volume = _volume.value
        }
    }

    // --- TRACKING LOOP ---
    private fun startProgressTracking() {
        progressTrackingJob?.cancel()
        progressTrackingJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                if (exoPlayer.isPlaying) {
                    val pos = exoPlayer.currentPosition
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    _playbackPosition.value = pos
                    _playbackDuration.value = dur

                    // CROSSFADING MECHANIC AT RAMP END
                    val crossfadeS = _crossfadeDuration.value
                    if (crossfadeS > 0 && dur > 0 && (dur - pos) <= (crossfadeS * 1000L)) {
                        val currIdx = _currentQueueIndex.value
                        // Trigger seamless pre-crossfade if there exists a next element
                        if (currIdx < _queue.value.lastIndex || _repeatMode.value == PlaybackRepeatMode.REPEAT_ALL) {
                            val nextIdx = if (currIdx < _queue.value.lastIndex) currIdx + 1 else 0
                            
                            // Let's fade out, transition, then fade in!
                            triggerCrossfadeTransitionTo(nextIdx, crossfadeS)
                        }
                    }
                }
                delay(250)
            }
        }
    }

    private fun triggerCrossfadeTransitionTo(nextIdx: Int, durationSeconds: Int) {
        if (crossfadeJob?.isActive == true) return // Already crossfading
        crossfadeJob = scope.launch(Dispatchers.Main) {
            val steps = 15
            val stepDelay = (durationSeconds * 1000L) / steps
            
            // Fade Out Current
            val startingVol = exoPlayer.volume
            for (i in steps downTo 1) {
                val fraction = i.toFloat() / steps
                exoPlayer.volume = fraction * startingVol
                delay(stepDelay)
            }
            
            // Seek and play next
            if (nextIdx in _queue.value.indices) {
                _currentQueueIndex.value = nextIdx
                _currentSong.value = _queue.value[nextIdx]
                exoPlayer.seekTo(nextIdx, 0L)
                exoPlayer.play()
                
                // Fade In Next
                for (i in 1..steps) {
                    val fraction = i.toFloat() / steps
                    exoPlayer.volume = fraction * _volume.value
                    delay(stepDelay)
                }
            }
            exoPlayer.volume = _volume.value
            crossfadeJob = null
        }
    }

    // --- SYNCED VISUALIZER LOOP ---
    private fun startVisualizerGeneration() {
        visualizerJob?.cancel()
        visualizerJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                if (!_isPlaying.value) {
                    val current = _visualizerAmplitudes.value
                    val decayed = current.map { (it - 0.08f).coerceAtLeast(0.04f) }
                    _visualizerAmplitudes.value = decayed
                }
                delay(55)
            }
        }
    }
    
    private fun buildMediaItem(song: Song): MediaItem {
        val artworkUri = android.net.Uri.withAppendedPath(
            android.provider.MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
            song.albumId.toString()
        )
        var artworkBytes: ByteArray? = null
        try {
            context.contentResolver.openInputStream(artworkUri)?.use { inputStream ->
                val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    val stream = java.io.ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, stream)
                    artworkBytes = stream.toByteArray()
                }
            }
        } catch (e: Exception) {
            // Keep it null
        }

        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)

        if (artworkBytes != null) {
            metadataBuilder.setArtworkData(artworkBytes, androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }

        val metadata = metadataBuilder.build()

        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(Uri.parse(song.uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    fun startAudioService() {
        try {
            val intent = android.content.Intent(context, com.example.player.CarthagicAudioService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            Log.e("AudioEngine", "Failed to start background audio service", e)
        }
    }

    fun release() {
        scope.cancel()
        progressTrackingJob?.cancel()
        crossfadeJob?.cancel()
        visualizerJob?.cancel()
        sleepTimerJob?.cancel()
        effectsController.release()
        exoPlayer.release()
        audioServiceStarted = false
    }
}

enum class PlaybackRepeatMode {
    OFF, REPEAT_ONE, REPEAT_ALL
}
