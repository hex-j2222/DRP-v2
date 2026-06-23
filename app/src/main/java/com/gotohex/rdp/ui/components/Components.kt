package com.gotohex.rdp.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.*
import com.gotohex.rdp.R
import com.gotohex.rdp.data.model.ProtocolType
import com.gotohex.rdp.data.model.RdpProfile
import com.gotohex.rdp.data.model.SshAuthType
import com.gotohex.rdp.ui.theme.*
import kotlin.math.*
import kotlin.random.Random
import androidx.compose.foundation.BorderStroke

// ── Sound Manager CompositionLocal ────────────────────────────────────────────
val LocalSoundManager = staticCompositionLocalOf<com.gotohex.rdp.audio.SoundManager?> { null }

// ── Press Scale Modifier ──────────────────────────────────────────────────────
@Composable
fun Modifier.pressScale(
    enabled:    Boolean = true,
    scaleDown:  Float   = 0.96f,
    playSound:  Boolean = true,
    onClick:    () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue   = if (isPressed) scaleDown else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh),
        label         = "press_scale"
    )
    val soundManager = LocalSoundManager.current
    return this
        .scale(scale)
        .clickable(
            enabled           = enabled,
            interactionSource = interactionSource,
            indication        = null,
            onClick           = {
                if (playSound) soundManager?.play(com.gotohex.rdp.audio.SoundManager.Sound.TAP, 0.35f)
                onClick()
            }
        )
}

