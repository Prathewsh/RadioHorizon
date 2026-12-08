package com.mge.radiohorizon.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mge.radiohorizon.ui.theme.*

@Composable
fun DashboardDrawerContent(
    onMenuItemClick: (String) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = Color.White,
        drawerShape = androidx.compose.ui.graphics.RectangleShape,
        modifier = Modifier.width(300.dp).fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Branding Section
            Box(
                modifier = Modifier.padding(bottom = 40.dp, top = 16.dp)
            ) {
                Text(
                    text = "Finsight",
                    style = BrandLogo.copy(fontSize = 28.sp, color = ColorPrimary)
                )
            }

            // Main Menu
            DrawerSectionTitle("Financial Tools")
            DrawerMenuItem(
                icon = Icons.Outlined.Calculate,
                title = "EMI Calculator",
                onClick = { onMenuItemClick("EMI") }
            )
            DrawerMenuItem(
                icon = Icons.Outlined.CurrencyExchange,
                title = "Rupee Converter",
                onClick = { onMenuItemClick("Convert") }
            )

            Spacer(modifier = Modifier.weight(1f))

            // Footer
            Text(
                text = "Version 1.0.0",
                style = MetaSm.copy(color = ColorTextMuted),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun DrawerSectionTitle(title: String) {
    Text(
        text = title,
        style = MetaSm.copy(fontWeight = FontWeight.Bold, color = ColorTextMuted),
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ColorText,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                style = BodyMd.copy(fontWeight = FontWeight.Medium, color = ColorText)
            )
        }
    }
}
