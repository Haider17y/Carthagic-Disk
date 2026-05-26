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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlaylistEntity
import com.example.data.Song
import com.example.ui.theme.*
import com.example.ui.viewmodels.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val playlists by viewModel.playlists.collectAsState()
    val currentSelectedId by viewModel.selectedPlaylistId.collectAsState()
    val playlistSongs by viewModel.playlistSongs.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var playlistNameInput by remember { mutableStateOf("") }
    var targetRenamePlaylistId by remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarthageBackground)
    ) {
        if (currentSelectedId == null) {
            // PLAYLISTS DASHBOARD LIST
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MARE NOSTRUM PLAYS",
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = CarthageGold,
                            fontSize = 20.sp
                        )
                    )
                    
                    IconButton(
                        onClick = {
                            playlistNameInput = ""
                            showCreateDialog = true
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CarthageSurface)
                            .testTag("create_playlist_fab")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Create", tint = CarthageTealAccent)
                    }
                }

                if (playlists.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Waves, contentDescription = null, tint = CarthageMuted, modifier = Modifier.size(54.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Your Carthage Playlist Archive is empty.", color = CarthageMuted)
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        itemsIndexed(playlists) { index, playlist ->
                            // Auto fetch the first 4 songs of this playlist to generate mosaic details offline
                            // We can use a launched effect or a State inside the item to fetch, or let the VM expose all.
                            // To make it simple, let's create a mosaic using first 4 songs or beautiful abstract blocks!
                            PlaylistItemRow(
                                playlist = playlist,
                                onClick = { viewModel.selectPlaylist(playlist.id) },
                                onRename = {
                                    targetRenamePlaylistId = playlist.id
                                    playlistNameInput = playlist.name
                                    showRenameDialog = true
                                },
                                onDelete = { viewModel.deletePlaylist(playlist.id) }
                            )
                        }
                    }
                }
            }
        } else {
            // ACTIVE PLAYLIST SONG LIST DETAIL VIEW
            val activePlaylistName = playlists.find { it.id == currentSelectedId }?.name ?: "Carthage Archive"
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.selectPlaylist(null) },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .background(CarthageSurface, shape = RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Back", tint = CarthageGold)
                    }
                    
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activePlaylistName.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(color = CarthageGold)
                        )
                        Text(
                            text = "${playlistSongs.size} chronicled tunes",
                            style = MaterialTheme.typography.bodyMedium.copy(color = CarthageMuted)
                        )
                    }

                    if (playlistSongs.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.playSongWithQueue(playlistSongs.first(), playlistSongs) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CarthageTealPrimary)
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play All", tint = Color.White)
                        }
                    }
                }

                // 2x2 COVER MOSAIC IN LAYOUT HEADER
                if (playlistSongs.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CarthageSurface)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            // Mosaic cover generator
                            Box(
                                modifier = Modifier
                                    .size(115.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black)
                            ) {
                                // Multi-quadrant drawing for 2x2 album arts
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(if (playlistSongs.size > 0) CarthageTealPrimary else CarthageSurfaceVariant), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = CarthageGold.copy(alpha=0.6f), modifier = Modifier.size(14.dp))
                                        }
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(if (playlistSongs.size > 1) CarthageTealAccent else CarthageMutedDark), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Audiotrack, contentDescription = null, tint = CarthageGold.copy(alpha=0.6f), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(if (playlistSongs.size > 2) CarthageGold else CarthageMutedDark), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Album, contentDescription = null, tint = Color.Black.copy(alpha=0.6f), modifier = Modifier.size(14.dp))
                                        }
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(if (playlistSongs.size > 3) CarthageTealPrimary else CarthageSurfaceVariant), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Waves, contentDescription = null, tint = CarthageTealAccent.copy(alpha=0.6f), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                            
                            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(text = "ARCHIVE DISK", style = MaterialTheme.typography.labelLarge.copy(color = CarthageGold))
                                Text(
                                    text = "Auto-generated 2x2 mosaic cover created from indexed songs metadata.",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = CarthageMuted),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // SONGS ITEM ROWS WITH REORDER TRIGGERS
                if (playlistSongs.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("This playlist has no tracks. Long-press on any track in of Library tab and select \"Cast Into Playlist\"!", color = CarthageMuted, textAlign = TextAlign.Center)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("playlist_songs_list")
                    ) {
                        itemsIndexed(playlistSongs) { index, song ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CarthageSurface)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Details
                                Column(
                                    modifier = Modifier
                                        .weight(1.0f)
                                        .clickable { viewModel.playSongWithQueue(song, playlistSongs) }
                                ) {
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
                                        color = CarthageTealAccent,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Interactive Reordering up/down movements controls
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val reordered = playlistSongs.toMutableList()
                                            // Swap elements
                                            val temp = reordered[index]
                                            reordered[index] = reordered[index - 1]
                                            reordered[index - 1] = temp
                                            viewModel.reorderPlaylist(currentSelectedId!!, reordered.map { it.id })
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Move Up",
                                        tint = if (index > 0) CarthageGold else CarthageMutedDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (index < playlistSongs.lastIndex) {
                                            val reordered = playlistSongs.toMutableList()
                                            // Swap elements
                                            val temp = reordered[index]
                                            reordered[index] = reordered[index + 1]
                                            reordered[index + 1] = temp
                                            viewModel.reorderPlaylist(currentSelectedId!!, reordered.map { it.id })
                                        }
                                    },
                                    enabled = index < playlistSongs.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Move Down",
                                        tint = if (index < playlistSongs.lastIndex) CarthageGold else CarthageMutedDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Delete from playlist
                                IconButton(
                                    onClick = { viewModel.removeSongFromPlaylist(currentSelectedId!!, song.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove",
                                        tint = Color.Red.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- CREATE PLAYLIST DIALOG ---
        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                containerColor = CarthageSurface,
                title = { Text("NEW PLAYLIST ARCHIVE", color = CarthageGold) },
                text = {
                    Column {
                        Text("Name your playlist scroll:", color = CarthageMuted, modifier = Modifier.padding(bottom = 8.dp))
                        OutlinedTextField(
                            value = playlistNameInput,
                            onValueChange = { playlistNameInput = it },
                            placeholder = { Text("e.g. Bronze Shore", color = CarthageMutedDark) },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth().testTag("playlist_name_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarthageTealAccent,
                                unfocusedBorderColor = CarthageMutedDark
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (playlistNameInput.isNotBlank()) {
                                viewModel.createPlaylist(playlistNameInput)
                            }
                            showCreateDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarthageGold)
                    ) {
                        Text("Forged", color = Color.Black)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) {
                        Text("ABANDON", color = CarthageMuted)
                    }
                }
            )
        }

        // --- RENAME PLAYLIST DIALOG ---
        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                containerColor = CarthageSurface,
                title = { Text("RE-ETCH SCROLL TITLE", color = CarthageGold) },
                text = {
                    OutlinedTextField(
                        value = playlistNameInput,
                        onValueChange = { playlistNameInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White),
                        modifier = Modifier.fillMaxWidth().testTag("playlist_rename_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CarthageTealAccent,
                            unfocusedBorderColor = CarthageMutedDark
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (playlistNameInput.isNotBlank()) {
                                viewModel.renamePlaylist(targetRenamePlaylistId, playlistNameInput)
                            }
                            showRenameDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarthageGold)
                    ) {
                        Text("Rename", color = Color.Black)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text("BACK", color = CarthageMuted)
                    }
                }
            )
        }
    }
}

@Composable
fun PlaylistItemRow(
    playlist: PlaylistEntity,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = CarthageSurface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Placeholder 2x2 grid design for dashboard rows
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(CarthageTealPrimary))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(CarthageTealAccent))
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(CarthageGold))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(CarthageMutedDark))
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name.uppercase(),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Archive Disk",
                    color = CarthageMuted,
                    fontSize = 11.sp
                )
            }

            // Quick actions
            IconButton(onClick = onRename) {
                Icon(Icons.Default.Edit, contentDescription = "Rename", tint = CarthageTealAccent, modifier = Modifier.size(18.dp))
            }
            
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha=0.7f), modifier = Modifier.size(18.dp))
            }
        }
    }
}