// ── Cursor Bitmap Builder ─────────────────────────────────────────────────────
fun buildCursorBitmap(
    cursorStyle: String,
    cursorSize:  Int,
    accentColor: Color
): android.graphics.Bitmap {
    val px     = (cursorSize * 2).coerceIn(20, 64)
    val cx     = px / 2f
    val cy     = px / 2f
    val bmp    = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
    val cvs    = android.graphics.Canvas(bmp)
    val accent = accentColor.toArgb()

    val fillPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        color       = accent
        style       = android.graphics.Paint.Style.FILL
    }
    val strokePaint = android.graphics.Paint().apply {
        isAntiAlias  = true
        color        = android.graphics.Color.argb(200, 0, 0, 0)
        style        = android.graphics.Paint.Style.STROKE
        strokeWidth  = 2.5f
        strokeCap    = android.graphics.Paint.Cap.ROUND
        strokeJoin   = android.graphics.Paint.Join.ROUND
    }
    val glowPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        color       = android.graphics.Color.argb(80,
            android.graphics.Color.red(accent),
            android.graphics.Color.green(accent),
            android.graphics.Color.blue(accent)
        )
        style       = android.graphics.Paint.Style.FILL
    }

    when (cursorStyle) {
        "crosshair" -> {
            // Sci-fi crosshair with gap in center and corner brackets
            val r    = px * 0.38f
            val gap  = px * 0.12f
            val brkL = px * 0.18f  // bracket length

            // Glow
            val glowP = android.graphics.Paint().apply {
                isAntiAlias = true; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 6f
                color = android.graphics.Color.argb(50,
                    android.graphics.Color.red(accent),
                    android.graphics.Color.green(accent),
                    android.graphics.Color.blue(accent))
            }
            cvs.drawLine(cx, cy - r, cx, cy - gap, glowP)
            cvs.drawLine(cx, cy + gap, cx, cy + r, glowP)
            cvs.drawLine(cx - r, cy, cx - gap, cy, glowP)
            cvs.drawLine(cx + gap, cy, cx + r, cy, glowP)

            val lineP = android.graphics.Paint().apply {
                isAntiAlias = true; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 2f; color = accent; strokeCap = android.graphics.Paint.Cap.ROUND
            }
            cvs.drawLine(cx, cy - r, cx, cy - gap, lineP)
            cvs.drawLine(cx, cy + gap, cx, cy + r, lineP)
            cvs.drawLine(cx - r, cy, cx - gap, cy, lineP)
            cvs.drawLine(cx + gap, cy, cx + r, cy, lineP)

            // Corner brackets
            val brk = android.graphics.Paint().apply {
                isAntiAlias = true; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 2.5f; color = accent; strokeCap = android.graphics.Paint.Cap.SQUARE
            }
            val m = px * 0.08f
            cvs.drawLine(m, m, m + brkL, m, brk)
            cvs.drawLine(m, m, m, m + brkL, brk)
            cvs.drawLine(px - m, m, px - m - brkL, m, brk)
            cvs.drawLine(px - m, m, px - m, m + brkL, brk)
            cvs.drawLine(m, px - m, m + brkL, px - m, brk)
            cvs.drawLine(m, px - m, m, px - m - brkL, brk)
            cvs.drawLine(px - m, px - m, px - m - brkL, px - m, brk)
            cvs.drawLine(px - m, px - m, px - m, px - m - brkL, brk)

            // Center dot
            cvs.drawCircle(cx, cy, 2.5f, glowPaint)
            cvs.drawCircle(cx, cy, 2.5f, fillPaint)
        }
        "dot" -> {
            val r = cx * 0.7f
            cvs.drawCircle(cx, cy, r + 3f, glowPaint)
            cvs.drawCircle(cx, cy, r, fillPaint)
            val innerPaint = android.graphics.Paint().apply {
                isAntiAlias = true; color = android.graphics.Color.WHITE; style = android.graphics.Paint.Style.FILL
            }
            cvs.drawCircle(cx * 0.75f + cx * 0.1f, cy * 0.75f + cy * 0.1f, r * 0.25f, innerPaint)
            cvs.drawCircle(cx, cy, r, strokePaint)
        }
        "circle" -> {
            val r       = cx - 4f
            val ringP   = android.graphics.Paint().apply {
                isAntiAlias = true; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 3f; color = accent
            }
            val ringGlow = android.graphics.Paint().apply {
                isAntiAlias = true; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 7f
                color = android.graphics.Color.argb(60,
                    android.graphics.Color.red(accent),
                    android.graphics.Color.green(accent),
                    android.graphics.Color.blue(accent))
            }
            cvs.drawCircle(cx, cy, r, ringGlow)
            cvs.drawCircle(cx, cy, r, ringP)
            // Tick marks at cardinal points
            val tLen = r * 0.22f
            val tP = android.graphics.Paint().apply {
                isAntiAlias = true; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 2f; color = accent
            }
            cvs.drawLine(cx, 2f, cx, 2f + tLen, tP)
            cvs.drawLine(cx, px - 2f, cx, px - 2f - tLen, tP)
            cvs.drawLine(2f, cy, 2f + tLen, cy, tP)
            cvs.drawLine(px - 2f, cy, px - 2f - tLen, cy, tP)
            cvs.drawCircle(cx, cy, 2.5f, glowPaint)
            cvs.drawCircle(cx, cy, 2.5f, fillPaint)
        }
        else -> { // "default" — refined space-arrow pointer
            val tip    = Offset(px * 0.12f, px * 0.10f)
            val path   = android.graphics.Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(tip.x, tip.y + px * 0.72f)
                lineTo(tip.x + px * 0.28f, tip.y + px * 0.56f)
                lineTo(tip.x + px * 0.40f, tip.y + px * 0.82f)
                lineTo(tip.x + px * 0.52f, tip.y + px * 0.76f)
                lineTo(tip.x + px * 0.40f, tip.y + px * 0.50f)
                lineTo(tip.x + px * 0.72f, tip.y + px * 0.38f)
                close()
            }
            val shadowP = android.graphics.Paint().apply {
                isAntiAlias = true; color = android.graphics.Color.argb(100, 0, 0, 0)
                style = android.graphics.Paint.Style.FILL
            }
            val whiteFill = android.graphics.Paint().apply {
                isAntiAlias = true; color = android.graphics.Color.WHITE
                style = android.graphics.Paint.Style.FILL
            }
            val accentStroke = android.graphics.Paint().apply {
                isAntiAlias = true; color = accent; style = android.graphics.Paint.Style.STROKE
                strokeWidth = 2f; strokeJoin = android.graphics.Paint.Join.ROUND
            }
            // Shadow offset
            cvs.save(); cvs.translate(1.5f, 2f); cvs.drawPath(path, shadowP); cvs.restore()
            cvs.drawPath(path, whiteFill)
            cvs.drawPath(path, accentStroke)
            // Accent tip triangle
            val tipPath = android.graphics.Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(tip.x + px * 0.18f, tip.y + px * 0.28f)
                lineTo(tip.x + px * 0.28f, tip.y + px * 0.10f)
                close()
            }
            cvs.drawPath(tipPath, fillPaint)
        }
    }
    return bmp
}

