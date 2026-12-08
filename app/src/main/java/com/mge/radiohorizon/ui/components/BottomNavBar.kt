package com.mge.radiohorizon.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*
import com.mge.radiohorizon.ui.navigation.Screen

private val activeAccent = Color(0xFF00FF7F) // Radio Garden Green
private val inactiveGray = Color(0xFF888888)

@Composable
fun BottomNavBar(
    onAddClick: () -> Unit = {},
    onTransactionsClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onStatsClick: () -> Unit = {},
    currentRoute: String = "",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .height(72.dp),
        color = Color(0xFF1E1E24).copy(alpha = 0.95f),
        shape = RoundedCornerShape(36.dp),
        tonalElevation = 8.dp,
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Outlined.Home, 
                label = "HOME",
                isActive = currentRoute == Screen.Dashboard.route,
                onClick = onHomeClick
            )
            NavItem(
                icon = Icons.Outlined.Radio, 
                label = "SIGNALS",
                isActive = currentRoute == Screen.Stations.route,
                onClick = onStatsClick
            )
            NavItem(
                icon = Icons.Outlined.FavoriteBorder, 
                label = "LIBRARY",
                isActive = currentRoute == Screen.Wishlist.route,
                onClick = onAddClick 
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String = "",
    isActive: Boolean,
    onClick: () -> Unit = {}
) {
    val color = if (isActive) activeAccent else inactiveGray
    
    Column(
        modifier = Modifier
            .width(64.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        if (label.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MetaSm.copy(
                    fontSize = 10.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = color
                )
            )
        }
    }
}
