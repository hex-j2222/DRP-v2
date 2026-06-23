package com.gotohex.rdp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gotohex.rdp.R
import com.gotohex.rdp.data.model.ProtocolType
import com.gotohex.rdp.data.model.RdpProfile
import com.gotohex.rdp.ui.MainViewModel
import com.gotohex.rdp.ui.components.*
import com.gotohex.rdp.ui.theme.*
import kotlin.math.sin
import kotlin.math.PI

// ── Protocol filter tabs ────────────────────────────────────────────────────
private enum class ProtocolFilter(val label: String, val protocol: ProtocolType?) {
    ALL("ALL", null),
    RDP("RDP", ProtocolType.RDP),
    VNC("VNC", ProtocolType.VNC),
    SSH("SSH", ProtocolType.SSH),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState  by viewModel.uiState.collectAsState()
    val context  = LocalContext.current
    val haptics  = LocalHapticFeedback.current
    val sound    = LocalSoundManager.current

    var showAddDialog    by remember { mutableStateOf(false) }
    var editingProfile   by remember { mutableStateOf<RdpProfile?>(null) }
    var deletingProfile  by remember { mutableStateOf<RdpProfile?>(null) }
    var activeFilter     by remember { mutableStateOf(ProtocolFilter.ALL) }

    // ── Dialogs ───────────────────────────────────────────────────────────────
    if (uiState.showFirstLaunchDialog) {
        SubscribeDialog(
            isFirstLaunch = true,
            onDismiss   = { viewModel.dismissFirstLaunchDialog() },
            onSubscribe = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/GoToHEX")))
                viewModel.dismissFirstLaunchDialog()
            }
        )
    } else if (uiState.showSubscribeDialog) {
        SubscribeDialog(
            isFirstLaunch = false,
            onDismiss   = { viewModel.dismissSubscribeDialog() },
            onSubscribe = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/GoToHEX")))
                viewModel.dismissSubscribeDialog()
            }
        )
    }

    if (showAddDialog) {
        ProfileFormDialog(
            onDismiss = { showAddDialog = false },
            onSave    = { profile -> viewModel.addProfile(profile); showAddDialog = false }
        )
    }

    editingProfile?.let { profile ->
        ProfileFormDialog(
            profile   = profile,
            onDismiss = { editingProfile = null },
            onSave    = { updated -> viewModel.updateProfile(updated); editingProfile = null }
        )
    }

    deletingProfile?.let { profile ->
        DeleteConfirmDialog(
            profileName = profile.name,
            onConfirm   = { viewModel.deleteProfile(profile); deletingProfile = null },
            onDismiss   = { deletingProfile = null }
        )
    }

    // ── Filtered list ─────────────────────────────────────────────────────────
    val filtered = remember(uiState.profiles, activeFilter) {
        if (activeFilter.protocol == null) uiState.profiles
        else uiState.profiles.filter { it.protocolType == activeFilter.protocol }
    }

    StarfieldBackground(isDark = uiState.settings.isDarkMode, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            // ── No top bar — removed per requirements ──────────────────────
            bottomBar = {
                SpaceBottomBar(
                    onSettingsClick    = { navController.navigate("settings") },
                    onAddClick         = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        sound?.play(com.gotohex.rdp.audio.SoundManager.Sound.TAP, 0.5f)
                        showAddDialog = true
                    },
                    onDeveloperClick   = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/GoToHEX")))
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // ── Protocol Filter Tabs ───────────────────────────────────
                Spacer(Modifier.height(12.dp))
                ProtocolFilterRow(
                    active   = activeFilter,
                    onSelect = { activeFilter = it }
                )
                Spacer(Modifier.height(4.dp))

                // ── Content ────────────────────────────────────────────────
                if (uiState.isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        SpaceLoadingIndicator()
                    }
                } else if (filtered.isEmpty()) {
                    EmptyState(
                        modifier      = Modifier.fillMaxSize(),
                        filter        = activeFilter,
                        onAddClick    = { showAddDialog = true }
                    )
                } else {
                    // ── Network warning banner ─────────────────────────────
                    AnimatedVisibility(
                        visible = uiState.networkQuality == com.gotohex.rdp.ui.NetworkQuality.POOR,
                        enter   = expandVertically() + fadeIn(),
                        exit    = shrinkVertically() + fadeOut()
                    ) {
                        NetworkBanner(modifier = Modifier.padding(horizontal = 16.dp))
                    }

                    LazyColumn(
                        modifier      = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = filtered,
                            key   = { it.id }
                        ) { profile ->
                            AnimatedVisibility(
                                visible = true,
                                enter   = fadeIn(tween(300)) + slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 3 }
                            ) {
                                RdpProfileCard(
                                    profile   = profile,
                                    onConnect = {
                                        val intent = Intent(context, RdpSessionActivity::class.java)
                                            .putExtra("profile_id", profile.id)
                                        context.startActivity(intent)
                                    },
                                    onEdit    = { editingProfile = profile },
                                    onDelete  = { deletingProfile = profile }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

// ── Protocol Filter Row ───────────────────────────────────────────────────────
@Composable
private fun ProtocolFilterRow(
    active: ProtocolFilter,
    onSelect: (ProtocolFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProtocolFilter.entries.forEach { filter ->
            FilterChip(
                filter   = filter,
                selected = filter == active,
                onClick  = { onSelect(filter) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FilterChip(
    filter: ProtocolFilter,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent    = PulsarCyan
    val secondary = QuantumBlue
    val surface   = NebulaSurface
    val sound     = LocalSoundManager.current

    val bgColor by animateColorAsState(
        targetValue   = if (selected) accent.copy(alpha = 0.18f) else surface,
        animationSpec = tween(220),
        label         = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue   = if (selected) accent else HorizonGray.copy(alpha = 0.5f),
        animationSpec = tween(220),
        label         = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue   = if (selected) accent else CometTail,
        animationSpec = tween(220),
        label         = "chip_text"
    )
    val scale by animateFloatAsState(
        targetValue   = if (selected) 1.04f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
        label         = "chip_scale"
    )

    val icon = when (filter.protocol) {
        ProtocolType.RDP -> Icons.Outlined.DesktopWindows
        ProtocolType.VNC -> Icons.Outlined.Monitor
        ProtocolType.SSH -> Icons.Outlined.Terminal
        null             -> Icons.Outlined.GridView
    }

    Box(
        modifier = modifier
            .scale(scale)
            .height(42.dp)
            .background(bgColor, RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    sound?.play(com.gotohex.rdp.audio.SoundManager.Sound.TAP, 0.3f)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = textColor, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text  = filter.label,
                color = textColor,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
        // Glow line below selected tab
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.5f)
                    .height(2.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, accent, Color.Transparent)
                        ),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

// ── Space Bottom Navigation Bar ───────────────────────────────────────────────
@Composable
private fun SpaceBottomBar(
    onSettingsClick:  () -> Unit,
    onAddClick:       () -> Unit,
    onDeveloperClick: () -> Unit,
) {
    val navBg  = NavBarColor
    val accent = PulsarCyan

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(listOf(Color.Transparent, navBg.copy(alpha = 0.95f)))
            )
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        // Glowing top divider line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(0.4f), accent.copy(0.7f), accent.copy(0.4f), Color.Transparent)
                    )
                )
        )

        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            // ── Left: Settings ──────────────────────────────────────────────
            NavBarButton(
                icon        = Icons.Outlined.Settings,
                label       = stringResource(R.string.settings),
                onClick     = onSettingsClick,
                tint        = CometTail
            )

            // ── Center: Add Connection FAB ─────────────────────────────────
            AddFab(onClick = onAddClick)

            // ── Right: Developer Info ───────────────────────────────────────
            NavBarButton(
                icon        = Icons.Outlined.Code,
                label       = "GoToHEX",
                onClick     = onDeveloperClick,
                tint        = CometTail
            )
        }
    }
}

@Composable
private fun NavBarButton(
    icon:    androidx.compose.ui.graphics.vector.ImageVector,
    label:   String,
    onClick: () -> Unit,
    tint:    Color
) {
    val sound     = LocalSoundManager.current
    val interSrc  = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .pressScale(onClick = { sound?.play(com.gotohex.rdp.audio.SoundManager.Sound.TAP, 0.3f); onClick() })
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun AddFab(onClick: () -> Unit) {
    val accent     = PulsarCyan
    val secondary  = QuantumBlue
    val interSrc   = remember { MutableInteractionSource() }
    val sound      = LocalSoundManager.current

    val infiniteTransition = rememberInfiniteTransition(label = "fab_pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue  = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "fab_glow"
    )

    Box(
        modifier = Modifier
            .size(68.dp)
            .drawBehind {
                // Outer glow ring
                drawCircle(
                    color  = accent.copy(alpha = glowAlpha * 0.3f),
                    radius = size.minDimension / 2 + 14.dp.toPx()
                )
                drawCircle(
                    color  = accent.copy(alpha = glowAlpha * 0.2f),
                    radius = size.minDimension / 2 + 8.dp.toPx()
                )
            }
            .background(
                brush = Brush.radialGradient(listOf(secondary, accent)),
                shape = CircleShape
            )
            .pressScale(onClick = {
                sound?.play(com.gotohex.rdp.audio.SoundManager.Sound.TAP, 0.5f)
                onClick()
            }),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Outlined.Add,
            contentDescription = stringResource(R.string.add_connection),
            tint   = Color(0xFF020816L),
            modifier = Modifier.size(32.dp)
        )
    }
}

// ── Network Banner ────────────────────────────────────────────────────────────
@Composable
private fun NetworkBanner(modifier: Modifier = Modifier) {
    Surface(
        color    = SolarFlare.copy(alpha = 0.12f),
        shape    = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier          = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.WifiOff, null, tint = SolarFlare, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.poor_network_warning),
                style = MaterialTheme.typography.bodySmall,
                color = SolarFlare
            )
        }
    }
}

// ── Loading indicator ─────────────────────────────────────────────────────────
@Composable
private fun SpaceLoadingIndicator() {
    val accent     = PulsarCyan
    val infiniteT  = rememberInfiniteTransition(label = "loading")
    val rotation by infiniteT.animateFloat(
        initialValue  = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "spin"
    )
    val pulse by infiniteT.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .size(56.dp)
                .rotate(rotation)
        ) {
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color      = accent,
                startAngle = 0f, sweepAngle = 270f,
                useCenter  = false, style = stroke
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "INITIALIZING...",
            style = MaterialTheme.typography.labelMedium,
            color = accent.copy(alpha = pulse)
        )
    }
}

