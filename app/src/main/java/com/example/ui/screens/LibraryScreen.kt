package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Song
import com.example.ui.screens.formatTime
import com.example.ui.theme.*
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.SongSortOrder
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val songs by viewModel.filteredSongs.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    
    val recentlyAdded by viewModel.recentlyAdded.collectAsState()
    val lastPlayed by viewModel.lastPlayed.collectAsState()
    
    val sortOrder by viewModel.sortOrder.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Songs", "Albums", "Artists", "Genres", "Folders")

    // Context menu song holders
    var currentSelectedSongContext by remember { mutableStateOf<Song?>(null) }
    var showContextMenu by remember { mutableStateOf(false) }
    var showPlaylistSelectorDialog by remember { mutableStateOf(false) }
    var showTagEditorDialog by remember { mutableStateOf(false) }

    // Tag Editor states
    var tagTitleInput by remember { mutableStateOf("") }
    var tagArtistInput by remember { mutableStateOf("") }
    var tagAlbumInput by remember { mutableStateOf("") }
    var tagGenreInput by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarthageBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Search Input Block
            TextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search Carthage Chronicles...", color = CarthageMuted) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("library_search_field"),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CarthageSurface,
                    unfocusedContainerColor = CarthageSurface,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = CarthageTealAccent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CarthageMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = CarthageMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Dynamic Navigation tab headers
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = CarthageBackground,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (activeTab == idx) MaterialTheme.colorScheme.secondary else CarthageMuted
                            )
                        },
                        modifier = Modifier.testTag("lib_tab_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // TAB VIEWER
            when (activeTab) {
                0 -> { // SONGS VIEW WITH CAROUSELS AND SORTING
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        // RECENTLY ADDED SECTION (Only if songs are present)
                        if (recentlyAdded.isNotEmpty() && searchQuery.isBlank()) {
                            item {
                                Text(
                                    text = "RECENTLY ANCHORED",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = CarthageGold,
                                        letterSpacing = 1.sp
                                    ),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                ) {
                                    items(recentlyAdded) { song ->
                                        MiniSongCard(
                                            song = song,
                                            onClick = { viewModel.playSongWithQueue(song, recentlyAdded) }
                                        )
                                    }
                                }
                            }
                        }

                        // LAST PLAYED SECTION (Only if present)
                        if (lastPlayed.isNotEmpty() && searchQuery.isBlank()) {
                            item {
                                Text(
                                    text = "LAST VOYAGED",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = CarthageTealAccent,
                                        letterSpacing = 1.sp
                                    ),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                ) {
                                    items(lastPlayed) { song ->
                                        MiniSongCard(
                                            song = song,
                                            onClick = { viewModel.playSongWithQueue(song, lastPlayed) }
                                        )
                                    }
                                }
                            }
                        }

                        // MAIN SORT PANEL & HEADER
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ALL SCROLLS (${songs.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
                                )
                                
                                // Sorting selector dropdown menu triggers
                                var showSortingMenu by remember { mutableStateOf(false) }
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CarthageSurface)
                                            .clickable { showSortingMenu = true }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Sort,
                                            contentDescription = null,
                                            tint = CarthageGold,
                                            modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                        )
                                        Text(
                                            text = sortOrder.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = CarthageMuted,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                    
                                    DropdownMenu(
                                        expanded = showSortingMenu,
                                        onDismissRequest = { showSortingMenu = false },
                                        containerColor = CarthageSurface
                                    ) {
                                        SongSortOrder.values().forEach { order ->
                                            DropdownMenuItem(
                                                text = { Text(order.name, color = Color.White) },
                                                onClick = {
                                                    viewModel.setSortOrder(order)
                                                    showSortingMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (songs.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No melodies found matching search query.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = CarthageMuted),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            items(songs) { song ->
                                SongRowItem(
                                    song = song,
                                    onPlay = { viewModel.playSongWithQueue(song, songs) },
                                    onLongPress = {
                                        currentSelectedSongContext = song
                                        tagTitleInput = song.title
                                        tagArtistInput = song.artist
                                        tagAlbumInput = song.album
                                        tagGenreInput = song.genre ?: ""
                                        showContextMenu = true
                                    }
                                )
                            }
                        }
                    }
                }
                
                1 -> { // ALBUMS MOSAIC TILE GRID
                    val albumGroups = songs.groupBy { it.album }
                    if (albumGroups.isEmpty()) {
                        EmptyPlaceholder("No albums compiled.")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(albumGroups.keys.toList()) { albumName ->
                                val albumSongs = albumGroups[albumName] ?: emptyList()
                                MosaicGridCard(
                                    title = albumName,
                                    subtitle = "${albumSongs.size} tracks",
                                    onPlay = { viewModel.playSongWithQueue(albumSongs.first(), albumSongs) }
                                )
                            }
                        }
                    }
                }

                2 -> { // ARTISTS MOSAIC GRID
                    val artistGroups = songs.groupBy { it.artist }
                    if (artistGroups.isEmpty()) {
                        EmptyPlaceholder("No navigators tracked.")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(artistGroups.keys.toList()) { artistName ->
                                val artistSongs = artistGroups[artistName] ?: emptyList()
                                MosaicGridCard(
                                    title = artistName,
                                    subtitle = "${artistSongs.size} tracks",
                                    onPlay = { viewModel.playSongWithQueue(artistSongs.first(), artistSongs) }
                                )
                            }
                        }
                    }
                }

                3 -> { // GENRES STYLED CARD LIST
                    val genreGroups = songs.groupBy { it.genre ?: "Ancient Style" }
                    if (genreGroups.isEmpty()) {
                        EmptyPlaceholder("No genre seals indexed.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(genreGroups.keys.toList()) { genreName ->
                                val genreSongs = genreGroups[genreName] ?: emptyList()
                                GenreStyledItem(
                                    genre = genreName,
                                    trackCount = genreSongs.size,
                                    onPlay = { viewModel.playSongWithQueue(genreSongs.first(), genreSongs) }
                                )
                            }
                        }
                    }
                }

                4 -> { // FILES / FOLDERS PATH BROWSER
                    // Aggregate folders from track file paths
                    val folderGroups = songs.groupBy { 
                        try {
                            val f = File(it.path)
                            f.parentFile?.name ?: "Root"
                        } catch (e: Exception) {
                            "Ancient Storage"
                        }
                    }
                    if (folderGroups.isEmpty()) {
                        EmptyPlaceholder("No directories scanned.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(folderGroups.keys.toList()) { folderName ->
                                val folderSongs = folderGroups[folderName] ?: emptyList()
                                FolderRowCard(
                                    name = folderName,
                                    songCount = folderSongs.size,
                                    onPlay = { viewModel.playSongWithQueue(folderSongs.first(), folderSongs) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- CONTEXT MENUS & DIALOGS ---
        if (showContextMenu && currentSelectedSongContext != null) {
            val song = currentSelectedSongContext!!
            AlertDialog(
                onDismissRequest = { showContextMenu = false },
                containerColor = CarthageSurface,
                title = { 
                    Text(
                        text = song.title.uppercase(),
                        color = CarthageGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    ) 
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = {
                                viewModel.playSongWithQueue(song, songs)
                                showContextMenu = false
                            },
                            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CarthageTealAccent, modifier = Modifier.padding(end = 8.dp))
                            Text("Play Melody Now", color = Color.White, modifier = Modifier.weight(1f))
                        }
                        
                        TextButton(
                            onClick = {
                                viewModel.addSongToQueue(song)
                                showContextMenu = false
                            },
                            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
                        ) {
                            Icon(Icons.Default.QueuePlayNext, contentDescription = null, tint = CarthageTealAccent, modifier = Modifier.padding(end = 8.dp))
                            Text("Add to End of Queue", color = Color.White, modifier = Modifier.weight(1f))
                        }

                        TextButton(
                            onClick = {
                                showContextMenu = false
                                showPlaylistSelectorDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
                        ) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = CarthageTealAccent, modifier = Modifier.padding(end = 8.dp))
                            Text("Cast Into Playlist", color = Color.White, modifier = Modifier.weight(1f))
                        }

                        TextButton(
                            onClick = {
                                showContextMenu = false
                                showTagEditorDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = CarthageTealAccent, modifier = Modifier.padding(end = 8.dp))
                            Text("Edit Sacred Tags", color = Color.White, modifier = Modifier.weight(1f))
                        }

                        TextButton(
                            onClick = {
                                viewModel.deleteSongCompletely(song.id)
                                showContextMenu = false
                            },
                            modifier = Modifier.fillMaxWidth().align(Alignment.Start)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.padding(end = 8.dp))
                            Text("Purge Song From Scroll", color = Color.Red, modifier = Modifier.weight(1f))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showContextMenu = false }) {
                        Text("CLOSE", color = CarthageMuted)
                    }
                }
            )
        }

        // --- PLAYLIST SELECTION PORTAL ---
        if (showPlaylistSelectorDialog && currentSelectedSongContext != null) {
            val song = currentSelectedSongContext!!
            AlertDialog(
                onDismissRequest = { showPlaylistSelectorDialog = false },
                containerColor = CarthageSurface,
                title = { Text("CHOOSE PLAYLIST ARCHIVE", color = CarthageGold) },
                text = {
                    Box(modifier = Modifier.height(200.dp).fillMaxWidth()) {
                        if (playlists.isEmpty()) {
                            Text("No existing playlists found in archive.", color = CarthageMuted)
                        } else {
                            LazyColumn {
                                items(playlists) { playlist ->
                                    TextButton(
                                        onClick = {
                                            viewModel.addSongToPlaylist(playlist.id, song.id)
                                            showPlaylistSelectorDialog = false
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Album, contentDescription = null, tint = CarthageGold, modifier = Modifier.padding(end = 8.dp))
                                        Text(playlist.name, color = Color.White, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPlaylistSelectorDialog = false }) {
                        Text("CANCEL", color = CarthageMuted)
                    }
                }
            )
        }

        // --- OVERRIDING TAG VALUE EDITOR ---
        if (showTagEditorDialog && currentSelectedSongContext != null) {
            val song = currentSelectedSongContext!!
            AlertDialog(
                onDismissRequest = { showTagEditorDialog = false },
                containerColor = CarthageSurface,
                title = { Text("RE-ETCH SCROLL TAGS", color = CarthageGold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = tagTitleInput,
                            onValueChange = { tagTitleInput = it },
                            label = { Text("Title", color = CarthageTealAccent) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth().testTag("tag_edit_title"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarthageGold,
                                unfocusedBorderColor = CarthageMutedDark
                            )
                        )
                        OutlinedTextField(
                            value = tagArtistInput,
                            onValueChange = { tagArtistInput = it },
                            label = { Text("Artist", color = CarthageTealAccent) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth().testTag("tag_edit_artist"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarthageGold,
                                unfocusedBorderColor = CarthageMutedDark
                            )
                        )
                        OutlinedTextField(
                            value = tagAlbumInput,
                            onValueChange = { tagAlbumInput = it },
                            label = { Text("Album", color = CarthageTealAccent) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarthageGold,
                                unfocusedBorderColor = CarthageMutedDark
                            )
                        )
                        OutlinedTextField(
                            value = tagGenreInput,
                            onValueChange = { tagGenreInput = it },
                            label = { Text("Genre", color = CarthageTealAccent) },
                            textStyle = TextStyle(color = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CarthageGold,
                                unfocusedBorderColor = CarthageMutedDark
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateSongTags(
                                song.id,
                                tagTitleInput,
                                tagArtistInput,
                                tagAlbumInput,
                                tagGenreInput
                            )
                            showTagEditorDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarthageGold)
                    ) {
                        Text("Etch Override", color = Color.Black)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteSongTagsOverride(song.id)
                            showTagEditorDialog = false
                        }
                    ) {
                        Text("Reset Factory", color = Color.Red)
                    }
                }
            )
        }
    }
}

// Subcomponents

@Composable
fun rememberLibraryAlbumArt(song: Song, context: android.content.Context): android.graphics.Bitmap? {
    var bitmap by remember(song) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(song) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val retriever = android.media.MediaMetadataRetriever()
                if (song.uriString.startsWith("content://")) {
                    retriever.setDataSource(context, android.net.Uri.parse(song.uriString))
                } else if (song.path.isNotEmpty() && !song.path.startsWith("demo_path")) {
                    retriever.setDataSource(song.path)
                }
                val artBytes = retriever.embeddedPicture
                retriever.release()
                if (artBytes != null) {
                    bitmap = android.graphics.BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                } else {
                    bitmap = null
                }
            } catch (e: Exception) {
                bitmap = null
            }
        }
    }
    return bitmap
}

