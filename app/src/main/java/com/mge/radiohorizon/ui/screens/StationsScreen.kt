package com.mge.radiohorizon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*
import com.mge.radiohorizon.ui.viewmodel.RadioViewModel
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

@Composable
fun StationsScreen(
    viewModel: RadioViewModel,
    playingStation: RadioStation?,
    isBuffering: Boolean,
    onStationSelect: (RadioStation) -> Unit
) {
    var selectedCountry by remember { mutableStateOf("India") }
    var searchQuery by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<RadioStation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var offset by remember { mutableIntStateOf(0) }
    var canLoadMore by remember { mutableStateOf(true) }
    
    val countries = listOf("India", "United States", "United Kingdom", "Germany", "France", "Japan", "Brazil", "Australia", "Canada")

    // Search Debounce Effect
    var debouncedSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        kotlinx.coroutines.delay(500)
        debouncedSearchQuery = searchQuery
    }

    val selectedLangs by viewModel.preferredLanguages.collectAsState()
    val selectedGlobalCountries by viewModel.preferredCountries.collectAsState()

    LaunchedEffect(selectedCountry, debouncedSearchQuery, selectedLangs, selectedGlobalCountries) {
        offset = 0
        stations = emptyList()
        canLoadMore = true
        isLoading = true
        val result = fetchStations(
            country = selectedCountry, 
            nameSearch = debouncedSearchQuery, 
            languages = selectedLangs,
            countries = selectedGlobalCountries,
            offset = 0
        )
        stations = result
        canLoadMore = result.size >= 100
        isLoading = false
    }

    suspend fun loadMore() {
        if (isLoadingMore || !canLoadMore) return
        isLoadingMore = true
        val newOffset = offset + 100
        val result = fetchStations(
            country = selectedCountry, 
            nameSearch = debouncedSearchQuery, 
            languages = selectedLangs,
            countries = selectedGlobalCountries,
            offset = newOffset
        )
        if (result.isNotEmpty()) {
            stations = stations + result
            offset = newOffset
            canLoadMore = result.size >= 100
        } else {
            canLoadMore = false
        }
        isLoadingMore = false
    }

    val coroutineScope = rememberCoroutineScope()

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
                .padding(start = 24.dp, end = 24.dp, top = 24.dp)
        ) {
            Text(
                text = "GLOBAL",
                style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Broadcasters",
                style = TitleLg.copy(color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Premium Search Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1E1E24))
        ) {
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search station name...", style = BodyLg.copy(color = Color.White.copy(alpha = 0.3f))) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Color(0xFF00FF7F),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                textStyle = BodyLg.copy(color = Color.White),
                singleLine = true,
                leadingIcon = { 
                    Icon(
                        androidx.compose.material.icons.Icons.Rounded.Search, 
                        contentDescription = null, 
                        tint = Color.White.copy(alpha = 0.3f) 
                    ) 
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                androidx.compose.material.icons.Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Curated Moods / Vibes (Gradient Cards)
        val moods = listOf(
            Triple("Lo-Fi", Color(0xFF4F46E5), Color(0xFF7E22CE)),
            Triple("Jazz", Color(0xFFD97706), Color(0xFFC2410C)),
            Triple("News", Color(0xFFE11D48), Color(0xFFB91C1C)),
            Triple("Classical", Color(0xFF059669), Color(0xFF0F766E)),
            Triple("Ambient", Color(0xFF0891B2), Color(0xFF1D4ED8)),
            Triple("Rock", Color(0xFFDB2777), Color(0xFFBE123C)),
            Triple("Electronic", Color(0xFF7C3AED), Color(0xFFA21CAF))
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(moods) { (mood, startColor, endColor) ->
                val isSelected = searchQuery.equals(mood, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .width(116.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(startColor, endColor)))
                        .then(
                            if (isSelected) Modifier.border(2.dp, Color(0xFF00FF7F), RoundedCornerShape(14.dp))
                            else Modifier
                        )
                        .clickable {
                            searchQuery = if (isSelected) "" else mood.lowercase()
                        }
                        .padding(12.dp)
                ) {
                    if (mood == "News") {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color.Black.copy(alpha = 0.4f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF4B4B))
                            )
                            Text(
                                text = "LIVE",
                                style = MetaSm.copy(color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    Text(
                        text = mood,
                        modifier = Modifier.align(Alignment.BottomStart),
                        style = BodyMd.copy(color = Color.White, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Country Select Dropdown
        var countryDropdownExpanded by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E1E24))
                    .clickable { countryDropdownExpanded = true }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COUNTRY: ${selectedCountry.uppercase()}",
                    style = MetaSm.copy(color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Select country",
                    tint = Color(0xFF00FF7F)
                )
            }
            DropdownMenu(
                expanded = countryDropdownExpanded,
                onDismissRequest = { countryDropdownExpanded = false },
                containerColor = Color(0xFF141419)
            ) {
                countries.forEach { country ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = country,
                                color = if (country == selectedCountry) Color(0xFF00FF7F) else Color.White,
                                fontWeight = if (country == selectedCountry) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            selectedCountry = country
                            countryDropdownExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Stations List
        Box(modifier = Modifier.fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = Color(0xFF00FF7F),
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (stations.isEmpty()) {
                Text(
                    "No signals detected.", 
                    color = Color.White.copy(alpha = 0.4f), 
                    style = BodyLg,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val favoriteStations by viewModel.favoriteStations.collectAsState()
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    items(stations) { station ->
                        StationItemDark(
                            station = station,
                            isPlaying = playingStation?.stationuuid == station.stationuuid,
                            isBuffering = isBuffering && playingStation?.stationuuid == station.stationuuid,
                            isFavorite = favoriteStations.any { it.stationuuid == station.stationuuid },
                            onPlayClick = { onStationSelect(station) },
                            onFavoriteClick = { viewModel.toggleFavorite(station) }
                        )
                    }
                    
                    if (canLoadMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(color = Color(0xFF00FF7F), modifier = Modifier.size(24.dp))
                                } else {
                                    Button(
                                        onClick = { coroutineScope.launch { loadMore() } },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text("LOAD MORE SIGNALS", style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 1.sp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