// ── Empty State ───────────────────────────────────────────────────────────────
@Composable
private fun EmptyState(
    modifier:    Modifier = Modifier,
    filter:      ProtocolFilter,
    onAddClick:  () -> Unit
) {
    val accent = PulsarCyan
    val infiniteT = rememberInfiniteTransition(label = "empty")
    val floatY by infiniteT.animateFloat(
        initialValue  = -10f, targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val glowAlpha by infiniteT.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )

    val (icon, title, subtitle) = when (filter) {
        ProtocolFilter.ALL -> Triple(Icons.Outlined.RocketLaunch, stringResource(R.string.no_connections), stringResource(R.string.add_first_connection))
        ProtocolFilter.RDP -> Triple(Icons.Outlined.DesktopWindows, "No RDP Connections", "Add an RDP connection to remotely access Windows")
        ProtocolFilter.VNC -> Triple(Icons.Outlined.Monitor, "No VNC Connections", "Add a VNC connection to control remote desktops")
        ProtocolFilter.SSH -> Triple(Icons.Outlined.Terminal, "No SSH Connections", "Add an SSH connection for secure terminal access")
    }

    Column(
        modifier              = modifier,
        horizontalAlignment   = Alignment.CenterHorizontally,
        verticalArrangement   = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .drawBehind {
                    drawCircle(accent.copy(alpha = glowAlpha * 0.15f), radius = size.minDimension / 2 * 1.6f)
                    drawCircle(accent.copy(alpha = glowAlpha * 0.08f), radius = size.minDimension / 2 * 2.2f)
                }
                .offset(y = floatY.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent.copy(alpha = 0.7f), modifier = Modifier.size(80.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = StarDust, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = CometTail,
            modifier = Modifier.padding(horizontal = 48.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(40.dp))
        SpaceButton(
            text     = stringResource(R.string.add_connection),
            onClick  = onAddClick,
            modifier = Modifier.width(220.dp)
        )
    }
}
