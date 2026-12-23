package com.pulseroutines.app.ui.components

import android.graphics.BitmapFactory
import android.view.SoundEffectConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.LightRenderStyle
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class MotionConfig(
    val hapticsEnabled: Boolean = true,
    val clickSoundEnabled: Boolean = true,
    val batterySaver: Boolean = false
)

val LocalMotionConfig = staticCompositionLocalOf { MotionConfig() }

@Composable
fun Modifier.bouncyClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.94f,
    hapticType: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val motion = LocalMotionConfig.current

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !motion.batterySaver) scaleDown else 1f,
        animationSpec = if (motion.batterySaver) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "bouncyScale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null
        ) {
            if (motion.hapticsEnabled) {
                haptics.performHapticFeedback(hapticType)
            }
            if (motion.clickSoundEnabled) {
                view.playSoundEffect(SoundEffectConstants.CLICK)
            }
            onClick()
        }
}

/**
 * Minimal ambient light backdrop obeying user's LightRenderStyle (Smooth / Bands / Off)
 * and Glow Intensity slider.
 */
@Composable
fun FrostedBackdrop(
    modifier: Modifier = Modifier,
    parallaxFraction: Float = 0f,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.canvas)
    ) {
        if (!motion.batterySaver && glass.lightStyle != LightRenderStyle.OFF && glass.glowIntensity > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shiftX = (parallaxFraction.coerceIn(0f, 2f) - 0.5f) * size.width * 0.14f
                when (glass.lightStyle) {
                    LightRenderStyle.SMOOTH -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.canvasOrbA, Color.Transparent),
                                center = Offset(size.width * 0.92f - shiftX, size.height * 0.18f),
                                radius = size.minDimension * 0.95f
                            ),
                            radius = size.minDimension * 0.95f,
                            center = Offset(size.width * 0.92f - shiftX, size.height * 0.18f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.canvasOrbB, Color.Transparent),
                                center = Offset(size.width * 0.08f + shiftX, size.height * 0.58f),
                                radius = size.minDimension * 0.80f
                            ),
                            radius = size.minDimension * 0.80f,
                            center = Offset(size.width * 0.08f + shiftX, size.height * 0.58f)
                        )
                    }
                    LightRenderStyle.BANDS -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    glass.canvasOrbA,
                                    Color.Transparent,
                                    glass.canvasOrbB,
                                    Color.Transparent
                                ),
                                start = Offset(-shiftX, 0f),
                                end = Offset(size.width - shiftX, size.height)
                            )
                        )
                    }
                    LightRenderStyle.OFF -> Unit
                }
            }
        }
        content()
    }
}

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LocalGlassPalette.current.cardRadius),
    containerColor: Color = LocalGlassPalette.current.glassSurface,
    borderColor: Color = LocalGlassPalette.current.glassBorder,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickMod = if (onClick != null) Modifier.bouncyClick(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Stacked frosted-glass container matching the attached reference photos:
 * one crisp rounded outer shell with thin internal dividers between stacked rows.
 */
@Composable
fun StackedGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(glass.cardRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.glassSurface)
            .border(1.dp, glass.glassBorder, shape),
        content = content
    )
}

@Composable
fun StackedDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalGlassPalette.current.subtleDivider)
    )
}

/**
 * Single row inside a StackedGroupCard with rounded colored icon badge, title, subtitle, and chevron.
 */
@Composable
fun StackedSettingsRow(
    icon: ImageVector,
    iconBg: Color = LocalGlassPalette.current.badgeBlue,
    title: String,
    subtitle: String,
    outlinedIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassPalette.current
    val useMonoLine = glass.isMono
    val monoTint = if (glass.isDark) Color.White else Color(0xFF141416)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClick(scaleDown = 0.985f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (useMonoLine) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        color = monoTint.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = outlinedIcon ?: icon,
                    contentDescription = null,
                    tint = monoTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun MinimalTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(42.dp)
                .clip(CircleShape)
                .background(glass.glassSurface)
                .border(1.dp, glass.glassBorder, CircleShape)
                .bouncyClick(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = colors.onBackground,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackground,
            modifier = Modifier.align(Alignment.Center)
        )
        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                trailing()
            }
        }
    }
}

