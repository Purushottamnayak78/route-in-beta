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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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

/**
 * Tactile spring-bouncy press scale modifier inspired by smooth 120Hz mobile interfaces.
 * Honors user preferences for haptics, click sound, and Battery Saver mode.
 */
@Composable
fun Modifier.bouncyClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.93f,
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
            tween(durationMillis = 80)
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
 * Soft frosted-glass ambient backdrop with subtle terracotta/light diffuser orbs.
 * Automatically shifts subtly as the user scrolls pages; dims in Battery Saver mode.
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
        if (!motion.batterySaver) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shiftX = (parallaxFraction.coerceIn(0f, 2f) - 0.5f) * size.width * 0.14f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.canvasOrbA, Color.Transparent),
                        center = Offset(size.width * 0.86f - shiftX, size.height * 0.14f),
                        radius = size.minDimension * 0.78f
                    ),
                    radius = size.minDimension * 0.78f,
                    center = Offset(size.width * 0.86f - shiftX, size.height * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.canvasOrbB, Color.Transparent),
                        center = Offset(size.width * 0.14f + shiftX, size.height * 0.54f),
                        radius = size.minDimension * 0.68f
                    ),
                    radius = size.minDimension * 0.68f,
                    center = Offset(size.width * 0.14f + shiftX, size.height * 0.54f)
                )
            }
        }
        content()
    }
}

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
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
            .size(24.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant.copy(alpha = 0.65f))
            .bouncyClick(scaleDown = 0.84f) { open = true },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = "Info about $title",
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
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
 * Minimal geometric 6-petal rosette logo inspired by Claude / ChatGPT marks.
 */
@Composable
fun RouteInLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animated: Boolean = true,
    petalColor: Color = Color(0xFFF5F3EF),
    coreColor: Color = Color(0xFFF26649),
    backgroundColor: Color = Color(0xFF141413)
) {
    val motion = LocalMotionConfig.current
    val shouldAnimate = animated && !motion.batterySaver

    val rotation: Float
    val pulse: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "routeInLogo")
        rotation = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "logoRotate"
        ).value
        pulse = infinite.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "logoPulse"
        ).value
    } else {
        rotation = 0f
        pulse = 1f
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(backgroundColor)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val petalW = this.size.minDimension * 0.22f
            val petalH = this.size.minDimension * 0.44f
            val offsetDist = this.size.minDimension * 0.19f

            rotate(degrees = rotation, pivot = Offset(cx, cy)) {
                for (i in 0 until 6) {
                    rotate(degrees = i * 60f, pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = petalColor,
                            topLeft = Offset(cx - petalW / 2f, cy - offsetDist - petalH / 2f),
                            size = Size(petalW, petalH),
                            cornerRadius = CornerRadius(petalW / 2f, petalW / 2f)
                        )
                    }
                }
            }
            drawCircle(
                color = backgroundColor,
                radius = this.size.minDimension * 0.17f * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = coreColor,
                radius = this.size.minDimension * 0.12f * pulse,
                center = Offset(cx, cy)
            )
        }
    }
}

@Composable
fun ProfileAvatar(
    photoPath: String,
    name: String,
    size: Dp = 44.dp,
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
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Profile photo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, glass.glassBorder, CircleShape)
        )
    } else {
        val initials = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "R" }
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(glass.inkTileBg)
                .border(1.5.dp, glass.glassBorder, CircleShape),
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

data class FloatingTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

val MainNavTabs = listOf(
    FloatingTab("home", "Home", Icons.Rounded.Home),
    FloatingTab("routines", "Routines", Icons.Rounded.Tune),
    FloatingTab("history", "History", Icons.Rounded.History)
)

/**
 * Floating frosted-obsidian island pill (Home | Routines | History) + standalone coral "+" FAB.
 * Features:
 * - Elastic gliding white active pill synced continuously to HorizontalPager position
 * - Liquid-light frosted shimmer band passing smoothly through the glass while scrolling
 */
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

    val glowAlpha = if (motion.batterySaver) 0f else {
        val scrollWave = (sin((scrollSignal / 360f) * PI).let { kotlin.math.abs(it) }).toFloat()
        (0.18f + 0.24f * scrollWave + 0.16f * kotlin.math.abs(pagerOffsetFraction)).coerceIn(0.16f, 0.48f)
    }

    val shimmerProgress = if (motion.batterySaver) 0.5f else {
        val combined = (scrollSignal / 900f) + (continuousPage * 0.35f)
        combined - kotlin.math.floor(combined)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(glass.navPillBg)
                .drawWithContent {
                    drawContent()
                    if (!motion.batterySaver) {
                        val sweepX = (-size.width * 0.35f) + (size.width * 1.7f * shimmerProgress)
                        val bandWidth = size.width * 0.42f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = glowAlpha * 0.48f),
                                    glass.coralBg.copy(alpha = glowAlpha * 0.30f),
                                    Color.White.copy(alpha = glowAlpha * 0.24f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - bandWidth / 2f, 0f),
                                end = Offset(sweepX + bandWidth / 2f, size.height)
                            )
                        )
                        // Subtle top specular glass rim
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.26f),
                                    glass.coralBg.copy(alpha = 0.20f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.1f, 1.5f),
                            end = Offset(size.width * 0.9f, 1.5f),
                            strokeWidth = 2.5f
                        )
                    }
                }
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (motion.batterySaver) 0.10f else 0.20f),
                            glass.coralBg.copy(alpha = if (motion.batterySaver) 0.04f else glowAlpha * 0.45f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = RoundedCornerShape(99.dp)
                )
                .padding(6.dp)
        ) {
            val slotWidthPx = constraints.maxWidth.toFloat() / tabs.size.toFloat()
            val slotWidthDp = maxWidth / tabs.size

            // Elastic gliding white indicator pill
            val stretchFactor = if (motion.batterySaver) 1f else {
                1f + 0.12f * kotlin.math.abs(pagerOffsetFraction)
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
                        targetValue = if (selected && !motion.batterySaver) 1.12f else 0.96f,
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
                                scaleDown = 0.89f,
                                hapticType = HapticFeedbackType.LongPress
                            ) { onSelectPage(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = fg,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        // Standalone Coral Circular "+" Action Button
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(glass.coralBg, glass.coralBg.copy(alpha = 0.88f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .bouncyClick(
                    scaleDown = 0.85f,
                    hapticType = HapticFeedbackType.LongPress,
                    onClick = onCreateClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create routine",
                tint = glass.coralFg,
                modifier = Modifier.size(29.dp)
            )
        }
    }
}
