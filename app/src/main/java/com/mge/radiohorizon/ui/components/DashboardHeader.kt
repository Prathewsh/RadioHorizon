package com.mge.radiohorizon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*

@Composable
fun DashboardHeader(
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Grid/Menu Icon
        Surface(
            modifier = Modifier.size(44.dp),
            onClick = onMenuClick,
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 1.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = "Menu",
                    tint = Color(0xFF1F1F1F),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Center Title (Finsight in wavy font)
        Text(
            text = "Finsight",
            style = BrandLogo.copy(
                fontSize = 22.sp,
                color = Color(0xFF1F1F1F)
            )
        )
        
        // Notification Icon
        Surface(
            modifier = Modifier.size(44.dp),
            onClick = onNotificationClick,
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 1.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = Color(0xFF1F1F1F),
                    modifier = Modifier.size(22.dp)
                )
                // Small badge dot
                Box(
                    modifier = Modifier
                        .padding(top = 11.dp, end = 11.dp)
                        .size(8.dp)
                        .background(Color(0xFFFF5252), CircleShape)
                        .align(Alignment.TopEnd)
                )
            }
        }
    }
}
