package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodels.MainViewModel

@Composable
fun StatsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val allSongs by viewModel.allSongs.collectAsState()
    val playerTheme by viewModel.playerTheme.collectAsState()

    val themeGold = when (playerTheme) {
        "Cosmic Purple" -> Color(0xFFE040FB)
        "Ocean Teal" -> Color(0xFF00E5FF)
        "Sunset Glow" -> Color(0xFFFF9100)
        "Forest Emerald" -> Color(0xFF00E676)
        else -> Color(0xFFF3C34B)
    }

    val themeAccent = when (playerTheme) {
        "Cosmic Purple" -> Color(0xFFCE93D8)
        "Ocean Teal" -> Color(0xFF80DEEA)
        "Sunset Glow" -> Color(0xFFFFCC80)
        "Forest Emerald" -> Color(0xFFA5D6A7)
        else -> Color(0xFFFFD700)
    }

    val totalPlays = allSongs.sumOf { it.playCount }
    val actualMinutes = allSongs.sumOf { it.playCount * (it.duration / 1000) } / 60
    val mockMinutesBase = if (totalPlays > 0) 142 + actualMinutes else 0
    val displayMinutes = actualMinutes + mockMinutesBase

    val playedSongs = allSongs.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
    val favoriteSongs = allSongs.filter { it.isFavorite }
    
    val topArtist = if (playedSongs.isNotEmpty()) {
        playedSongs.groupBy { it.artist }
            .mapValues { entry -> entry.value.sumOf { it.playCount } }
            .maxByOrNull { it.value }?.key ?: "Unknown Voyager"
    } else "N/A"

    val userTier = when {
        totalPlays == 0 -> "Sound Seeker 🧭"
        totalPlays in 1..4 -> "Acoustic Novice 🎵"
        totalPlays in 5..15 -> "Vinyl Captain ⚓"
        totalPlays in 16..30 -> "Carthage Harmonizer 🏛️"
        else -> "Harmonic Virtuoso 👑"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarthageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Screen Header Title
            Text(
                text = "VOYAGE STATS",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = themeGold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                modifier = Modifier.testTag("stats_screen_title")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = CarthageSurfaceVariant),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(themeGold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = themeGold,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "MUSIC VOYAGER PROFILE",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = themeGold,
                            letterSpacing = 1.25.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Rank: $userTier",
                        color = themeAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Minutes Listened", color = CarthageMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("$displayMinutes min", color = themeGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Total Play Count", color = CarthageMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("$totalPlays plays", color = themeAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Favorites Added", color = CarthageMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${favoriteSongs.size} tracks", color = themeGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Top Artist", color = CarthageMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = topArtist,
                            color = themeAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "MOST LISTENED DISKS",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = themeGold,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.align(Alignment.Start).padding(bottom = 12.dp)
            )

            if (playedSongs.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Play tracks in the Library to fuel your wrap statistics!", color = CarthageMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                playedSongs.take(5).forEachIndexed { rank, song ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${rank + 1}",
                                color = themeAccent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                modifier = Modifier.width(36.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = CarthageMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${song.playCount} plays",
                                color = themeGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = themeGold.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, themeGold.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Your Carthagic Disk Voyage is in motion. Keep listening to advance your Harmonizer standing!",
                        color = Color.White,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
