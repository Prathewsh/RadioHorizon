package com.mge.radiohorizon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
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
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Wishlist, 1: History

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
                text = if (selectedTab == 0) "Radio Wishlist" else "Tuning History",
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
                targetValue = if (selectedTab == 0) 0f else 1f,
                animationSpec = tween(durationMillis = 300), 
                label = "indicator"
            )

            // Sliding Pill
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val width = maxWidth / 2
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
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxSize()) {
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
