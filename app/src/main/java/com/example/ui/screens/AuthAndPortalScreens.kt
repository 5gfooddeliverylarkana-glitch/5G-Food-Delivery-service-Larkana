package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.GoogleSignInButton
import com.example.data.model.AppPanel
import com.example.ui.components.FiveGLogoBadge
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBorder
import com.example.ui.theme.BrandBorderBright
import com.example.ui.theme.BrandObsidian
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.theme.BrandSurface
import com.example.ui.theme.BrandSurfaceCard
import com.example.ui.theme.BrandSurfaceElevated
import com.example.ui.theme.BrandTextMuted
import com.example.ui.theme.BrandTextSecondary
import com.example.ui.theme.BrandWhite
import com.example.util.BRAND_WHATSAPP_RAW
import com.example.util.openWhatsApp

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandBlack, BrandObsidian, BrandSurface)
                )
            )
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            FiveGLogoBadge(size = 156.dp)

            Spacer(Modifier.height(20.dp))

            Text(
                text = "5G FOOD DELIVERY",
                style = MaterialTheme.typography.displaySmall,
                color = BrandWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = "SERVICE — LARKANA CITY",
                style = MaterialTheme.typography.titleMedium,
                color = BrandAmber,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                color = BrandSurfaceCard,
                border = BorderStroke(1.dp, BrandBorderBright),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = BrandOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "WhatsApp & Dispatch: 03337577768",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandWhite
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                border = BorderStroke(1.dp, BrandBorderBright),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Fast One-Tap Sign In",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrandWhite
                    )
                    Text(
                        text = "Sign in with Google to order food in Larkana, track your live rider on the map, or open your assigned Rider or Admin dashboard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrandTextSecondary
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = BrandOrangeDeep.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BrandOrangeDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                color = BrandAmber,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    GoogleSignInButton(
                        label = "Continue with Google",
                        onAuthSuccess = {
                            errorMsg = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> errorMsg = msg }
                    )

                    OutlinedButton(
                        onClick = {
                            openWhatsApp(
                                context,
                                BRAND_WHATSAPP_RAW,
                                "Assalam-o-Alaikum 5G Food Delivery Larkana, I want to place an order."
                            )
                        },
                        border = BorderStroke(1.dp, BrandBorderBright),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Quick Order Help on WhatsApp",
                            color = BrandAmber,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RolePreviewBadge(
                    icon = Icons.Default.Fastfood,
                    title = "Customer",
                    subtitle = "Order & Track",
                    modifier = Modifier.weight(1f)
                )
                RolePreviewBadge(
                    icon = Icons.Default.DeliveryDining,
                    title = "Rider",
                    subtitle = "Live GPS & Deliver",
                    modifier = Modifier.weight(1f)
                )
                RolePreviewBadge(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Admin",
                    subtitle = "Private Control",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            com.example.ui.components.FiveGHelpLineFooter()
        }
    }
}

@Composable
private fun RolePreviewBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurface),
        border = BorderStroke(1.dp, BrandBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = BrandWhite)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = BrandTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BrandedPortalHeader(
    userEmail: String,
    availablePanels: List<AppPanel>,
    selectedPanel: AppPanel,
    onSelectPanel: (AppPanel) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        color = BrandBlack,
        border = BorderStroke(1.dp, BrandBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    FiveGLogoBadge(size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "5G FOOD DELIVERY",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandWhite,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Larkana • ${userEmail.ifBlank { "Signed In" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            openWhatsApp(
                                context,
                                BRAND_WHATSAPP_RAW,
                                "Assalam-o-Alaikum 5G Food Delivery Larkana!"
                            )
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "WhatsApp 03337577768",
                            tint = BrandOrange
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            tint = BrandWhite
                        )
                    }
                }
            }

            if (availablePanels.size > 1) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availablePanels.forEach { panel ->
                        val isSelected = panel == selectedPanel
                        val label = when (panel) {
                            AppPanel.CUSTOMER -> "Customer Panel"
                            AppPanel.RIDER -> "Rider Panel"
                            AppPanel.ADMIN -> "Admin Panel"
                        }
                        val icon = when (panel) {
                            AppPanel.CUSTOMER -> Icons.Default.Fastfood
                            AppPanel.RIDER -> Icons.Default.DeliveryDining
                            AppPanel.ADMIN -> Icons.Default.Shield
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectPanel(panel) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = BrandSurfaceElevated,
                                labelColor = BrandTextSecondary,
                                iconColor = BrandAmber,
                                selectedContainerColor = BrandOrange,
                                selectedLabelColor = BrandBlack,
                                selectedLeadingIconColor = BrandBlack
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = BrandBorder,
                                selectedBorderColor = BrandAmber
                            ),
                            modifier = Modifier.testTag("panel_switch_${panel.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}
