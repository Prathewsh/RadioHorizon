package com.mge.radiohorizon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*
import com.mge.radiohorizon.ui.viewmodel.RadioViewModel
import androidx.compose.runtime.collectAsState

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex

@Composable
fun WishlistScreen(
    viewModel: RadioViewModel,
    playingStation: RadioStation?,
    isBuffering: Boolean,
    onStationSelect: (RadioStation) -> Unit
) {
    val favoriteStations by viewModel.favoriteStations.collectAsState()
    val recentHistory by viewModel.recentHistory.collectAsState()
    val customStations by viewModel.customStations.collectAsState()
    val listeningStats by viewModel.listeningStats.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Wishlist, 1: History, 2: Custom
    var showAddCustomDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070709))
            .statusBarsPadding()
    ) {
        // Premium Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Text(
                text = "YOUR LIBRARY",
                style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = when (selectedTab) {
                    0 -> "Radio Wishlist"
                    1 -> "Tuning History"
                    else -> "Custom & Profile"
                },
                style = TitleLg.copy(color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            )
        }

        // Custom Segmented Control (Sliding Pill)
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.05f))
        ) {
            val indicatorOffset by animateFloatAsState(
                targetValue = selectedTab.toFloat(),
                animationSpec = tween(durationMillis = 300), 
                label = "indicator"
            )

            // Sliding Pill
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val width = maxWidth / 3
                Box(
                    modifier = Modifier
                        .offset(x = width * indicatorOffset)
                        .width(width)
                        .fillMaxHeight()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF00FF7F))
                )
            }

            // Tab Buttons
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { selectedTab = 0 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "WISHLIST", 
                        style = MetaSm.copy(
                            color = if (selectedTab == 0) Color.Black else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { selectedTab = 1 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "RECENT", 
                        style = MetaSm.copy(
                            color = if (selectedTab == 1) Color.Black else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { selectedTab = 2 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "CUSTOM", 
                        style = MetaSm.copy(
                            color = if (selectedTab == 2) Color.Black else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            if (selectedTab == 2) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        ListeningProfileCard(listeningStats = listeningStats)
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CUSTOM STATIONS",
                                style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                            )
                            TextButton(onClick = { showAddCustomDialog = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF00FF7F), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Stream", color = Color(0xFF00FF7F), style = MetaSm, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (customStations.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No custom stations yet", color = Color.White.copy(alpha = 0.7f), style = BodyMd)
                                    Text("Add any direct MP3/AAC stream URL", color = Color.White.copy(alpha = 0.4f), style = MetaSm)
                                }
                            }
                        }
                    } else {
                        items(customStations, key = { it.stationuuid }) { station ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    StationItemDark(
                                        station = station,
                                        isPlaying = playingStation?.stationuuid == station.stationuuid,
                                        isBuffering = isBuffering && playingStation?.stationuuid == station.stationuuid,
                                        isFavorite = favoriteStations.any { it.stationuuid == station.stationuuid },
                                        onPlayClick = { onStationSelect(station) },
                                        onFavoriteClick = { viewModel.toggleFavorite(station) }
                                    )
                                }
                                IconButton(onClick = { viewModel.removeCustomStation(station.stationuuid) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = Color(0xFFFF4B4B).copy(alpha = 0.8f))
                                }
                            }
                        }
                    }
                }
            } else {
                val currentList = if (selectedTab == 0) favoriteStations else recentHistory
                
                if (currentList.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (selectedTab == 0) "Your wishlist is empty" else "No tuning history", 
                        color = Color.White.copy(alpha = 0.4f), 
                        style = BodyLg
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (selectedTab == 0) "Save stations to find them later" else "Stations you play will appear here", 
                        color = Color.White.copy(alpha = 0.2f), 
                        style = MetaSm
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    items(currentList) { station ->
                        StationItemDark(
                            station = station,
                            isPlaying = playingStation?.stationuuid == station.stationuuid,
                            isBuffering = isBuffering && playingStation?.stationuuid == station.stationuuid,
                            isFavorite = favoriteStations.any { it.stationuuid == station.stationuuid },
                            onPlayClick = { onStationSelect(station) },
                            onFavoriteClick = { viewModel.toggleFavorite(station) }
                        )
                    }
                }
            }
            }
        }
    }

    if (showAddCustomDialog) {
        AddCustomStationDialog(
            onDismiss = { showAddCustomDialog = false },
            onAdd = { name, url, country, tags ->
                viewModel.addCustomStation(name, url, country, tags)
                showAddCustomDialog = false
            }
        )
    }
}

@Composable
private fun ListeningProfileCard(listeningStats: com.mge.radiohorizon.ui.viewmodel.ListeningStats) {
    val totalMins = listeningStats.totalSeconds / 60
    val hours = totalMins / 60
    val mins = totalMins % 60
    val formattedTime = when {
        hours > 0 -> "${hours}h ${mins}m"
        totalMins > 0 -> "${mins}m"
        else -> "${listeningStats.totalSeconds}s"
    }
    val topCountries = listeningStats.countrySeconds.entries.sortedByDescending { it.value }.take(3)
    val topGenres = listeningStats.genreSeconds.entries.sortedByDescending { it.value }.take(3)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LISTENING PROFILE", style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 2.sp, fontWeight = FontWeight.Bold))
                Text(formattedTime, style = BodyLg.copy(color = Color.White, fontWeight = FontWeight.ExtraBold))
            }
            if (topCountries.isNotEmpty()) {
                Text(
                    "Top Countries: ${topCountries.joinToString(", ") { it.key }}",
                    style = BodySm.copy(color = Color.White.copy(alpha = 0.7f))
                )
            }
            if (topGenres.isNotEmpty()) {
                Text(
                    "Top Genres: ${topGenres.joinToString(", ") { it.key }}",
                    style = BodySm.copy(color = Color.White.copy(alpha = 0.7f))
                )
            }
            if (topCountries.isEmpty() && topGenres.isEmpty()) {
                Text(
                    "Tune in to any station to build your local listening profile.",
                    style = BodySm.copy(color = Color.White.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
private fun AddCustomStationDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E24),
        title = { Text("Add Custom Station", color = Color.White, style = BodyLg, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Station Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL (MP3/AAC)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country (optional)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Genre / Tags (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && url.isNotBlank(),
                onClick = { onAdd(name, url, country, tags) }
            ) {
                Text("Add", color = Color(0xFF00FF7F), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.6f))
            }
        }
    )
}
