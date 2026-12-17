package com.mge.radiohorizon.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*
import com.mge.radiohorizon.ui.viewmodel.RadioViewModel
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: RadioViewModel,
    onBack: () -> Unit
) {
    val currentQuality by viewModel.globeQuality.collectAsState()
    val hopMode by viewModel.hopMode.collectAsState()
    val globeGlow by viewModel.globeGlow.collectAsState()
    var showHighFidelityConfirm by remember { mutableStateOf(false) }
    
    val qualityOptions = listOf(
        QualityOption("low", "Performance", "Optimized for older devices. Fewer signal nodes."),
        QualityOption("medium", "Balanced", "Recommended for most devices. Standard detail."),
        QualityOption("high", "High Fidelity", "Premium 3D experience. Maximum signal visibility.")
    )

    var showResetDialog by remember { mutableStateOf(false) }
    var showRestartPrompt by remember { mutableStateOf(false) }
    var showIndividualConfirm by remember { mutableStateOf(false) }
    var individualType by remember { mutableStateOf("") } // "wishlist" or "history"
    var showSuccessDialog by remember { mutableStateOf(false) }

    if (showHighFidelityConfirm) {
        AlertDialog(
            onDismissRequest = { showHighFidelityConfirm = false },
            containerColor = Color(0xFF1E1E24),
            title = { Text("Enable High Fidelity?", color = Color.White, style = BodyLg, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "High Fidelity renders all mapped stations on the globe, which may take longer to load on some devices.",
                    color = Color.White.copy(alpha = 0.7f),
                    style = BodySm
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setGlobeQuality("high")
                    showHighFidelityConfirm = false
                }) {
                    Text("Enable", color = Color(0xFF00FF7F), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHighFidelityConfirm = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            }
        )
    }

    // Reusable Success Dialog for individual clears
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            containerColor = Color(0xFF1E1E24),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.7f),
            title = { Text("Success") },
            text = { Text("The selected data has been cleared.") },
            confirmButton = {
                TextButton(onClick = { showSuccessDialog = false }) {
                    Text("OK", color = Color(0xFF00FF7F), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showIndividualConfirm) {
        AlertDialog(
            onDismissRequest = { showIndividualConfirm = false },
            containerColor = Color(0xFF1E1E24),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.7f),
            title = { Text("Are you sure?") },
            text = { Text("This will permanently delete all items in your ${if (individualType == "wishlist") "wishlist" else "tuning history"}.") },
            confirmButton = {
                TextButton(onClick = {
                    showIndividualConfirm = false
                    if (individualType == "wishlist") viewModel.clearWishlist() else viewModel.clearHistory()
                    showSuccessDialog = true
                }) {
                    Text("CLEAR", color = Color(0xFFFF4B4B), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showIndividualConfirm = false }) {
                    Text("CANCEL", color = Color.White.copy(alpha = 0.4f))
                }
            }
        )
    }
    
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Color(0xFF1E1E24),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.7f),
            title = { Text("Reset All Data?") },
            text = { Text("This will permanently delete your wishlist, history, and all cached settings. The app will need to close to finalize the reset.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    viewModel.clearAllData()
                    showRestartPrompt = true
                }) {
                    Text("RESET", color = Color(0xFFFF4B4B), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("CANCEL", color = Color.White.copy(alpha = 0.4f))
                }
            }
        )
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    if (showRestartPrompt) {
        AlertDialog(
            onDismissRequest = { /* Force action */ },
            containerColor = Color(0xFF1E1E24),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.7f),
            title = { Text("Reset Successful") },
            text = { Text("All data has been wiped. The app will now restart to finalize the changes.") },
            confirmButton = {
                Button(
                    onClick = { 
                        val packageManager = context.packageManager
                        val intent = packageManager.getLaunchIntentForPackage(context.packageName)
                        val componentName = intent?.component
                        val mainIntent = Intent.makeRestartActivityTask(componentName)
                        context.startActivity(mainIntent)
                        Runtime.getRuntime().exit(0)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                ) {
                    Text("RESTART NOW", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070709))
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // ... [Header omitted for brevity but preserved in replacement range] ...
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Preferences",
                    style = TitleLg.copy(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quality Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "GLOBE VISUALS",
                    style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column {
                        qualityOptions.forEachIndexed { index, option ->
                            QualityItem(
                                option = option,
                                isSelected = currentQuality == option.id,
                                onClick = {
                                    if (option.id == "high" && currentQuality != "high") {
                                        showHighFidelityConfirm = true
                                    } else {
                                        viewModel.setGlobeQuality(option.id)
                                    }
                                }
                            )
                            if (index < qualityOptions.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = Color.White.copy(alpha = 0.05f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Constellation Arcs (Hop Mode)", color = Color.White, style = BodyMd, fontWeight = FontWeight.SemiBold)
                                Text("Connect active station to matching genres/languages", color = Color.White.copy(alpha = 0.5f), style = MetaSm)
                            }
                            Switch(
                                checked = hopMode,
                                onCheckedChange = { viewModel.setHopMode(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color(0xFF00FF7F))
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.White.copy(alpha = 0.05f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Atmosphere Glow", color = Color.White, style = BodyMd, fontWeight = FontWeight.SemiBold)
                                Text("Ambient halo around the 3D globe", color = Color.White.copy(alpha = 0.5f), style = MetaSm)
                            }
                            Switch(
                                checked = globeGlow,
                                onCheckedChange = { viewModel.setGlobeGlow(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color(0xFF00FF7F))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Content Filter Section
            val languages = listOf("Malayalam", "English", "Hindi", "Tamil", "Spanish", "French", "Arabic", "Mandarin")
            val countries = listOf("India", "USA", "UK", "Germany", "France", "Japan", "Brazil", "UAE")
            val selectedLangs by viewModel.preferredLanguages.collectAsState()
            val selectedCountries by viewModel.preferredCountries.collectAsState()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "CONTENT FILTER",
                    style = MetaSm.copy(color = Color(0xFF00FF7F), letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "PREFERRED LANGUAGES",
                    style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f), letterSpacing = 1.sp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.forEach { lang ->
                        FilterChip(
                            label = lang,
                            isSelected = selectedLangs.contains(lang),
                            onClick = { viewModel.toggleLanguage(lang) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "PREFERRED COUNTRIES",
                    style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f), letterSpacing = 1.sp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    countries.forEach { country ->
                        FilterChip(
                            label = country,
                            isSelected = selectedCountries.contains(country),
                            onClick = { viewModel.toggleCountry(country) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Danger Zone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "DANGER ZONE",
                    style = MetaSm.copy(color = Color(0xFFFF4B4B), letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column {
                        DangerItem(
                            label = "Clear Wishlist",
                            description = "Delete all saved radio stations",
                            onClick = { 
                                individualType = "wishlist"
                                showIndividualConfirm = true
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = Color.White.copy(alpha = 0.05f)
                        )
                        DangerItem(
                            label = "Clear Tuning History",
                            description = "Wipe your recently played list",
                            onClick = { 
                                individualType = "history"
                                showIndividualConfirm = true
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = Color.White.copy(alpha = 0.05f)
                        )
                        DangerItem(
                            label = "Reset All App Data",
                            description = "Clear wishlist, history, and cache",
                            onClick = { showResetDialog = true }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            // About Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "ABOUT",
                    style = MetaSm.copy(color = Color.White.copy(alpha = 0.3f), letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Radio Horizon by Modern Geometric.",
                            style = BodyLg.copy(color = Color.White, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Modern Geometric (MGE) is the brand or team behind the Horizon ecosystem.",
                            style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f)),
                            lineHeight = 16.sp
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("VERSION", style = MetaSm.copy(color = Color.White.copy(alpha = 0.3f)))
                            Text("v1.1 Stable", style = MetaSm.copy(color = Color(0xFF00FF7F), fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(120.dp)) // Extra space for floating nav
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFF00FF7F) else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MetaSm.copy(
                color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.7f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
fun QualityItem(
    option: QualityOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.label,
                style = BodyLg.copy(color = Color.White, fontWeight = FontWeight.Bold)
            )
            Text(
                text = option.description,
                style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f)),
                lineHeight = 16.sp
            )
        }
        
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(0xFF00FF7F)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
            }
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            )
        }
    }
}

data class QualityOption(
    val id: String,
    val label: String,
    val description: String
)

@Composable
fun DangerItem(
    label: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = BodyLg.copy(color = Color(0xFFFF4B4B), fontWeight = FontWeight.Bold)
            )
            Text(
                text = description,
                style = MetaSm.copy(color = Color.White.copy(alpha = 0.4f)),
                lineHeight = 16.sp
            )
        }
    }
}
