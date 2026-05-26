package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Song
import com.example.player.PlaybackRepeatMode
import com.example.ui.theme.*
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberAlbumArt(song: Song?, context: Context): Bitmap? {
    var bitmap by remember(song) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(song) {
        if (song != null) {
            withContext(Dispatchers.IO) {
                try {
                    val retriever = MediaMetadataRetriever()
                    if (song.uriString.startsWith("content://")) {
                        retriever.setDataSource(context, Uri.parse(song.uriString))
                    } else if (song.path.isNotEmpty() && !song.path.startsWith("demo_path")) {
                        retriever.setDataSource(song.path)
                    }
                    val artBytes = retriever.embeddedPicture
                    retriever.release()
                    if (artBytes != null) {
                        bitmap = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                    } else {
                        bitmap = null
                    }
                } catch (e: Exception) {
                    bitmap = null
                }
            }
        } else {
            bitmap = null
        }
    }
    return bitmap
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToQueue: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val position by viewModel.playbackPosition.collectAsState()
    val duration by viewModel.playbackDuration.collectAsState()
    val isShuffle by viewModel.isShuffleEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val volume by viewModel.volume.collectAsState()
    val vizMode by viewModel.visualizerMode.collectAsState()
    val amplitudes by viewModel.visualizerAmplitudes.collectAsState()
    val currentSongLyrics by viewModel.currentSongLyrics.collectAsState()
    var showLyricsSheet by remember { mutableStateOf(false) }

    // Dynamic player configuration states
    val playerTheme by viewModel.playerTheme.collectAsState()
    val playerBackground by viewModel.playerBackground.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()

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

    // Shadowing style colors within the local composable scope for dynamic styling
    val CarthageGold = themeGold
    val CarthageTealAccent = themeAccent

    val albumArtBitmap = rememberAlbumArt(currentSong, context)

    // Animated spin rotation
    var accumulatedRotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            val startTime = System.currentTimeMillis()
            while (isPlaying) {
                delay(16)
                accumulatedRotation = (accumulatedRotation + 0.45f) % 360f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarthageBackground)
    ) {
        // 1. Beautiful high-end abstract black & gold background image
        when (playerBackground) {
            "Solid Onyx" -> {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070708)))
            }
            "Cosmic Nebula" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0F051D), Color(0xFF03010C))
                            )
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFF8E24AA).copy(alpha = 0.25f), radius = size.width * 0.7f, center = Offset(size.width * 0.2f, size.height * 0.2f))
                    drawCircle(Color(0xFF3949AB).copy(alpha = 0.2f), radius = size.width * 0.5f, center = Offset(size.width * 0.8f, size.height * 0.6f))
                }
            }
            "Teal Matrix" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF02171E), Color(0xFF000508))
                            )
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFF006064).copy(alpha = 0.28f), radius = size.width * 0.65f, center = Offset(size.width * 0.5f, size.height * 0.3f))
                }
            }
            "Sunset Wave" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF2E081E), Color(0xFF05010B))
                            )
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFFD81B60).copy(alpha = 0.22f), radius = size.width * 0.7f, center = Offset(size.width * 0.5f, size.height * 0.2f))
                    drawCircle(Color(0xFFFFB300).copy(alpha = 0.12f), radius = size.width * 0.4f, center = Offset(size.width * 0.1f, size.height * 0.8f))
                }
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_aesthetic_bg),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // Subtle ambient mesh overlay glow representing music energy
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val currentVol = volume

            // Subtle gold ambient spot
            drawCircle(
                color = themeAccent.copy(alpha = 0.12f * currentVol),
                radius = w * 0.75f,
                center = Offset(w * 0.5f, h * 0.2f)
            )

            if (isPlaying) {
                drawCircle(
                    color = themeAccent.copy(alpha = 0.04f * currentVol),
                    radius = w * 0.6f,
                    center = Offset(w * 0.8f, h * 0.4f)
                )
            }
        }

        // Main content column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            
            // Header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.size(48.dp))

                Text(
                    text = "CARTHAGIC DISK",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = themeGold,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                )

                // Navigation to Playing Queue (replaces static crossfade text / lyrics button)
                IconButton(
                    onClick = onNavigateToQueue,
                    modifier = Modifier.testTag("navigate_to_queue_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.QueueMusic,
                        contentDescription = "Queue",
                        tint = CarthageGold,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // 2. HERO COMPONENT: Rotating Album Art Vinyl Record (Improved details with inner grooves and embedded album art bitmap!)
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Glow disk ring backdrop
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    CarthageSurfaceVariant.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // SVG-style grooved vinyl disk drawn on Canvas
                    Box(
                        modifier = Modifier
                            .size(236.dp)
                            .rotate(accumulatedRotation)
                            .clip(CircleShape)
                            .background(Color(0xFF070709)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 1.dp.toPx()
                            
                            // Concentric record grooves
                            for (i in 1..8) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.06f * (i % 2 + 1)),
                                    radius = size.width / 2.2f - (i * 10.dp.toPx()),
                                    style = Stroke(width = strokeWidth)
                                )
                            }

                            // Royal highlight ray navigational vectors
                            val vectors = 8
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val innerR = size.width / 3.4f
                            val outerR = size.width / 2.15f
                            for (j in 0 until vectors) {
                                val angle = (j * (360f / vectors)) * (Math.PI / 180f)
                                drawLine(
                                    color = CarthageGold.copy(alpha = 0.08f),
                                    start = Offset((center.x + innerR * cos(angle)).toFloat(), (center.y + innerR * sin(angle)).toFloat()),
                                    end = Offset((center.x + outerR * cos(angle)).toFloat(), (center.y + outerR * sin(angle)).toFloat()),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }

                        // Center Album Art (Renders custom extracted MP3 image if found, else a beautiful classical golden template placeholder!)
                        Box(
                            modifier = Modifier
                                .size(108.dp)
                                .clip(CircleShape)
                                .background(CarthageSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (albumArtBitmap != null) {
                                Image(
                                    bitmap = albumArtBitmap.asImageBitmap(),
                                    contentDescription = "Album Art",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                // Premium classical golden music icon placeholder
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(CarthageTealPrimary, CarthageSurface)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = CarthageGold,
                                        modifier = Modifier.size(50.dp)
                                    )
                                }
                            }
                            
                            // Center brass spindle peg
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black)
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(CarthageGold)
                                )
                            }
                        }
                    }
                }
            }

            // 3. SONG DETAILS (Cinzel Title, Artist, Album)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = currentSong?.displayTitle ?: "Select Sound Track",
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = CarthageGold,
                        textAlign = TextAlign.Center,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().testTag("song_title_text")
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = currentSong?.displayArtist ?: "Library Search Active",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = CarthageTealAccent,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp,
                        fontSize = 15.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("song_artist_text")
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = currentSong?.displayAlbum ?: "No Disk Loaded",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = CarthageMuted,
                        fontSize = 13.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. CHOSEN VISUALIZER CANVAS (Synced with music level and expanded to 6 modes!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clickable { viewModel.cycleVisualizerMode() }
                    .testTag("visualizer_canvas_container"),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying || amplitudes.any { it > 0.05f }) {
                    Canvas(modifier = Modifier.fillMaxSize().testTag("visualizer_canvas")) {
                        val w = size.width
                        val h = size.height
                        
                        when (vizMode) {
                            0 -> { // Bar Equalizer
                                val barCount = amplitudes.size
                                val gap = 6.dp.toPx()
                                val totalGaps = gap * (barCount - 1)
                                val barW = (w - totalGaps) / barCount
                                for (i in 0 until barCount) {
                                    val amp = amplitudes[i]
                                    val barH = h * amp * 0.95f
                                    val startX = i * (barW + gap)
                                    val startY = h - barH
                                    drawRoundRect(
                                        color = if (i % 2 == 0) CarthageTealAccent else CarthageGold,
                                        topLeft = Offset(startX, startY),
                                        size = Size(barW, barH),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                                    )
                                }
                            }
                            1 -> { // Circular/Radial pulses
                                val center = Offset(w / 2f, h / 2f)
                                val radius = 22.dp.toPx()
                                drawCircle(
                                    color = CarthageTealPrimary.copy(alpha = 0.35f),
                                    radius = radius,
                                    center = center,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                amplitudes.forEachIndexed { i, amp ->
                                    val angle = (i * (360f / amplitudes.size)) * (Math.PI / 180f)
                                    val extRad = radius + (amp * 18.dp.toPx())
                                    val startX = (center.x + radius * cos(angle)).toFloat()
                                    val startY = (center.y + radius * sin(angle)).toFloat()
                                    val endX = (center.x + extRad * cos(angle)).toFloat()
                                    val endY = (center.y + extRad * sin(angle)).toFloat()
                                    drawLine(
                                        color = CarthageTealAccent,
                                        start = Offset(startX, startY),
                                        end = Offset(endX, endY),
                                        strokeWidth = 3.dp.toPx()
                                    )
                                }
                            }
                            2 -> { // Waveform Line
                                val pointsCount = amplitudes.size
                                val stepX = w / (pointsCount - 1)
                                for (i in 0 until pointsCount - 1) {
                                    val startY = (h / 2f) + (amplitudes[i] - 0.5f) * h * 0.85f
                                    val endY = (h / 2f) + (amplitudes[i+1] - 0.5f) * h * 0.85f
                                    drawLine(
                                        color = CarthageGold,
                                        start = Offset(i * stepX, startY),
                                        end = Offset((i + 1) * stepX, endY),
                                        strokeWidth = 3.dp.toPx()
                                    )
                                }
                            }
                            3 -> { // Particle Lava Lamp
                                amplitudes.forEachIndexed { i, amp ->
                                    val posX = (w / amplitudes.size) * i.toFloat() + (amp * 16f)
                                    val posY = h * (1f - amp)
                                    val radius = (4.dp + (8.dp * amp)).toPx()
                                    drawCircle(
                                        color = CarthageTealAccent.copy(alpha = 0.75f),
                                        radius = radius,
                                        center = Offset(posX, posY)
                                    )
                                }
                            }
                            4 -> { // Glow Rings / Golden Flare
                                val center = Offset(w / 2f, h / 2f)
                                val maxRadius = h / 1.8f
                                val ringCount = 4
                                for (r in 1..ringCount) {
                                    val amp = amplitudes.getOrElse(r * 2) { 0.2f }
                                    val ringRadius = (r.toFloat() / ringCount) * maxRadius * (0.55f + 0.45f * amp)
                                    drawCircle(
                                        color = CarthageGold.copy(alpha = (0.55f / r) * amp),
                                        radius = ringRadius,
                                        center = center,
                                        style = Stroke(width = (2.dp.toPx() * amp).coerceAtLeast(1f))
                                    )
                                }
                            }
                            5 -> { // Golden Weekly Frequency Grid
                                val rows = 3
                                val cols = 5
                                val cellW = w / cols.toFloat()
                                val cellH = h / rows.toFloat()
                                for (row in 0 until rows) {
                                    for (col in 0 until cols) {
                                        val index = (row * cols + col) % amplitudes.size
                                        val level = amplitudes.getOrElse(index) { 0.1f }
                                        val x = col * cellW + cellW / 2f
                                        val y = row * cellH + cellH / 2f
                                        val scale = level * 14.dp.toPx()
                                        drawCircle(
                                            color = if ((row + col) % 2 == 0) CarthageTealAccent.copy(alpha = level) else CarthageGold.copy(alpha = level * 0.8f),
                                            radius = scale.coerceAtLeast(2.dp.toPx()),
                                            center = Offset(x, y)
                                        )
                                    }
                                }
                            }
                            6 -> { // Pulse Aura / Nebula Wave
                                val center = Offset(w / 2f, h / 2f)
                                val avgAmp = amplitudes.average().toFloat().coerceIn(0f, 1f)
                                val baseRadius = 15.dp.toPx()
                                val auraRadius = baseRadius + avgAmp * 35.dp.toPx()
                                
                                drawCircle(
                                    color = CarthageTealPrimary.copy(alpha = 0.15f * avgAmp),
                                    radius = auraRadius * 1.5f,
                                    center = center
                                )
                                drawCircle(
                                    color = CarthageTealAccent.copy(alpha = 0.4f * avgAmp),
                                    radius = auraRadius,
                                    center = center,
                                    style = Stroke(width = 4.dp.toPx() * (0.3f + avgAmp))
                                )
                                for (i in 0 until amplitudes.size) {
                                    val amp = amplitudes[i]
                                    val angle = (i * (360f / amplitudes.size) + (avgAmp * 45f)) * (Math.PI / 180f)
                                    val orbitalRadius = auraRadius + (amp * 25.dp.toPx())
                                    val starX = (center.x + orbitalRadius * cos(angle)).toFloat()
                                    val starY = (center.y + orbitalRadius * sin(angle)).toFloat()
                                    drawCircle(
                                        color = CarthageGold.copy(alpha = 0.5f + 0.5f * amp),
                                        radius = (2.dp + 4.dp * amp).toPx(),
                                        center = Offset(starX, starY)
                                    )
                                }
                            }
                            7 -> { // Starfield / Tunnel Horizon
                                val center = Offset(w / 2f, h / 2f)
                                val avgAmp = amplitudes.average().toFloat().coerceIn(0f, 1f)
                                amplitudes.forEachIndexed { i, amp ->
                                    val angle = (i * (360f / amplitudes.size)) * (Math.PI / 180f)
                                    val startRadius = 5.dp.toPx() + (avgAmp * 15f)
                                    val maxLen = h / 2f
                                    val endRadius = startRadius + (amp * maxLen * 0.85f)
                                    
                                    val startX = (center.x + startRadius * cos(angle)).toFloat()
                                    val startY = (center.y + startRadius * sin(angle)).toFloat()
                                    val endX = (center.x + endRadius * cos(angle)).toFloat()
                                    val endY = (center.y + endRadius * sin(angle)).toFloat()
                                    
                                    drawLine(
                                        color = if (i % 2 == 0) CarthageGold.copy(alpha = amp) else CarthageTealAccent.copy(alpha = amp),
                                        start = Offset(startX, startY),
                                        end = Offset(endX, endY),
                                        strokeWidth = (2.dp.toPx() * (1f + amp))
                                    )
                                }
                            }
                            8 -> { // Symmetric Mandala / Kaleidoscope Matrix
                                val center = Offset(w / 2f, h / 2f)
                                val baseRadius = 10.dp.toPx()
                                amplitudes.forEachIndexed { i, amp ->
                                    val multiplier = 6
                                    for (m in 0 until multiplier) {
                                        val angle = ((i * (360f / amplitudes.size) + (m * (360f / multiplier))) * (Math.PI / 180f))
                                        val extRad1 = baseRadius + (amp * 20.dp.toPx())
                                        val extRad2 = extRad1 + (amp * 16.dp.toPx())
                                        
                                        val pt1X = (center.x + extRad1 * cos(angle)).toFloat()
                                        val pt1Y = (center.y + extRad1 * sin(angle)).toFloat()
                                        
                                        val pt2X = (center.x + extRad2 * cos(angle + 0.25)).toFloat()
                                        val pt2Y = (center.y + extRad2 * sin(angle + 0.25)).toFloat()
                                        
                                        drawLine(
                                            color = CarthageGold.copy(alpha = 0.5f + 0.5f * amp),
                                            start = Offset(pt1X, pt1Y),
                                            end = Offset(pt2X, pt2Y),
                                            strokeWidth = 2.dp.toPx()
                                        )
                                        drawCircle(
                                            color = CarthageTealAccent.copy(alpha = amp),
                                            radius = 2.dp.toPx() * (1f + amp),
                                            center = Offset(pt1X, pt1Y)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "READY • TAP TO CYCLE SPECTRA",
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 11.sp,
                            color = CarthageMuted,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 5. TIMELINE & SEEKBAR
            Column(modifier = Modifier.fillMaxWidth()) {
                val progress = if (duration > 0) position.toFloat() / duration else 0f
                Slider(
                    value = progress,
                    onValueChange = { scale ->
                        val target = (scale * duration).toLong()
                        viewModel.seekTo(target)
                    },
                    colors = SliderDefaults.colors(
                        activeTrackColor = CarthageTealAccent,
                        inactiveTrackColor = CarthageMutedDark,
                        thumbColor = CarthageGold
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("playback_seekbar")
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(position),
                        style = MaterialTheme.typography.bodyMedium.copy(color = CarthageMuted)
                    )
                    Text(
                        text = formatTime(duration),
                        style = MaterialTheme.typography.bodyMedium.copy(color = CarthageMuted)
                    )
                }
            }

            // 6. CONTROL BUFFERS (SHUFFLE, PREV, PLAY, NEXT, REPEAT) (Removed skip 10s backward/forward buttons as requested!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle Button
                IconButton(
                    onClick = { viewModel.toggleShuffle() },
                    modifier = Modifier.testTag("shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffle) CarthageTealAccent else CarthageMuted
                    )
                }

                // Previous Button
                IconButton(
                    onClick = { viewModel.playPrevious() },
                    modifier = Modifier.testTag("prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // PLAY/PAUSE Button (Glowing Gold Circle)
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(CarthageTealPrimary, CarthageGold)
                            )
                        )
                        .clickable { viewModel.togglePlayPause() }
                        .testTag("play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play Pause",
                        tint = Color.Black,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Next Button
                IconButton(
                    onClick = { viewModel.playNext() },
                    modifier = Modifier.testTag("next_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Repeat Modes
                IconButton(
                    onClick = { viewModel.cycleRepeatMode() },
                    modifier = Modifier.testTag("repeat_button")
                ) {
                    val icon = when (repeatMode) {
                        PlaybackRepeatMode.OFF -> Icons.Default.Repeat
                        PlaybackRepeatMode.REPEAT_ONE -> Icons.Default.RepeatOne
                        PlaybackRepeatMode.REPEAT_ALL -> Icons.Default.Repeat
                    }
                    val color = when (repeatMode) {
                        PlaybackRepeatMode.OFF -> CarthageMuted
                        else -> CarthageTealAccent
                    }
                    Icon(imageVector = icon, contentDescription = "Repeat", tint = color)
                }
            }

            // 7. VOLUME SLIDER + HEART (Removed lyrics elements completely!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Heart/Favorite Button
                IconButton(
                    onClick = { currentSong?.let { viewModel.toggleFavorite(it.id) } },
                    modifier = Modifier.testTag("favorite_button")
                ) {
                    val isFav = currentSong?.isFavorite ?: false
                    Icon(
                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) CarthageGold else CarthageMuted
                    )
                }

                // Interactive horizontal volume bar 
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeDown,
                        contentDescription = null,
                        tint = CarthageMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Slider(
                        value = volume,
                        onValueChange = { viewModel.setVolume(it) },
                        colors = SliderDefaults.colors(
                            activeTrackColor = CarthageTealAccent,
                            inactiveTrackColor = CarthageMutedDark,
                            thumbColor = CarthageTealAccent
                        ),
                        modifier = Modifier.weight(1f).testTag("volume_slider")
                    )
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = CarthageMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Dedicated customizable lyrics sheet button 
                IconButton(
                    onClick = { showLyricsSheet = true },
                    modifier = Modifier.testTag("lyrics_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lyrics,
                        contentDescription = "Show Lyrics",
                        tint = if (currentSongLyrics.isNullOrBlank()) CarthageMuted else CarthageTealAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 8. LUXURY LYRICS OVERLAY (CUSTOMIZABLE VIA ROOM)
        AnimatedVisibility(
            visible = showLyricsSheet,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.fillMaxSize()
        ) {
            var isEditing by remember { mutableStateOf(false) }
            var editedText by remember { mutableStateOf("") }
            
            LaunchedEffect(currentSongLyrics) {
                editedText = currentSongLyrics ?: ""
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.95f))
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showLyricsSheet = false },
                            modifier = Modifier.testTag("lyrics_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = CarthageGold
                            )
                        }
                        
                        Text(
                            text = "MEDITERRANEAN VERSE",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = CarthageGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        )

                        IconButton(
                            onClick = { 
                                if (isEditing) {
                                    currentSong?.let { viewModel.editLyrics(it.id, editedText) }
                                    isEditing = false
                                } else {
                                    editedText = currentSongLyrics ?: ""
                                    isEditing = true
                                }
                            },
                            modifier = Modifier.testTag("lyrics_edit_save_button")
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Default.Save else Icons.Default.Edit,
                                contentDescription = if (isEditing) "Save" else "Edit",
                                tint = CarthageTealAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = currentSong?.title ?: "No Song Selected",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = currentSong?.artist ?: "Unknown Artist",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = CarthageMuted,
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (isEditing) {
                        OutlinedTextField(
                            value = editedText,
                            onValueChange = { editedText = it },
                            placeholder = { Text("Write Carthage anthems, poems or translation verses here...", color = CarthageMuted) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("lyrics_edit_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CarthageTealAccent,
                                unfocusedBorderColor = CarthageMutedDark,
                                cursorColor = CarthageGold
                            ),
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (currentSongLyrics.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(48.dp))
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = CarthageMuted,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "NO LYRICS INDEXED",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = CarthageMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Tap the Edit Icon above to save the classical lyrics / Carthage poetry or translations.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = CarthageMutedDark,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            } else {
                                Text(
                                    text = currentSongLyrics ?: "",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = Color.White.copy(alpha = 0.95f),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 18.sp,
                                        lineHeight = 32.sp,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier.padding(bottom = 32.dp).testTag("lyrics_content")
                                )
                            }
                        }
                    }
                }
            }
        }


    }
}

// Format duration helper (milliseconds -> mm:ss)
fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val sec = (ms / 1000) % 60
    val min = (ms / 1000) / 60
    return String.format("%d:%02d", min, sec)
}
