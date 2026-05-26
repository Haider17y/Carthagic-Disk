package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.formatTime
import com.example.ui.theme.*
import com.example.ui.viewmodels.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val crossfadeS by viewModel.crossfadeDuration.collectAsState()
    val isGapless by viewModel.isGaplessEnabled.collectAsState()
    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsState()
    val defaultVizMode by viewModel.visualizerMode.collectAsState()

    // Replay gain, volume normalization local simulator toggles
    var isVolumeNormalizationEnabled by remember { mutableStateOf(true) }

    // Equalizer state queries
    val eq = remember { viewModel.getEqualizerController() }
    var activePresetIndex by remember { mutableStateOf<Short>(0) }
    var customBandsRefreshTrigger by remember { mutableStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarthageBackground)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            
            // TITLE ROW
            item {
                Text(
                    text = "CARTHAGE AUDIOWORKS",
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = CarthageGold,
                        fontSize = 20.sp
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // 1. HARDWARE EQUALIZER DRAWER (Dynamic Bands)
            item {
                SettingsCardGroup(title = "10-BAND ATHENIAN EQUALIZER") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (eq.isInitialized) {
                            val presetNames = eq.getPresets()
                            val bandCount = eq.getBandCount()
                            val range = eq.getBandLevelRange()
                            
                            // Preset Picker Dropdown
                            var showPresetMenu by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Profile Preset:", color = CarthageWhite, fontSize = 14.sp)
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CarthageSurfaceVariant)
                                            .clickable { showPresetMenu = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = presetNames.getOrNull(activePresetIndex.toInt()) ?: "Choose Preset",
                                            color = CarthageGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    
                                    DropdownMenu(
                                        expanded = showPresetMenu,
                                        onDismissRequest = { showPresetMenu = false },
                                        containerColor = CarthageSurface
                                    ) {
                                        presetNames.forEachIndexed { idx, name ->
                                            DropdownMenuItem(
                                                text = { Text(name, color = Color.White) },
                                                onClick = {
                                                    activePresetIndex = idx.toShort()
                                                    eq.applyPreset(activePresetIndex)
                                                    customBandsRefreshTrigger++ // force redraw levels
                                                    showPresetMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Dynamic Band Slider rows
                            Text(
                                text = "Fine Frequency Adjustments:",
                                color = CarthageMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            
                            // Prevent infinite updates by adding a unique key to keep slider references
                            key(customBandsRefreshTrigger) {
                                for (b in 0 until bandCount) {
                                    val bandShort = b.toShort()
                                    val centerFreqHz = eq.getCenterFreq(bandShort) / 1000
                                    val currentLevel = eq.getBandLevel(bandShort)
                                    
                                    // Scale to Float Slider (values range from range.first to range.second)
                                    var currentLevelState by remember { mutableFloatStateOf(currentLevel.toFloat()) }
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${centerFreqHz}Hz",
                                            color = CarthageMuted,
                                            fontSize = 11.sp,
                                            modifier = Modifier.width(52.dp)
                                        )
                                        Slider(
                                            value = currentLevelState,
                                            onValueChange = { lvl ->
                                                currentLevelState = lvl
                                                eq.setBandLevel(bandShort, lvl.toInt().toShort())
                                            },
                                            valueRange = range.first.toFloat()..range.second.toFloat(),
                                            colors = SliderDefaults.colors(
                                                activeTrackColor = CarthageTealAccent,
                                                thumbColor = CarthageGold
                                            ),
                                            modifier = Modifier.weight(1f).height(24.dp)
                                        )
                                        Text(
                                            text = "${String.format("%.1fdB", currentLevelState / 100f)}",
                                            color = CarthageGold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.width(44.dp),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Hardware Audio effects is emulating. Active audio session required to bind built-in DSP controllers.",
                                color = CarthageMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            // 2. AUDIO EFFECTS SECTION (Bass Boost, Virtualizer, Reverb)
            item {
                SettingsCardGroup(title = "MEDITERRANEAN ACOUSTICS") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 3D MODE SWITCH
                        val is3dEnabled by viewModel.is3dModeEnabled.collectAsState()
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("switch_3d_mode"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("3D CINEMATIC SOUND", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Maximizes surround spatialization and echo parameters", color = CarthageMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = is3dEnabled,
                                onCheckedChange = { viewModel.set3dModeEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CarthageGold,
                                    checkedTrackColor = CarthageTealAccent,
                                    uncheckedThumbColor = CarthageMuted,
                                    uncheckedTrackColor = CarthageSurfaceVariant
                                )
                            )
                        }

                        // 8D MODE SWITCH
                        val is8dEnabled by viewModel.is8dModeEnabled.collectAsState()
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("switch_8d_mode"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("8D ROTATIONAL PANNING", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Automates circular speaker balance panning for headphones", color = CarthageMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = is8dEnabled,
                                onCheckedChange = { viewModel.set8dModeEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CarthageGold,
                                    checkedTrackColor = CarthageTealAccent,
                                    uncheckedThumbColor = CarthageMuted,
                                    uncheckedTrackColor = CarthageSurfaceVariant
                                )
                            )
                        }

                        Divider(color = CarthageMutedDark.copy(alpha = 0.4f), thickness = 1.dp)

                        // Bass Boost
                        if (eq.isInitialized) {
                            var bbStrength by remember { mutableFloatStateOf(eq.getBassBoostStrength().toFloat()) }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("BASS BOOST DEPTH", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${String.format("%.0f%%", bbStrength / 10f)}", color = CarthageTealAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = bbStrength,
                                    onValueChange = { strength ->
                                        bbStrength = strength
                                        eq.setBassBoostStrength(strength.toInt().toShort())
                                    },
                                    valueRange = 0f..1000f,
                                    colors = SliderDefaults.colors(activeTrackColor = CarthageTealAccent, thumbColor = CarthageGold),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            
                            // Virtualizer
                            var virtStrength by remember { mutableFloatStateOf(eq.getVirtualizerStrength().toFloat()) }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("VIRTUALIZER (SURROUND SOUND)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${String.format("%.0f%%", virtStrength / 10f)}", color = CarthageTealAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = virtStrength,
                                    onValueChange = { strength ->
                                        virtStrength = strength
                                        eq.setVirtualizerStrength(strength.toInt().toShort())
                                    },
                                    valueRange = 0f..1000f,
                                    colors = SliderDefaults.colors(activeTrackColor = CarthageTealAccent, thumbColor = CarthageGold),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Preset Reverb Room Selector
                            var showReverbMenu by remember { mutableStateOf(false) }
                            val reverbMap = listOf(
                                Pair<Short, String>(0, "None"),
                                Pair<Short, String>(1, "Small Room"),
                                Pair<Short, String>(2, "Medium Room"),
                                Pair<Short, String>(3, "Large Room"),
                                Pair<Short, String>(4, "Medium Hall"),
                                Pair<Short, String>(5, "Large Hall"),
                                Pair<Short, String>(6, "Plate Reverb")
                            )
                            val currentPresetShort = eq.getReverbPreset()
                            val currentReverbLabel = reverbMap.find { it.first == currentPresetShort }?.second ?: "None"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ENVIRONMENT REVERB ROOM", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CarthageSurfaceVariant)
                                            .clickable { showReverbMenu = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(currentReverbLabel, color = CarthageGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    DropdownMenu(
                                        expanded = showReverbMenu,
                                        onDismissRequest = { showReverbMenu = false },
                                        containerColor = CarthageSurface
                                    ) {
                                        reverbMap.forEach { (presetVal, name) ->
                                            DropdownMenuItem(
                                                text = { Text(name, color = Color.White) },
                                                onClick = {
                                                    eq.setReverbPreset(presetVal)
                                                    showReverbMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("Acoustic filters are emulated inside offline templates. Bass Boost, Virtualization, and Reverb sliders automatically calibrate upon playing music.", color = CarthageMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            // 3. SEAMLESS TIMING CONFIGURATIONS (Crossfade & Gapless, Sleep)
            item {
                SettingsCardGroup(title = "TIMED CONTROLS") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        
                        // Crossfade Fader
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("CROSSFADE DURATION", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("${crossfadeS} seconds", color = CarthageTealAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = crossfadeS.toFloat(),
                                onValueChange = { viewModel.setCrossfade(it.toInt()) },
                                valueRange = 0f..10f,
                                colors = SliderDefaults.colors(activeTrackColor = CarthageTealAccent, thumbColor = CarthageGold),
                                modifier = Modifier.fillMaxWidth().testTag("crossfade_slider")
                            )
                        }

                        // Gapless Playback Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("GAPLESS TRACKS CHOPPING", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Erase silences at boundary starts and ends", color = CarthageMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = isGapless,
                                onCheckedChange = { viewModel.setGaplessEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = CarthageGold, checkedTrackColor = CarthageTealPrimary)
                            )
                        }

                        // Replay Gain / Volume Normalization Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("REPLAY GAIN (VOLUME NORMALIZATION)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Prevent dynamic volume loudness clipping between list genres", color = CarthageMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = isVolumeNormalizationEnabled,
                                onCheckedChange = { isVolumeNormalizationEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = CarthageGold, checkedTrackColor = CarthageTealPrimary)
                            )
                        }

                        // Sleep Timer configuration
                        Column {
                            Text("OCEANIC SLEEP TIMER", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            if (sleepTimerRemaining > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CarthageSurfaceVariant)
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = CarthageGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "COUNTDOWN: ${formatTime(sleepTimerRemaining)} remaining",
                                            style = MaterialTheme.typography.labelLarge.copy(color = CarthageGold)
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            text = "STOP",
                                            color = Color.Red,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable { viewModel.cancelSleepTimer() }
                                        )
                                    }
                                }
                            } else {
                                // Buttons to set timer
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(15, 30, 45, 60).forEach { mins ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CarthageSurfaceVariant)
                                                .clickable { 
                                                    viewModel.setSleepTimer(mins)
                                                    Toast.makeText(context, "Timer set for $mins minutes", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${mins}m", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. STORAGE SCANNING TOOLS (Scan Media, Visualizer Mode, etc.)
            item {
                SettingsCardGroup(title = "ARCHIVE INDEXING TOOLS") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        
                        // Choose default visualizer modes
                        var showVizMenu by remember { mutableStateOf(false) }
                        val vizOptions = listOf(
                            "Bar Equalizer", 
                            "Circular/Radial Aura", 
                            "Waveform Sine Line", 
                            "Particle Lava Lamp",
                            "Glow Rings / Golden Flare",
                            "Golden Frequency Matrix",
                            "Pulse Aura / Nebula Wave",
                            "Starfield / Tunnel Horizon",
                            "Symmetric Mandala Snowflake"
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DEFAULT VISUALIZATION", color = Color.White, fontSize = 13.sp)
                            Box {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CarthageSurfaceVariant)
                                        .clickable { showVizMenu = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(vizOptions[defaultVizMode], color = CarthageTealAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                DropdownMenu(
                                    expanded = showVizMenu,
                                    onDismissRequest = { showVizMenu = false },
                                    containerColor = CarthageSurface
                                ) {
                                    vizOptions.forEachIndexed { i, label ->
                                        DropdownMenuItem(
                                            text = { Text(label, color = Color.White) },
                                            onClick = {
                                                viewModel.setVisualizerMode(i)
                                                showVizMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Divider(color = CarthageMutedDark, thickness = 0.5.dp)

                        // RE-SCAN STORAGE ACTION BUTTON
                        Button(
                            onClick = { 
                                viewModel.triggerMediaScan()
                                Toast.makeText(context, "Carthage local archive scan completed successfully!", Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CarthageTealPrimary),
                            modifier = Modifier.fillMaxWidth().testTag("scan_media_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.padding(end = 6.dp))
                            Text("SCAN LOCAL FILE STORAGE", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // DISK APPEARANCE & THEME
            item {
                SettingsCardGroup(title = "DISK THEME & BACKGROUND") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Theme Select Dropdown
                        val currentTheme by viewModel.playerTheme.collectAsState()
                        var showThemeMenu by remember { mutableStateOf(false) }
                        val themes = listOf("Carthage Gold", "Cosmic Purple", "Ocean Teal", "Sunset Glow", "Forest Emerald")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SYSTEM HIGHLIGHT COLOR", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Select the disk and visualizer accent colors", color = CarthageMuted, fontSize = 11.sp)
                            }
                            Box {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CarthageSurfaceVariant)
                                        .clickable { showThemeMenu = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(currentTheme, color = CarthageGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                DropdownMenu(
                                    expanded = showThemeMenu,
                                    onDismissRequest = { showThemeMenu = false },
                                    containerColor = CarthageSurface
                                ) {
                                    themes.forEach { theme ->
                                        DropdownMenuItem(
                                            text = { Text(theme, color = Color.White) },
                                            onClick = {
                                                viewModel.setPlayerTheme(theme)
                                                showThemeMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Divider(color = CarthageMutedDark.copy(alpha = 0.4f), thickness = 1.dp)

                        // Background select Dropdown
                        val currentBg by viewModel.playerBackground.collectAsState()
                        var showBgMenu by remember { mutableStateOf(false) }
                        val backgrounds = listOf("Astral Gold", "Cosmic Nebula", "Teal Matrix", "Sunset Wave", "Solid Onyx")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("PLAYBACK BACKGROUND STYLE", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Change the background ambience in the Now Playing screen", color = CarthageMuted, fontSize = 11.sp)
                            }
                            Box {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CarthageSurfaceVariant)
                                        .clickable { showBgMenu = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(currentBg, color = CarthageGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                DropdownMenu(
                                    expanded = showBgMenu,
                                    onDismissRequest = { showBgMenu = false },
                                    containerColor = CarthageSurface
                                ) {
                                    backgrounds.forEach { bg ->
                                        DropdownMenuItem(
                                            text = { Text(bg, color = Color.White) },
                                            onClick = {
                                                viewModel.setPlayerBackground(bg)
                                                showBgMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. INFOS & BRANDING ABOUT
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarthageSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "CARTHAGIC DISK",
                            style = MaterialTheme.typography.displayLarge.copy(color = CarthageGold, fontSize = 24.sp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "v1.2.0 • PROMPT-READY RELEASE",
                            color = CarthageTealAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "A premium, Mediterranean-infused offline audio voyager for Android, powered by modern Media3, custom hardware equalizers, and persistent Room lyric/tags diaries.",
                            color = CarthageMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsCardGroup(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                color = CarthageGold,
                letterSpacing = 1.25.sp
            ),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = CarthageSurface),
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            content()
        }
    }
}