@Composable
fun MiniSongCard(song: Song, onClick: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val artBitmap = rememberLibraryAlbumArt(song = song, context = context)

    Card(
        modifier = Modifier
            .width(128.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = CarthageSurface)
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(CarthageTealPrimary, CarthageBackground)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (artBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = artBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = CarthageGold, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = song.displayTitle,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.displayArtist,
                color = CarthageTealAccent,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRowItem(
    song: Song,
    onPlay: () -> Unit,
    onLongPress: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val artBitmap = rememberLibraryAlbumArt(song = song, context = context)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onPlay,
                onLongClick = onLongPress
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(CarthageSurface),
            contentAlignment = Alignment.Center
        ) {
            if (artBitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = artBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = CarthageTealAccent, modifier = Modifier.size(20.dp))
            }
        }
        
        Spacer(modifier = Modifier.width(14.dp))
        
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.displayTitle,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.displayArtist,
                color = CarthageMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        
        Text(
            text = formatTime(song.duration),
            color = CarthageMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
fun MosaicGridCard(title: String, subtitle: String, onPlay: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() },
        colors = CardDefaults.cardColors(containerColor = CarthageSurface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CarthageTealAccent.copy(alpha = 0.3f), Color.Transparent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Album, contentDescription = null, tint = CarthageGold, modifier = Modifier.size(42.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = CarthageTealAccent,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun GenreStyledItem(genre: String, trackCount: Int, onPlay: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() },
        colors = CardDefaults.cardColors(containerColor = CarthageSurface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Grain, contentDescription = null, tint = CarthageGold, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(genre, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("$trackCount Tracks", color = CarthageMuted, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CarthageMuted)
        }
    }
}

@Composable
fun FolderRowCard(name: String, songCount: Int, onPlay: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() },
        colors = CardDefaults.cardColors(containerColor = CarthageSurface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Folder, contentDescription = null, tint = CarthageTealAccent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("$songCount songs", color = CarthageMuted, fontSize = 11.sp)
            }
            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = CarthageGold)
        }
    }
}

@Composable
fun EmptyPlaceholder(msg: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Hearing, contentDescription = null, tint = CarthageMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(msg, color = CarthageMuted, fontSize = 14.sp)
        }
    }
}
