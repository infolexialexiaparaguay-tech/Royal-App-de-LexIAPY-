package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CloudSyncStatus
import com.example.data.model.RoyalRole
import com.example.ui.theme.LocalRoyalPurpleColors
import com.example.ui.viewmodel.RoyalDrawerModule
import com.example.ui.viewmodel.RoyalDrawerRegistry
import com.example.ui.viewmodel.ScreenDestination

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoyalTopBar(
    currentScreen: ScreenDestination,
    activeRole: RoyalRole,
    activeWorkspaceName: String,
    isDarkTheme: Boolean,
    isVaultUnlocked: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenSecurity: () -> Unit,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.LOCAL,
    onRefreshCloudSync: () -> Unit = {}
) {
    val royalColors = LocalRoyalPurpleColors.current
    val syncDotColor = when (cloudSyncStatus) {
        CloudSyncStatus.LIVE -> royalColors.esmeraldaSeguro
        CloudSyncStatus.SYNCING -> royalColors.ambarRiesgo
        CloudSyncStatus.ERROR -> royalColors.carmesiAlerta
        CloudSyncStatus.LOCAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    TopAppBar(
        navigationIcon = {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.testTag("open_drawer_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Abrir menú de 13 módulos"
                )
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(royalColors.moradoOscuro, royalColors.violetaPremium)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Royal Purple Tech",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ROYAL PURPLE TECH",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = royalColors.lavandaIa.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "IA PY",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = royalColors.violetaPremium,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onRefreshCloudSync)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(syncDotColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${currentScreen.title} · ${activeWorkspaceName.ifBlank { activeRole.label }} · ${cloudSyncStatus.label}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenGlobalSearch,
                modifier = Modifier.testTag("global_search_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Búsqueda global"
                )
            }
            IconButton(
                onClick = onOpenSecurity,
                modifier = Modifier.testTag("security_button")
            ) {
                Icon(
                    imageVector = if (isVaultUnlocked) Icons.Default.Shield else Icons.Default.Lock,
                    contentDescription = "Roles RBAC, Seguridad y Cuenta",
                    tint = if (isVaultUnlocked) royalColors.esmeraldaSeguro else royalColors.carmesiAlerta
                )
            }
            IconButton(
                onClick = onToggleDarkTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Cambiar modo oscuro o claro"
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
fun RoyalBottomNavigationBar(
    currentScreen: ScreenDestination,
    onNavigate: (ScreenDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        ScreenDestination.entries.forEach { dest ->
            val icon = when (dest) {
                ScreenDestination.AI_HUB -> Icons.Default.Dashboard
                ScreenDestination.CHAT -> Icons.AutoMirrored.Filled.Chat
                ScreenDestination.STUDIO -> Icons.Default.AutoFixHigh
                ScreenDestination.KNOWLEDGE -> Icons.AutoMirrored.Filled.MenuBook
                ScreenDestination.GOVERNANCE -> Icons.Default.AdminPanelSettings
            }
            NavigationBarItem(
                selected = currentScreen == dest,
                onClick = { onNavigate(dest) },
                icon = { Icon(icon, contentDescription = dest.title) },
                label = { Text(dest.title, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("nav_pillar_${dest.name.lowercase()}"),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun RoyalNavigationRail(
    currentScreen: ScreenDestination,
    onNavigate: (ScreenDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        ScreenDestination.entries.forEach { dest ->
            val icon = when (dest) {
                ScreenDestination.AI_HUB -> Icons.Default.Dashboard
                ScreenDestination.CHAT -> Icons.AutoMirrored.Filled.Chat
                ScreenDestination.STUDIO -> Icons.Default.AutoFixHigh
                ScreenDestination.KNOWLEDGE -> Icons.AutoMirrored.Filled.MenuBook
                ScreenDestination.GOVERNANCE -> Icons.Default.AdminPanelSettings
            }
            NavigationRailItem(
                selected = currentScreen == dest,
                onClick = { onNavigate(dest) },
                icon = { Icon(icon, contentDescription = dest.title) },
                label = { Text(dest.title, fontSize = 11.sp) },
                modifier = Modifier.testTag("rail_pillar_${dest.name.lowercase()}")
            )
        }
    }
}

@Composable
fun RoyalDrawerContent(
    currentScreen: ScreenDestination,
    activeRole: RoyalRole,
    onSelectModule: (RoyalDrawerModule) -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = royalColors.moradoOscuro,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ROYAL PURPLE TECH",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Future of Legal Intelligence · 13 Módulos",
                        color = royalColors.lavandaIa,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rol activo: ${activeRole.label}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            RoyalDrawerRegistry.modules.forEach { mod ->
                NavigationDrawerItem(
                    label = {
                        Column {
                            Text(mod.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(mod.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    selected = currentScreen == mod.destination && mod.studioTab == null && mod.knowledgeTab == null && mod.governanceTab == null,
                    onClick = { onSelectModule(mod) },
                    modifier = Modifier
                        .padding(vertical = 1.dp)
                        .testTag("drawer_module_${mod.id}")
                )
            }
        }
    }
}