// ── Starfield Background ──────────────────────────────────────────────────────
@Composable
fun StarfieldBackground(
    modifier:   Modifier = Modifier,
    starCount:  Int      = 100,
    isDark:     Boolean? = null,
    content:    @Composable BoxScope.() -> Unit
) {
    val spaceColors    = LocalSpaceColors.current
    val dark           = isDark ?: spaceColors.isDark
    val gradientColors = spaceColors.backgroundGradient
    val accentColor    = spaceColors.accent
    val accentSecondary = spaceColors.accentSecondary

    val infiniteT = rememberInfiniteTransition(label = "stars")
    val twinkle by infiniteT.animateFloat(
        initialValue  = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Reverse),
        label = "twinkle"
    )
    val nebulaShift by infiniteT.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "nebula"
    )

    val stars = remember(starCount) {
        List(starCount) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) }
    }
    // Larger, brighter "feature" stars
    val bigStars = remember { List(8) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Background gradient
            drawRect(
                brush = if (gradientColors.size > 1)
                    Brush.verticalGradient(gradientColors)
                else
                    Brush.verticalGradient(listOf(gradientColors[0], gradientColors[0]))
            )

            if (dark) {
                // ── Dark mode: stars + nebula glow orbs ──────────────────────
                // Nebula glow orbs — animated drift
                val driftX = sin(nebulaShift * 2 * PI.toFloat()) * size.width * 0.05f
                val driftY = cos(nebulaShift * 2 * PI.toFloat()) * size.height * 0.03f
                drawCircle(
                    brush  = Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.75f + driftX, size.height * 0.15f + driftY),
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.75f + driftX, size.height * 0.15f + driftY)
                )
                drawCircle(
                    brush  = Brush.radialGradient(
                        listOf(accentSecondary.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width * 0.15f - driftX, size.height * 0.72f - driftY),
                        radius = size.width * 0.38f
                    ),
                    radius = size.width * 0.38f,
                    center = Offset(size.width * 0.15f - driftX, size.height * 0.72f - driftY)
                )
                // Small stars
                stars.forEach { (xFrac, yFrac, factor) ->
                    val brightness = 0.35f + factor * 0.65f *
                            (0.7f + 0.3f * sin(twinkle * PI.toFloat() * 2 + factor * 13))
                    drawCircle(
                        color  = Color.White.copy(alpha = brightness),
                        radius = 0.8f + factor * 1.8f,
                        center = Offset(xFrac * size.width, yFrac * size.height)
                    )
                }
                // Big "feature" stars with diffraction spikes
                bigStars.forEach { (xFrac, yFrac, factor) ->
                    val pulse = 0.6f + 0.4f * sin(twinkle * PI.toFloat() * 1.5f + factor * 7)
                    val cx = xFrac * size.width
                    val cy = yFrac * size.height
                    val r  = 2.5f + factor * 2f
                    drawCircle(color = Color.White.copy(alpha = 0.9f * pulse), radius = r, center = Offset(cx, cy))
                    drawCircle(
                        color = accentColor.copy(alpha = 0.3f * pulse),
                        radius = r * 3, center = Offset(cx, cy)
                    )
                    val spikeLen = r * 4 * pulse
                    val spikePaint = Stroke(width = 0.8f)
                    drawLine(
                        Color.White.copy(alpha = 0.5f * pulse),
                        Offset(cx - spikeLen, cy), Offset(cx + spikeLen, cy), strokeWidth = 1f
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.5f * pulse),
                        Offset(cx, cy - spikeLen), Offset(cx, cy + spikeLen), strokeWidth = 1f
                    )
                }
            } else {
                // ── Light mode: subtle geometric "star-map" dots + accent gradient ──
                val driftX = kotlin.math.sin(nebulaShift * 2 * kotlin.math.PI.toFloat()) * size.width * 0.04f
                val driftY = kotlin.math.cos(nebulaShift * 2 * kotlin.math.PI.toFloat()) * size.height * 0.025f
                // Soft accent glow pools
                drawCircle(
                    brush  = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width * 0.80f + driftX, size.height * 0.12f + driftY),
                        radius = size.width * 0.50f
                    ),
                    radius = size.width * 0.50f,
                    center = Offset(size.width * 0.80f + driftX, size.height * 0.12f + driftY)
                )
                drawCircle(
                    brush  = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(accentSecondary.copy(alpha = 0.05f), Color.Transparent),
                        center = Offset(size.width * 0.10f - driftX, size.height * 0.80f - driftY),
                        radius = size.width * 0.40f
                    ),
                    radius = size.width * 0.40f,
                    center = Offset(size.width * 0.10f - driftX, size.height * 0.80f - driftY)
                )
                // Subtle dot grid — a "star map" at very low opacity
                stars.forEach { (xFrac, yFrac, factor) ->
                    if (factor > 0.60f) {  // only ~40% of dots show
                        drawCircle(
                            color  = accentColor.copy(alpha = 0.05f + factor * 0.06f),
                            radius = 1.2f + factor * 1.5f,
                            center = Offset(xFrac * size.width, yFrac * size.height)
                        )
                    }
                }
            }
        }
        content()
    }
}

