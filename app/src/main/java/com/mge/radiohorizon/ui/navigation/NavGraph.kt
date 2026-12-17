package com.mge.radiohorizon.ui.navigation

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.mge.radiohorizon.ui.screens.*
import com.mge.radiohorizon.ui.viewmodel.RadioViewModel
import com.mge.radiohorizon.ui.components.BottomNavBar
import com.mge.radiohorizon.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = title)
    }
}

@Composable
fun RadioHorizonNavGraph(
    navController: NavHostController = rememberNavController(),
    viewModel: RadioViewModel,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val scope = rememberCoroutineScope()

    // Playing State from ViewModel
    val playingStation by viewModel.playingStation.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()

    val favoriteStations by viewModel.favoriteStations.collectAsState()

    val showBottomBar = currentRoute == Screen.Dashboard.route || 
                      currentRoute == Screen.Stations.route ||
                      currentRoute == Screen.Wishlist.route

    Scaffold(
        containerColor = ColorBg
    ) { innerPadding ->
        Box(modifier = modifier.fillMaxSize().background(ColorBg)) {
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 2 }, animationSpec = tween(400)) + fadeIn(animationSpec = tween(400))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it / 2 }, animationSpec = tween(400)) + fadeOut(animationSpec = tween(400))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it / 2 }, animationSpec = tween(400)) + fadeIn(animationSpec = tween(400))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 2 }, animationSpec = tween(400)) + fadeOut(animationSpec = tween(400))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(ColorBg)
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        viewModel = viewModel,
                        playingStation = playingStation,
                        isBuffering = isBuffering,
                        onStationSelect = { viewModel.playStation(it) },
                        onSettingsClick = { navController.navigate(Screen.Settings.route) }
                    )
                }
                composable(Screen.Stations.route) {
                    StationsScreen(
                        viewModel = viewModel,
                        playingStation = playingStation,
                        isBuffering = isBuffering,
                        onStationSelect = { viewModel.playStation(it) }
                    )
                }
                composable(Screen.Wishlist.route) {
                    WishlistScreen(
                        viewModel = viewModel,
                        playingStation = playingStation,
                        isBuffering = isBuffering,
                        onStationSelect = { viewModel.playStation(it) }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Bottom Navigation Bar with Premium Animation
            androidx.compose.animation.AnimatedVisibility(
                visible = showBottomBar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                BottomNavBar(
                    onAddClick = { 
                        if (currentRoute != Screen.Wishlist.route) {
                            navController.navigate(Screen.Wishlist.route)
                        }
                    },
                    onHomeClick = {
                        if (currentRoute != Screen.Dashboard.route) {
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(Screen.Dashboard.route) { inclusive = true }
                            }
                        }
                    },
                    onStatsClick = {
                        if (currentRoute != Screen.Stations.route) {
                            navController.navigate(Screen.Stations.route)
                        }
                    },
                    currentRoute = currentRoute ?: ""
                )
            }

            // Global Mini Player
            androidx.compose.animation.AnimatedVisibility(
                visible = playingStation != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showBottomBar) 116.dp else 24.dp), // Height of bar + its padding
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                playingStation?.let { st ->
                    val recordingState by viewModel.recordingState.collectAsState()
                    val volume by viewModel.volume.collectAsState()
                    val eqPreset by viewModel.eqPreset.collectAsState()
                    MiniPlayerDark(
                        station = st,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        isFavorite = favoriteStations.any { it.stationuuid == st.stationuuid },
                        isRecording = recordingState.isRecording,
                        recordingSeconds = recordingState.elapsedSeconds,
                        volume = volume,
                        eqPreset = eqPreset,
                        onTogglePlayback = { viewModel.togglePlayback() },
                        onStop = { viewModel.stopPlayback() },
                        onFavoriteClick = { viewModel.toggleFavorite(st) },
                        onToggleRecord = {
                            if (recordingState.isRecording) viewModel.stopRecording()
                            else viewModel.startRecording()
                        },
                        onVolumeChange = { viewModel.setVolume(it) },
                        onEqPresetChange = { viewModel.setEqPreset(it) }
                    )
                }
            }
        }
    }
}