/**
 * Small crisp (i) button placed next to settings/toggles to explain what each control does.
 */
@Composable
fun InfoTooltipButton(
    title: String,
    explanation: String,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .bouncyClick(scaleDown = 0.84f) { open = true },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = "Info about $title",
            tint = colors.onSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(explanation, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Got it") }
            }
        )
    }
}

/**
 * Gradient-bordered selectable pill chip matching the attached Settings & Theme photos.
 */
@Composable
fun GradientBorderChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val borderMod = if (selected) {
        Modifier.border(width = 1.6.dp, brush = glass.accentBrush, shape = RoundedCornerShape(99.dp))
    } else {
        Modifier.border(width = 1.dp, color = glass.glassBorder, shape = RoundedCornerShape(99.dp))
    }
    val bg by animateColorAsState(
        targetValue = if (selected) glass.glassSurfaceElevated else Color.Transparent,
        animationSpec = tween(160),
        label = "chipBg"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .then(borderMod)
            .bouncyClick(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun RouteInLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animated: Boolean = true,
    petalColor: Color = Color(0xFF141413),
    coreColor: Color = LocalGlassPalette.current.coralBg,
    backgroundColor: Color = Color(0xFFECECEB)
) {
    val motion = LocalMotionConfig.current
    val shouldAnimate = animated && !motion.batterySaver

    val rotation: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "routeInLogo")
        rotation = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "logoRotate"
        ).value
    } else {
        rotation = 0f
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(backgroundColor)
            .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension * 0.44f
            val innerR = this.size.minDimension * 0.30f
            val strokeW = (this.size.minDimension * 0.068f).coerceAtLeast(1.8f)

            // Dotted outer ring
            rotate(degrees = rotation, pivot = Offset(cx, cy)) {
                val dots = 24
                for (i in 0 until dots) {
                    val angle = Math.toRadians((i * (360.0 / dots)))
                    val dx = cx + outerR * kotlin.math.cos(angle).toFloat()
                    val dy = cy + outerR * kotlin.math.sin(angle).toFloat()
                    drawCircle(
                        color = if (i == 0 && animated) coreColor else petalColor,
                        radius = strokeW * 0.46f,
                        center = Offset(dx, dy)
                    )
                }
            }

            // Bold clockwise inner arc
            drawArc(
                color = petalColor,
                startAngle = 25f,
                sweepAngle = 310f,
                useCenter = false,
                topLeft = Offset(cx - innerR, cy - innerR),
                size = Size(innerR * 2f, innerR * 2f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokeW,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )

            // Clock hands inside
            drawLine(
                color = petalColor,
                start = Offset(cx - innerR * 0.34f, cy - innerR * 0.08f),
                end = Offset(cx, cy + innerR * 0.14f),
                strokeWidth = strokeW,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawLine(
                color = petalColor,
                start = Offset(cx, cy + innerR * 0.14f),
                end = Offset(cx + innerR * 0.44f, cy - innerR * 0.18f),
                strokeWidth = strokeW,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

@Composable
fun ProfileAvatar(
    photoPath: String,
    name: String,
    size: Dp = 44.dp,
    showAccentRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val bitmap = remember(photoPath) {
        if (photoPath.isBlank()) null
        else runCatching {
            val file = File(photoPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
    }
    val ringModifier = if (showAccentRing) {
        Modifier
            .size(size)
            .clip(CircleShape)
            .border(width = 2.dp, brush = glass.accentBrush, shape = CircleShape)
            .padding(2.5.dp)
    } else {
        Modifier.size(size)
    }

    Box(modifier = modifier.then(ringModifier), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            val initials = name.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "R" }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(glass.inkTileBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.inkTileFg
                )
            }
        }
    }
}

data class FloatingTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

/** Unified 3-tab floating island: Home | Routines | Focus-in */
val MainNavTabs = listOf(
    FloatingTab("home", "Home", Icons.Rounded.Home),
    FloatingTab("routines", "Routines", Icons.Rounded.Tune),
    FloatingTab("focus", "Focus-in", Icons.Rounded.Shield)
)

@Composable
fun FloatingGlassNavBar(
    currentPage: Int,
    pagerOffsetFraction: Float,
    scrollSignal: Float,
    onSelectPage: (Int) -> Unit,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val motion = LocalMotionConfig.current
    val tabs = remember { MainNavTabs }

    val continuousPage = (currentPage + pagerOffsetFraction).coerceIn(0f, (tabs.size - 1).toFloat())

    val glowAlpha = if (motion.batterySaver || glass.lightStyle == LightRenderStyle.OFF) 0f else {
        val scrollWave = (sin((scrollSignal / 360f) * PI).let { kotlin.math.abs(it) }).toFloat()
        ((0.18f + 0.24f * scrollWave + 0.16f * kotlin.math.abs(pagerOffsetFraction)) * glass.glowIntensity)
            .coerceIn(0f, 0.50f)
    }

    val shimmerProgress = if (motion.batterySaver) 0.5f else {
        val combined = (scrollSignal / 900f) + (continuousPage * 0.45f)
        combined - kotlin.math.floor(combined)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(glass.navPillBg)
                .drawWithContent {
                    drawContent()
                    if (!motion.batterySaver && glowAlpha > 0.02f) {
                        val sweepX = (-size.width * 0.35f) + (size.width * 1.7f * shimmerProgress)
                        val bandWidth = size.width * 0.42f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = glowAlpha * 0.45f),
                                    glass.coralBg.copy(alpha = glowAlpha * 0.32f),
                                    glass.accentSecondary.copy(alpha = glowAlpha * 0.22f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - bandWidth / 2f, 0f),
                                end = Offset(sweepX + bandWidth / 2f, size.height)
                            )
                        )
                    }
                }
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            glass.coralBg.copy(alpha = if (motion.batterySaver) 0.06f else glowAlpha * 0.65f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    ),
                    shape = RoundedCornerShape(99.dp)
                )
                .padding(6.dp)
        ) {
            val slotWidthPx = constraints.maxWidth.toFloat() / tabs.size.toFloat()
            val slotWidthDp = maxWidth / tabs.size

            val stretchFactor = if (motion.batterySaver) 1f else {
                1f + 0.10f * kotlin.math.abs(pagerOffsetFraction)
            }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (continuousPage * slotWidthPx).roundToInt(),
                            y = 0
                        )
                    }
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = stretchFactor
                        scaleY = if (motion.batterySaver) 1f else (1f - 0.04f * kotlin.math.abs(pagerOffsetFraction))
                    }
                    .clip(RoundedCornerShape(99.dp))
                    .background(glass.navActiveBg)
            )

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { index, tab ->
                    val distance = kotlin.math.abs(continuousPage - index).coerceIn(0f, 1f)
                    val selected = distance < 0.5f
                    val fg by animateColorAsState(
                        targetValue = if (selected) glass.navActiveFg else glass.navInactiveFg,
                        animationSpec = tween(durationMillis = if (motion.batterySaver) 80 else 180),
                        label = "tabFg"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected && !motion.batterySaver) 1.08f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabIconScale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .bouncyClick(
                                scaleDown = 0.90f,
                                hapticType = HapticFeedbackType.LongPress
                            ) { onSelectPage(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = fg,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        // Standalone Accent Gradient Circular "+" Action Button
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(glass.accentBrush)
                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .bouncyClick(
                    scaleDown = 0.86f,
                    hapticType = HapticFeedbackType.LongPress,
                    onClick = onCreateClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create routine",
                tint = glass.coralFg,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
