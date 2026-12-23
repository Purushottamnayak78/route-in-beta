package com.pulseroutines.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.ui.components.FrostedBackdrop
import com.pulseroutines.app.ui.components.ProfileAvatar
import com.pulseroutines.app.ui.components.RouteInLogoMark
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Refreshed 5-step Motion-Graphics Initial Setup Walkthrough for Route-in + Focus-in.
 * Features continuous orbiting ambient geometry, flowing page-synced ribbons, spring-physics
 * hero choreography, live mini theme preview, and clear step-by-step guidance.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    userProfile: UserProfile,
    settings: AppSettingsPrefs,
    isDeviceAdminActive: Boolean,
    permissionsGrantedMap: Map<String, Boolean>,
    onPickProfilePhoto: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onRequestAllPermissions: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleClickSound: (Boolean) -> Unit,
    onComplete: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 5 })
    val scrollProgress = pagerState.currentPage + pagerState.currentPageOffsetFraction

    var name by remember(userProfile.name) { mutableStateOf(userProfile.name) }
    var bio by remember(userProfile.bio) { mutableStateOf(userProfile.bio) }
    var contact by remember(userProfile.emailOrPhone) { mutableStateOf(userProfile.emailOrPhone) }

    val motion = rememberInfiniteTransition(label = "onboardingMotion")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val pulse by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    FrostedBackdrop(parallaxFraction = scrollProgress) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Continuous motion-graphics ribbon + orbiting particles behind pages
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Flowing sine energy ribbon morphing smoothly between pages
                val ribbon = Path().apply {
                    val baseY = h * (0.28f + 0.04f * sin(scrollProgress * 1.4f))
                    moveTo(0f, baseY)
                    val steps = 40
                    for (i in 1..steps) {
                        val x = w * i / steps
                        val y = baseY + sin(phase + i * 0.24f + scrollProgress * 1.8f) * 34f
                        lineTo(x, y)
                    }
                }
                drawPath(
                    path = ribbon,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            glass.coralBg.copy(alpha = 0.20f),
                            colors.primary.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Orbiting subtle glowing nodes
                for (i in 0 until 6) {
                    val angle = phase * (if (i % 2 == 0) 1f else -0.8f) + i * 1.05f + scrollProgress * 0.9f
                    val rx = w * (0.28f + (i % 3) * 0.12f)
                    val ry = h * (0.14f + (i % 2) * 0.18f)
                    val cx = w * 0.5f + cos(angle) * rx
                    val cy = h * 0.34f + sin(angle) * ry
                    drawCircle(
                        color = (if (i % 2 == 0) glass.coralBg else colors.primary).copy(alpha = 0.18f + 0.10f * pulse),
                        radius = (5f + (i % 3) * 3f).dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top bar: brand pill + animated step label + Skip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(glass.glassSurface)
                            .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RouteInLogoMark(size = 22.dp, animated = true)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Step ${pagerState.currentPage + 1} of 5",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                    }

                    TextButton(
                        onClick = {
                            onSaveProfile(userProfile.copy(name = name, bio = bio, emailOrPhone = contact))
                            onComplete()
                        }
                    ) {
                        Text("Skip", color = colors.onSurfaceVariant)
                    }
                }

                // Morphing 3D-feel HorizontalPager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { page ->
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                    val signed = (page - pagerState.currentPage - pagerState.currentPageOffsetFraction)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = (1f - pageOffset * 0.55f).coerceIn(0.35f, 1f)
                                val scale = (1f - pageOffset * 0.10f).coerceIn(0.86f, 1f)
                                scaleX = scale
                                scaleY = scale
                                translationX = signed * 48f
                                rotationY = signed * -6f
                            }
                            .padding(horizontal = 20.dp)
                    ) {
                        when (page) {
                            0 -> MotionWelcomeStep(phase, pulse)
                            1 -> MotionProfileStep(
                                photoPath = userProfile.photoPath,
                                name = name,
                                bio = bio,
                                contact = contact,
                                pulse = pulse,
                                onNameChange = { name = it },
                                onBioChange = { bio = it },
                                onContactChange = { contact = it },
                                onPickPhoto = onPickProfilePhoto
                            )
                            2 -> MotionPermissionsStep(
                                isDeviceAdminActive = isDeviceAdminActive,
                                granted = permissionsGrantedMap,
                                onRequestAll = onRequestAllPermissions,
                                onEnableAdmin = onEnableDeviceAdmin
                            )
                            3 -> MotionThemeFeelStep(
                                settings = settings,
                                onSelectTheme = onSelectTheme,
                                onSelectPerformanceMode = onSelectPerformanceMode,
                                onToggleHaptics = onToggleHaptics,
                                onToggleClickSound = onToggleClickSound
                            )
                            else -> MotionReadyStep(pulse = pulse, name = name)
                        }
                    }
                }

                // Bottom elastic progress dots + Next / Launch buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { idx ->
                            val active = pagerState.currentPage == idx
                            val width by animateDpAsState(
                                targetValue = if (active) 30.dp else 8.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "dotW"
                            )
                            val color by animateColorAsState(
                                targetValue = if (active) glass.coralBg else colors.outline.copy(alpha = 0.5f),
                                label = "dotColor"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(color)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(glass.glassSurface)
                                    .border(1.dp, glass.glassBorder, CircleShape)
                                    .bouncyClick { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.onSurface)
                            }
                        }

                        Button(
                            onClick = {
                                if (pagerState.currentPage == 1) {
                                    onSaveProfile(userProfile.copy(name = name, bio = bio, emailOrPhone = contact))
                                }
                                if (pagerState.currentPage < 4) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                } else {
                                    onSaveProfile(userProfile.copy(name = name, bio = bio, emailOrPhone = contact))
                                    onComplete()
                                }
                            },
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = glass.coralBg, contentColor = glass.coralFg),
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) {
                            Text(
                                text = when (pagerState.currentPage) {
                                    0 -> "Start walkthrough"
                                    4 -> "Launch Route-in"
                                    else -> "Continue"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = if (pagerState.currentPage == 4) Icons.Rounded.RocketLaunch else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MotionWelcomeStep(phase: Float, pulse: Float) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(glass.coralBg.copy(alpha = 0.08f + 0.06f * pulse), radius = 104.dp.toPx() * (0.94f + 0.06f * pulse), center = c)
                drawCircle(
                    color = glass.coralBg.copy(alpha = 0.30f),
                    radius = 84.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = colors.primary.copy(alpha = 0.25f),
                    radius = 66.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
            RouteInLogoMark(size = 86.dp, animated = true)

            // Floating feature chips orbiting hero emblem
            FloatingHeroPill(
                label = "IF → THEN",
                modifier = Modifier.offset {
                    IntOffset((sin(phase) * 14).roundToInt() - 190, (cos(phase) * 10).roundToInt() - 140)
                }
            )
            FloatingHeroPill(
                label = "Focus-in",
                modifier = Modifier.offset {
                    IntOffset((cos(phase + 1.5f) * 14).roundToInt() + 185, (sin(phase + 1.5f) * 12).roundToInt() + 125)
                }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Meet Route-in",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Automate everything with multi-sensor routines & lock distractions with strict Focus-in schedules — all in one sleek suite.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FloatingHeroPill(label: String, modifier: Modifier = Modifier) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(glass.glassSurface)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onSurface)
    }
}

@Composable
private fun MotionProfileStep(
    photoPath: String,
    name: String,
    bio: String,
    contact: String,
    pulse: Float,
    onNameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onContactChange: (String) -> Unit,
    onPickPhoto: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(134.dp)) {
                drawCircle(
                    color = glass.coralBg.copy(alpha = 0.20f + 0.14f * pulse),
                    radius = (58 + 6 * pulse).dp.toPx(),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            ProfileAvatar(
                photoPath = photoPath,
                name = name,
                size = 98.dp,
                showAccentRing = true,
                modifier = Modifier.bouncyClick(onClick = onPickPhoto)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(glass.coralBg.copy(alpha = 0.15f))
                .bouncyClick(onClick = onPickPhoto)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (photoPath.isBlank()) "Add profile photo" else "Change photo", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("Personalize your hub", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.onBackground)
        Text("Encrypted locally with AES-256.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))

        StackedGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = onNameChange, label = { Text("Your name") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = onBioChange, label = { Text("Short note / bio") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = onContactChange, label = { Text("Emergency phone (Lost Mode)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun MotionPermissionsStep(
    isDeviceAdminActive: Boolean,
    granted: Map<String, Boolean>,
    onRequestAll: () -> Unit,
    onEnableAdmin: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val doneCount = granted.values.count { it } + if (isDeviceAdminActive) 1 else 0
    val totalCount = granted.size + 1

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Power up your shields", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.onBackground)
        Text("$doneCount / $totalCount enabled • You can finish any remaining item in Settings later.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Spacer(modifier = Modifier.height(14.dp))

        StackedGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRequestAll, shape = RoundedCornerShape(99.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Grant SMS, GPS, Camera, Mic, BT & SIM")
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surfaceVariant.copy(alpha = 0.5f)).bouncyClick(onClick = onEnableAdmin).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (isDeviceAdminActive) Icons.Rounded.CheckCircle else Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = if (isDeviceAdminActive) Color(0xFF16A34A) else glass.coralBg, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Force-Lock & Uninstall Guard", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(if (isDeviceAdminActive) "Active" else "Tap to enable minimal Device Admin", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            StackedDivider()
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Android 13–15 Tip: Restricted Settings", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
                Text(
                    "When enabling Accessibility or Notification Access later, if a switch says \"Restricted\", open App Info → ⋮ → Allow restricted settings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MotionThemeFeelStep(
    settings: AppSettingsPrefs,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleClickSound: (Boolean) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Tune your look & feel", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.onBackground)
        Text("Watch the live card react instantly.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Spacer(modifier = Modifier.height(14.dp))

        // Live preview card
        StackedGroupCard {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                RouteInLogoMark(size = 38.dp, animated = true)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live Preview • ${settings.themeMode.displayName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    Text("120Hz springs • ${settings.performanceMode.displayName}", style = MaterialTheme.typography.labelSmall, color = glass.coralBg)
                }
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = glass.coralBg)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.BLACK).forEach { mode ->
                val selected = settings.themeMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) glass.coralBg else glass.glassSurface)
                        .border(1.dp, if (selected) glass.coralBg else glass.glassBorder, RoundedCornerShape(14.dp))
                        .bouncyClick { onSelectTheme(mode) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(mode.displayName, style = MaterialTheme.typography.labelLarge, color = if (selected) glass.coralFg else colors.onSurface)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        StackedGroupCard {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("120Hz bouncy motion", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                Switch(
                    checked = settings.performanceMode == PerformanceMode.PERFORMANCE,
                    onCheckedChange = { onSelectPerformanceMode(if (it) PerformanceMode.PERFORMANCE else PerformanceMode.BATTERY_SAVER) }
                )
            }
            StackedDivider()
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Haptics", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                Switch(checked = settings.hapticsEnabled, onCheckedChange = onToggleHaptics)
            }
            StackedDivider()
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Click sounds", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                Switch(checked = settings.clickSoundEnabled, onCheckedChange = onToggleClickSound)
            }
        }
    }
}

@Composable
private fun MotionReadyStep(pulse: Float, name: String) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(136.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(Color(0xFF16A34A).copy(alpha = 0.14f + 0.10f * pulse), radius = (58 + 8 * pulse).dp.toPx())
                drawCircle(Color(0xFF16A34A).copy(alpha = 0.45f), radius = 50.dp.toPx(), style = Stroke(width = 2.dp.toPx()))
            }
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(64.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (name.isBlank()) "You're all set!" else "Ready, $name!",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
        )
        Spacer(modifier = Modifier.height(14.dp))
        StackedGroupCard(modifier = Modifier.fillMaxWidth()) {
            ReadyRow(Icons.Rounded.AutoAwesome, "Route-in Automations", "Multi-sensor triggers & Discovery templates synced")
            StackedDivider()
            ReadyRow(Icons.Rounded.Shield, "Focus-in Shield", "Locked running schedules & system guards")
            StackedDivider()
            ReadyRow(Icons.Rounded.SystemUpdate, "Morning Auto-Update ON", "Checks & updates automatically every morning")
        }
    }
}

@Composable
private fun ReadyRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}
