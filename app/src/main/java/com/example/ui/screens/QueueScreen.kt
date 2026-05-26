package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Song
import com.example.ui.theme.*
import com.example.ui.viewmodels.MainViewModel

@Composable
fun QueueScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val queue by viewModel.queue.collectAsState()
    val currentIndex by viewModel.currentQueueIndex.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarthageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            // Queue view header featuring Back Button
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("queue_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = CarthageGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CARTHAGIC DISK",
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = CarthageGold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                )

                if (queue.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearQueue() },
                        modifier = Modifier.testTag("clear_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = Color.Red,
                            modifier = Modifier.size(16.dp).padding(end = 4.dp)
                        )
                        Text(
                            text = "CLEAR ALL",
                            color = Color.Red,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = null,
                            tint = CarthageMuted,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Your active playback queue is empty.",
                            color = CarthageMuted
                        )
                        Text(
                            text = "Tap any song in Library to start playing!",
                            style = MaterialTheme.typography.bodyMedium.copy(color = CarthageMuted),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                // Split queue logically based on current player position
                val nowPlaying = queue.getOrNull(currentIndex)
                val playingNext = if (currentIndex != -1 && currentIndex + 1 < queue.size) {
                    queue.getOrNull(currentIndex + 1)
                } else null
                
                val laterInQueue = if (currentIndex != -1 && currentIndex + 2 < queue.size) {
                    queue.subList(currentIndex + 2, queue.size)
                } else if (currentIndex == -1) {
                    queue
                } else emptyList()

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("queue_items_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    
                    // 1. NOW PLAYING COMPONENT (HERO ROW)
                    if (nowPlaying != null) {
                        item(key = "now_playing_${nowPlaying.id}") {
                            QueueSectionHeader("NOW CHARGED")
                            QueueSongRow(
                                song = nowPlaying,
                                isNowPlaying = true,
                                onPlay = { /* Already playing */ },
                                onRemove = { viewModel.removeSongFromQueue(nowPlaying.id) },
                                onUp = {},
                                onDown = {},
                                canMoveUp = false,
                                canMoveDown = false
                            )
                        }
                    }

                    // 2. PLAYING NEXT COMPONENT
                    if (playingNext != null) {
                        item(key = "playing_next_${playingNext.id}") {
                            QueueSectionHeader("PLAYING NEXT")
                            QueueSongRow(
                                song = playingNext,
                                isNowPlaying = false,
                                onPlay = { viewModel.playAtIndex(currentIndex + 1) },
                                onRemove = { viewModel.removeSongFromQueue(playingNext.id) },
                                onUp = { 
                                    viewModel.reorderQueue(currentIndex + 1, currentIndex)
                                },
                                onDown = {
                                    if (currentIndex + 2 in queue.indices) {
                                        viewModel.reorderQueue(currentIndex + 1, currentIndex + 2)
                                    }
                                },
                                canMoveUp = true,
                                canMoveDown = currentIndex + 2 in queue.indices
                            )
                        }
                    }

                    // 3. LATER IN QUEUE LIST
                    if (laterInQueue.isNotEmpty()) {
                        item(key = "header_later") {
                            QueueSectionHeader("LATER IN QUEUE")
                        }
                        
                        itemsIndexed(
                            items = laterInQueue,
                            key = { _, song -> "later_${song.id}" }
                        ) { relativeIdx, song ->
                            // Calculate global index in full playlist queue
                            val globalIdx = if (currentIndex != -1) currentIndex + 2 + relativeIdx else relativeIdx
                            
                            QueueSongRow(
                                song = song,
                                isNowPlaying = false,
                                onPlay = { viewModel.playAtIndex(globalIdx) },
                                onRemove = { viewModel.removeSongFromQueue(song.id) },
                                onUp = {
                                    viewModel.reorderQueue(globalIdx, globalIdx - 1)
                                },
                                onDown = {
                                    viewModel.reorderQueue(globalIdx, globalIdx + 1)
                                },
                                canMoveUp = globalIdx > 0 && globalIdx != currentIndex,
                                canMoveDown = globalIdx < queue.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            color = CarthageGold,
            letterSpacing = 1.5.sp
        ),
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun QueueSongRow(
    song: Song,
    isNowPlaying: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() },
        colors = CardDefaults.cardColors(
            containerColor = if (isNowPlaying) CarthageSurfaceVariant else CarthageSurface
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isNowPlaying) Icons.Default.VolumeUp else Icons.Default.MusicNote,
                contentDescription = null,
                tint = if (isNowPlaying) CarthageGold else CarthageTealAccent,
                modifier = Modifier.size(20.dp).padding(end = 4.dp)
            )
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.displayTitle,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.displayArtist,
                    color = if (isNowPlaying) CarthageGold else CarthageMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Upward movement
            if (canMoveUp) {
                IconButton(onClick = onUp, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Move Up",
                        tint = CarthageMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Downward movement
            if (canMoveDown) {
                IconButton(onClick = onDown, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "Move Down",
                        tint = CarthageMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Remove Button
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.RemoveCircleOutline,
                    contentDescription = "Remove From Queue",
                    tint = Color.Red.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