// ── RDP Profile Card ──────────────────────────────────────────────────────────
@Composable
fun RdpProfileCard(
    profile:   RdpProfile,
    onConnect: () -> Unit,
    onEdit:    () -> Unit,
    onDelete:  () -> Unit,
    modifier:  Modifier = Modifier
) {
    val statusColor = when {
        profile.isConnected       -> ConnectedGreen
        profile.lastConnected > 0 -> ConnectingAmber
        else                      -> DisconnectedGray
    }

    // Last-frame thumbnail
    val context  = androidx.compose.ui.platform.LocalContext.current
    val lastFrame by produceState<ImageBitmap?>(initialValue = null, profile.id) {
        value = withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.gotohex.rdp.util.LastFrameStore.load(context, profile.id)?.asImageBitmap()
        }
    }

    val accent    = PulsarCyan
    val secondary = QuantumBlue

    SwipeableProfileCard(
        onDelete  = onDelete,
        onEdit    = onEdit,
        modifier  = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(GradientCardStart, GradientCardEnd)))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(accent.copy(0.4f), secondary.copy(0.15f))),
                    shape = RoundedCornerShape(18.dp)
                )
                .pressScale(onClick = onConnect)
        ) {
            // Corner glow accent
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .offset((-20).dp, (-20).dp)
                    .background(
                        brush = Brush.radialGradient(listOf(accent.copy(0.15f), Color.Transparent)),
                        shape = RoundedCornerShape(50)
                    )
            )

            // Last-frame backdrop
            lastFrame?.let { img ->
                androidx.compose.foundation.Image(
                    bitmap             = img,
                    contentDescription = null,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .alpha(0.18f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(listOf(
                                GradientCardStart.copy(0.88f),
                                GradientCardStart.copy(0.35f),
                                GradientCardEnd.copy(0.9f)
                            ))
                        )
                )
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                // Header row
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier          = Modifier.weight(1f)
                    ) {
                        ProtocolIconBadge(profile.protocolType)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                profile.name,
                                style      = MaterialTheme.typography.titleMedium,
                                color      = StarDust,
                                fontWeight = FontWeight.Bold,
                                maxLines   = 1,
                                overflow   = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                "${profile.host}:${profile.port}",
                                style    = MaterialTheme.typography.bodySmall,
                                color    = CometTail,
                                maxLines = 1
                            )
                        }
                    }

                    // Status dot + swipe hint
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PulsingDot(color = statusColor)
                        // Swipe hint icon
                        Icon(
                            Icons.Outlined.SwipeLeft,
                            contentDescription = null,
                            tint     = CometTail.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Info chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (profile.protocolType) {
                        ProtocolType.RDP -> {
                            InfoChip(Icons.Outlined.Person,   profile.username.ifEmpty { "—" })
                            InfoChip(Icons.Outlined.Security, if (profile.useNla) "NLA" else "RDP")
                            if (profile.gatewayEnabled)
                                InfoChip(Icons.Outlined.Hub, "Gateway")
                        }
                        ProtocolType.VNC -> {
                            InfoChip(Icons.Outlined.Monitor, "VNC")
                            if (profile.vncViewOnly)
                                InfoChip(Icons.Outlined.Visibility, "View Only")
                        }
                        ProtocolType.SSH -> {
                            InfoChip(Icons.Outlined.Person, profile.username.ifEmpty { "—" })
                            InfoChip(
                                Icons.Outlined.Key,
                                if (profile.sshAuthType == SshAuthType.PRIVATE_KEY) "Key" else "Password"
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Connect button
                SpaceButton(
                    text    = "Connect",
                    onClick = onConnect,
                    modifier = Modifier.fillMaxWidth()
                )

                // Swipe hints row at bottom
                Row(
                    modifier              = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronRight, null, tint = Color(0xFFFF2D78).copy(0.5f), modifier = Modifier.size(12.dp))
                        Text("سحب لحذف", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF2D78).copy(0.5f))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("سحب لتعديل", style = MaterialTheme.typography.labelSmall, color = PulsarCyan.copy(0.5f))
                        Icon(Icons.Outlined.ChevronLeft, null, tint = PulsarCyan.copy(0.5f), modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
    }
}


// ── Protocol Icon Badge ────────────────────────────────────────────────────────
@Composable
fun ProtocolIconBadge(type: ProtocolType) {
    val (color, icon) = when (type) {
        ProtocolType.RDP -> Pair(QuantumBlue, Icons.Outlined.DesktopWindows)
        ProtocolType.VNC -> Pair(VoidPurple,  Icons.Outlined.Monitor)
        ProtocolType.SSH -> Pair(PlasmaGreen, Icons.Outlined.Terminal)
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(color.copy(alpha = if (LocalSpaceColors.current.isDark) 0.18f else 0.12f), RoundedCornerShape(10.dp))
            .border(1.5.dp, color.copy(alpha = if (LocalSpaceColors.current.isDark) 0.4f else 0.5f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun ProtocolBadge(type: ProtocolType) {
    val color = when (type) {
        ProtocolType.RDP -> QuantumBlue
        ProtocolType.VNC -> VoidPurple
        ProtocolType.SSH -> PlasmaGreen
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(protocolIcon(type), null, tint = color, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(3.dp))
        Text(type.label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

// ── Pulsing Status Dot ────────────────────────────────────────────────────────
@Composable
fun PulsingDot(color: Color, size: Dp = 10.dp) {
    val infiniteT = rememberInfiniteTransition(label = "dot_pulse")
    val pulse by infiniteT.animateFloat(
        initialValue  = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot_scale"
    )
    Box(
        Modifier
            .size(size)
            .drawBehind {
                drawCircle(color = color.copy(alpha = 0.25f * pulse), radius = this.size.minDimension / 2 * 2.2f)
                drawCircle(color = color.copy(alpha = 0.5f * pulse),  radius = this.size.minDimension / 2 * 1.4f)
                drawCircle(color = color)
            }
    )
}

// ── Info Chip ─────────────────────────────────────────────────────────────────
@Composable
fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(ChipBg, RoundedCornerShape(8.dp))
            .border(1.dp, HorizonGray.copy(0.3f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icon, null, tint = PulsarCyan, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = CometTail)
    }
}

// ── Space Button ──────────────────────────────────────────────────────────────
enum class ButtonVariant { PRIMARY, DANGER, GHOST }

@Composable
fun SpaceButton(
    text:     String,
    onClick:  () -> Unit,
    variant:  ButtonVariant = ButtonVariant.PRIMARY,
    modifier: Modifier = Modifier,
    enabled:  Boolean  = true
) {
    val accent     = PulsarCyan
    val secondary  = QuantumBlue
    val danger1    = NovaPink
    val danger2    = SolarFlare

    val gradient = when (variant) {
        ButtonVariant.PRIMARY -> Brush.horizontalGradient(listOf(secondary, accent))
        ButtonVariant.DANGER  -> Brush.horizontalGradient(listOf(danger1, danger2))
        ButtonVariant.GHOST   -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val spaceColors = LocalSpaceColors.current
    val textColor = when (variant) {
        ButtonVariant.PRIMARY -> if (spaceColors.isDark) Color(0xFF020816) else Color.White
        ButtonVariant.DANGER  -> Color.White
        ButtonVariant.GHOST   -> accent
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue   = if (isPressed) 0.95f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh),
        label = "btn_scale"
    )
    val soundManager = LocalSoundManager.current

    Box(
        modifier = modifier
            .scale(scale)
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush = gradient)
            .then(
                if (variant == ButtonVariant.GHOST)
                    Modifier.border(1.dp, accent.copy(0.6f), RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(
                enabled           = enabled,
                interactionSource = interactionSource,
                indication        = null,
                onClick = {
                    soundManager?.play(com.gotohex.rdp.audio.SoundManager.Sound.TAP, 0.4f)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text       = text,
            style      = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color      = if (enabled) textColor else textColor.copy(alpha = 0.35f)
        )
    }
}

// ── Network Quality Badge ─────────────────────────────────────────────────────
@Composable
fun NetworkQualityBadge(quality: com.gotohex.rdp.ui.NetworkQuality) {
    val (color, bars) = when (quality) {
        com.gotohex.rdp.ui.NetworkQuality.POOR      -> Pair(ErrorRed,        1)
        com.gotohex.rdp.ui.NetworkQuality.FAIR      -> Pair(ConnectingAmber, 2)
        com.gotohex.rdp.ui.NetworkQuality.GOOD      -> Pair(PlasmaGreen,     3)
        com.gotohex.rdp.ui.NetworkQuality.EXCELLENT -> Pair(PulsarCyan,      4)
        else                                         -> Pair(DisconnectedGray, 0)
    }
    Row(
        verticalAlignment     = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier              = Modifier.height(18.dp)
    ) {
        for (i in 1..4) {
            Box(
                Modifier
                    .width(4.dp)
                    .height((4 + i * 3).dp)
                    .background(
                        color = if (i <= bars) color else color.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

// ── Subscribe Dialog ──────────────────────────────────────────────────────────
@Composable
fun SubscribeDialog(
    isFirstLaunch: Boolean = false,
    onDismiss:     () -> Unit,
    onSubscribe:   () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = StarfieldSurface,
        shape            = RoundedCornerShape(24.dp),
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.RocketLaunch, null, tint = PulsarCyan, modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    if (isFirstLaunch) stringResource(R.string.welcome_title)
                    else stringResource(R.string.subscribe_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = StarDust, fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Text(
                if (isFirstLaunch) stringResource(R.string.welcome_message)
                else stringResource(R.string.subscribe_message),
                style = MaterialTheme.typography.bodyMedium, color = CometTail,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        },
        confirmButton = {
            SpaceButton(stringResource(R.string.join_channel), onSubscribe, Modifier.fillMaxWidth())
        },
        dismissButton = {
            if (!isFirstLaunch) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.later), color = CometTail)
                }
            }
        }
    )
}

// ── Profile Form Dialog ───────────────────────────────────────────────────────
@Composable
fun ProfileFormDialog(
    profile:   RdpProfile? = null,
    onDismiss: () -> Unit,
    onSave:    (RdpProfile) -> Unit
) {
    var protocolType    by remember { mutableStateOf(profile?.protocolType ?: ProtocolType.RDP) }
    var name            by remember { mutableStateOf(profile?.name     ?: "") }
    var host            by remember { mutableStateOf(profile?.host     ?: "") }
    var port            by remember { mutableStateOf(profile?.port?.toString() ?: ProtocolType.RDP.defaultPort.toString()) }
    var username        by remember { mutableStateOf(profile?.username ?: "") }
    var password        by remember { mutableStateOf(profile?.password ?: "") }
    var domain          by remember { mutableStateOf(profile?.domain   ?: "") }
    var useNla          by remember { mutableStateOf(profile?.useNla   ?: true) }
    var passwordVisible by remember { mutableStateOf(false) }

    var gatewayEnabled  by remember { mutableStateOf(profile?.gatewayEnabled ?: false) }
    var gatewayHost     by remember { mutableStateOf(profile?.gatewayHost ?: "") }
    var gatewayPort     by remember { mutableStateOf(profile?.gatewayPort?.toString() ?: "443") }
    var gatewayUsername by remember { mutableStateOf(profile?.gatewayUsername ?: "") }
    var gatewayPassword by remember { mutableStateOf(profile?.gatewayPassword ?: "") }
    var gatewayDomain   by remember { mutableStateOf(profile?.gatewayDomain ?: "") }
    var gatewayPasswordVisible by remember { mutableStateOf(false) }

    var vncViewOnly     by remember { mutableStateOf(profile?.vncViewOnly ?: false) }
    var sshAuthType     by remember { mutableStateOf(profile?.sshAuthType ?: SshAuthType.PASSWORD) }
    var sshPrivateKey   by remember { mutableStateOf(profile?.sshPrivateKey ?: "") }
    var sshKeyPassphrase by remember { mutableStateOf(profile?.sshPrivateKeyPassphrase ?: "") }

    var portTouchedByUser by remember { mutableStateOf(profile != null) }

    fun selectProtocol(newType: ProtocolType) {
        if (newType == protocolType) return
        protocolType = newType
        if (!portTouchedByUser) port = newType.defaultPort.toString()
    }

    val isValid = name.isNotBlank() && host.isNotBlank() &&
        when (protocolType) {
            ProtocolType.RDP -> username.isNotBlank()
            ProtocolType.SSH -> username.isNotBlank() &&
                (sshAuthType == SshAuthType.PASSWORD || sshPrivateKey.isNotBlank())
            ProtocolType.VNC -> true
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = StarfieldSurface,
        shape            = RoundedCornerShape(24.dp),
        modifier         = Modifier.fillMaxWidth(0.96f),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProtocolIconBadge(protocolType)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        if (profile != null) stringResource(R.string.edit_profile)
                        else stringResource(R.string.new_connection),
                        style = MaterialTheme.typography.titleLarge, color = StarDust
                    )
                    Text(
                        protocolType.label,
                        style = MaterialTheme.typography.labelSmall, color = PulsarCyan
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProtocolSelector(selected = protocolType, onSelect = ::selectProtocol, enabled = profile == null)

                SectionDivider(stringResource(R.string.connection))
                SpaceTextField(name, { name = it }, stringResource(R.string.connection_name), Icons.Outlined.Label)
                SpaceTextField(host, { host = it }, stringResource(R.string.host_ip), Icons.Outlined.Language)
                SpaceTextField(
                    port,
                    { port = it.filter(Char::isDigit); portTouchedByUser = true },
                    stringResource(R.string.port),
                    Icons.Outlined.SettingsEthernet
                )

                if (protocolType != ProtocolType.VNC) {
                    SpaceTextField(username, { username = it }, stringResource(R.string.username), Icons.Outlined.Person)
                }

                SpaceTextField(
                    value          = password,
                    onValueChange  = { password = it },
                    label          = if (protocolType == ProtocolType.VNC)
                        stringResource(R.string.vnc_password) else stringResource(R.string.password),
                    icon           = Icons.Outlined.Lock,
                    isPassword     = true,
                    passwordVisible = passwordVisible,
                    onTogglePassword = { passwordVisible = !passwordVisible }
                )

                when (protocolType) {
                    ProtocolType.RDP -> {
                        SpaceTextField(domain, { domain = it }, stringResource(R.string.domain), Icons.Outlined.Domain)
                        SpaceSwitch(
                            label   = stringResource(R.string.use_nla),
                            checked = useNla,
                            onCheckedChange = { useNla = it }
                        )
                        SectionDivider(stringResource(R.string.rd_gateway))
                        SpaceSwitch(
                            label   = stringResource(R.string.use_rd_gateway),
                            checked = gatewayEnabled,
                            onCheckedChange = { gatewayEnabled = it }
                        )
                        AnimatedVisibility(visible = gatewayEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SpaceTextField(gatewayHost, { gatewayHost = it }, stringResource(R.string.gateway_host), Icons.Outlined.Hub)
                                SpaceTextField(gatewayPort, { gatewayPort = it.filter(Char::isDigit) }, stringResource(R.string.gateway_port), Icons.Outlined.SettingsEthernet)
                                SpaceTextField(gatewayUsername, { gatewayUsername = it }, stringResource(R.string.gateway_username), Icons.Outlined.Person)
                                SpaceTextField(gatewayPassword, { gatewayPassword = it }, stringResource(R.string.gateway_password), Icons.Outlined.Lock, isPassword = true, passwordVisible = gatewayPasswordVisible, onTogglePassword = { gatewayPasswordVisible = !gatewayPasswordVisible })
                                SpaceTextField(gatewayDomain, { gatewayDomain = it }, stringResource(R.string.gateway_domain), Icons.Outlined.Domain)
                            }
                        }
                    }
                    ProtocolType.VNC -> {
                        SpaceSwitch(
                            label   = stringResource(R.string.vnc_view_only),
                            checked = vncViewOnly,
                            onCheckedChange = { vncViewOnly = it }
                        )
                    }
                    ProtocolType.SSH -> {
                        SectionDivider(stringResource(R.string.ssh_authentication))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AuthTypeChip(stringResource(R.string.ssh_auth_password), sshAuthType == SshAuthType.PASSWORD, { sshAuthType = SshAuthType.PASSWORD }, Modifier.weight(1f))
                            AuthTypeChip(stringResource(R.string.ssh_auth_key), sshAuthType == SshAuthType.PRIVATE_KEY, { sshAuthType = SshAuthType.PRIVATE_KEY }, Modifier.weight(1f))
                        }
                        AnimatedVisibility(visible = sshAuthType == SshAuthType.PRIVATE_KEY, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                OutlinedTextField(
                                    value = sshPrivateKey, onValueChange = { sshPrivateKey = it },
                                    label = { Text(stringResource(R.string.ssh_private_key), color = CometTail) },
                                    placeholder = { Text("-----BEGIN OPENSSH PRIVATE KEY-----", color = HorizonGray) },
                                    minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PulsarCyan, unfocusedBorderColor = InputBorder,
                                        focusedLabelColor = PulsarCyan, cursorColor = PulsarCyan,
                                        focusedTextColor = StarDust, unfocusedTextColor = StarDust,
                                        focusedContainerColor = InputBg, unfocusedContainerColor = InputBg,
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                SpaceTextField(sshKeyPassphrase, { sshKeyPassphrase = it }, stringResource(R.string.ssh_key_passphrase), Icons.Outlined.Key)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            SpaceButton(
                text    = stringResource(R.string.save),
                onClick = {
                    val base = profile ?: RdpProfile(name = "", host = "", username = "", password = "")
                    onSave(base.copy(
                        name = name.trim(), protocolType = protocolType,
                        host = host.trim(), port = port.toIntOrNull() ?: protocolType.defaultPort,
                        username = username.trim(), password = password,
                        domain = domain.trim(), useNla = useNla,
                        gatewayEnabled = gatewayEnabled && protocolType == ProtocolType.RDP,
                        gatewayHost = gatewayHost.trim(), gatewayPort = gatewayPort.toIntOrNull() ?: 443,
                        gatewayUsername = gatewayUsername.trim(), gatewayPassword = gatewayPassword,
                        gatewayDomain = gatewayDomain.trim(), vncViewOnly = vncViewOnly,
                        sshAuthType = sshAuthType, sshPrivateKey = sshPrivateKey,
                        sshPrivateKeyPassphrase = sshKeyPassphrase,
                    ))
                },
                enabled  = isValid,
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = CometTail)
            }
        }
    )
}

@Composable
private fun SpaceSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = CometTail, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepSpace, checkedTrackColor = PulsarCyan,
                uncheckedThumbColor = CometTail, uncheckedTrackColor = HorizonGray
            )
        )
    }
}

@Composable
private fun ProtocolSelector(selected: ProtocolType, onSelect: (ProtocolType) -> Unit, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.protocol), color = CometTail, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProtocolType.entries.forEach { type ->
                val sel = type == selected
                val color = when (type) {
                    ProtocolType.RDP -> QuantumBlue
                    ProtocolType.VNC -> VoidPurple
                    ProtocolType.SSH -> PlasmaGreen
                }
                Surface(
                    modifier = Modifier.weight(1f).clickable(enabled = enabled) { onSelect(type) },
                    shape  = RoundedCornerShape(12.dp),
                    color  = if (sel) color.copy(alpha = 0.18f) else NebulaSurface,
                    border = BorderStroke(1.dp, if (sel) color else HorizonGray)
                ) {
                    Column(
                        modifier              = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment   = Alignment.CenterHorizontally
                    ) {
                        Icon(protocolIcon(type), null, tint = if (sel) color else CometTail, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(type.label, color = if (sel) color else CometTail, style = MaterialTheme.typography.labelLarge, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        if (!enabled) {
            Text(stringResource(R.string.protocol_locked_hint), color = HorizonGray, style = MaterialTheme.typography.labelSmall)
        }
    }
}

fun protocolIcon(type: ProtocolType): androidx.compose.ui.graphics.vector.ImageVector = when (type) {
    ProtocolType.RDP -> Icons.Outlined.DesktopWindows
    ProtocolType.VNC -> Icons.Outlined.Monitor
    ProtocolType.SSH -> Icons.Outlined.Terminal
}

@Composable
private fun AuthTypeChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = PulsarCyan
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape  = RoundedCornerShape(10.dp),
        color  = if (selected) accent.copy(alpha = 0.15f) else NebulaSurface,
        border = BorderStroke(1.dp, if (selected) accent else HorizonGray)
    ) {
        Text(
            label,
            color = if (selected) accent else CometTail,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun SectionDivider(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = HorizonGray.copy(alpha = 0.35f))
        Text(label, color = PulsarCyan, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp))
        HorizontalDivider(modifier = Modifier.weight(1f), color = HorizonGray.copy(alpha = 0.35f))
    }
}

@Composable
fun SpaceTextField(
    value:           String,
    onValueChange:   (String) -> Unit,
    label:           String,
    icon:            androidx.compose.ui.graphics.vector.ImageVector,
    isPassword:      Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    modifier:        Modifier = Modifier
) {
    OutlinedTextField(
        value         = value,
        onValueChange = onValueChange,
        label         = { Text(label, color = CometTail) },
        leadingIcon   = { Icon(icon, null, tint = PulsarCyan, modifier = Modifier.size(20.dp)) },
        trailingIcon  = if (isPassword && onTogglePassword != null) ({
            IconButton(onClick = onTogglePassword) {
                Icon(
                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    null, tint = CometTail
                )
            }
        }) else null,
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        singleLine    = true,
        modifier      = modifier.fillMaxWidth(),
        colors        = OutlinedTextFieldDefaults.colors(
            focusedBorderColor      = PulsarCyan,
            unfocusedBorderColor    = InputBorder,
            focusedLabelColor       = PulsarCyan,
            cursorColor             = PulsarCyan,
            focusedTextColor        = StarDust,
            unfocusedTextColor      = StarDust,
            focusedContainerColor   = InputBg,
            unfocusedContainerColor = InputBg,
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

// ── Delete Confirm Dialog ─────────────────────────────────────────────────────
@Composable
fun DeleteConfirmDialog(
    profileName: String,
    onConfirm:   () -> Unit,
    onDismiss:   () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = StarfieldSurface,
        shape            = RoundedCornerShape(20.dp),
        icon  = { Icon(Icons.Outlined.Warning, null, tint = SolarFlare, modifier = Modifier.size(40.dp)) },
        title = { Text(stringResource(R.string.delete_confirm_title), color = StarDust, fontWeight = FontWeight.Bold) },
        text  = { Text(stringResource(R.string.delete_confirm_message, profileName), color = CometTail) },
        confirmButton = {
            SpaceButton(stringResource(R.string.delete), onConfirm, ButtonVariant.DANGER, Modifier.fillMaxWidth())
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = CometTail) }
        }
    )
}
