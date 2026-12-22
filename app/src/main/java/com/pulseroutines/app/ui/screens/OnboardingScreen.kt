package com.pulseroutines.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.ui.components.FrostedBackdrop
import com.pulseroutines.app.ui.components.FrostedGlassCard
import com.pulseroutines.app.ui.components.ProfileAvatar
import com.pulseroutines.app.ui.components.RouteInLogoMark
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * Futuristic 4-step animated initial setup guide & profile creator for Route-in.
 * 1. Welcome & Route-in identity
 * 2. Profile creation with EXIF-fixed cropper
 * 3. Permissions checklist (Runtime + Device Admin)
 * 4. Theme, Motion Feel (Performance vs Battery Saver), Haptics & Click Sound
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
    val pagerState = rememberPagerState(pageCount = { 4 })

    var name by remember(userProfile.name) { mutableStateOf(userProfile.name) }
    var bio by remember(userProfile.bio) { mutableStateOf(userProfile.bio) }
    var contact by remember(userProfile.emailOrPhone) { mutableStateOf(userProfile.emailOrPhone) }

    FrostedBackdrop(parallaxFraction = pagerState.currentPage + pagerState.currentPageOffsetFraction) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: brand pill + Skip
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
                    RouteInLogoMark(size = 22.dp, animated = false)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Route-in Setup", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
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

            // Animated horizontal pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val alpha = (1f - pageOffset * 0.45f).coerceIn(0.45f, 1f)
                val scale = (1f - pageOffset * 0.08f).coerceIn(0.88f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                            translationX = (page - pagerState.currentPage - pagerState.currentPageOffsetFraction) * 32f
                        }
                        .padding(horizontal = 20.dp)
                ) {
                    when (page) {
                        0 -> WelcomeStep()
                        1 -> ProfileStep(
                            photoPath = userProfile.photoPath,
                            name = name,
                            bio = bio,
                            contact = contact,
                            onNameChange = { name = it },
                            onBioChange = { bio = it },
                            onContactChange = { contact = it },
                            onPickPhoto = onPickProfilePhoto
                        )
                        2 -> PermissionsStep(
                            isDeviceAdminActive = isDeviceAdminActive,
                            granted = permissionsGrantedMap,
                            onRequestAll = onRequestAllPermissions,
                            onEnableAdmin = onEnableDeviceAdmin
                        )
                        else -> FeelStep(
                            settings = settings,
                            onSelectTheme = onSelectTheme,
                            onSelectPerformanceMode = onSelectPerformanceMode,
                            onToggleHaptics = onToggleHaptics,
                            onToggleClickSound = onToggleClickSound
                        )
                    }
                }
            }

            // Bottom progress indicator + navigation buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val active = pagerState.currentPage == idx
                        val width by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "dotW"
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) glass.coralBg else colors.outline,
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
                                .bouncyClick {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.onSurface)
                        }
                    }

                    val isLast = pagerState.currentPage == 3
                    Button(
                        onClick = {
                            if (pagerState.currentPage == 1) {
                                onSaveProfile(userProfile.copy(name = name, bio = bio, emailOrPhone = contact))
                            }
                            if (isLast) {
                                onSaveProfile(userProfile.copy(name = name, bio = bio, emailOrPhone = contact))
                                onComplete()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLast) glass.coralBg else glass.inkTileBg,
                            contentColor = if (isLast) glass.coralFg else glass.inkTileFg
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Text(
                            text = if (isLast) "Launch Route-in" else "Continue",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        RouteInLogoMark(size = 104.dp, animated = true)
        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = "Welcome to\nRoute-in",
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Your phone, effortlessly automated. Private, local-first, and tuned for 120Hz fluidity.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            FeatureRow(Icons.Rounded.AutoAwesome, "Boolean IF → THEN Logic", "Combine conditions with AND / OR chains (A AND B OR C) plus unlimited actions.")
            Spacer(modifier = Modifier.height(12.dp))
            FeatureRow(Icons.Rounded.Bluetooth, "Real Device Pickers", "Fetches your actual paired Bluetooth devices, dual-SIM cards, Wi-Fi & Android Auto.")
            Spacer(modifier = Modifier.height(12.dp))
            FeatureRow(Icons.Rounded.Security, "Encrypted & Local-First", "Profiles, contacts & SMS secrets stay inside Android Keystore AES-256-GCM.")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "4 quick steps • takes under 30 seconds",
            style = MaterialTheme.typography.labelSmall,
            color = glass.coralBg
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, subtitle: String) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(glass.coralBg.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileStep(
    photoPath: String,
    name: String,
    bio: String,
    contact: String,
    onNameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onContactChange: (String) -> Unit,
    onPickPhoto: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Create Your Profile", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
        Text(
            "Stored securely on this phone only. Add a photo with built-in crop & rotate.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))

        Box(modifier = Modifier.bouncyClick(onClick = onPickPhoto)) {
            ProfileAvatar(photoPath = photoPath, name = name, size = 104.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(glass.coralBg)
                    .border(2.dp, colors.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Pick photo", tint = glass.coralFg, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Tap to choose & crop upright photo", style = MaterialTheme.typography.labelSmall, color = glass.coralBg)

        Spacer(modifier = Modifier.height(20.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Your Name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = onBioChange,
                label = { Text("Short bio / tag (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = contact,
                onValueChange = onContactChange,
                label = { Text("Contact phone / email (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    isDeviceAdminActive: Boolean,
    granted: Map<String, Boolean>,
    onRequestAll: () -> Unit,
    onEnableAdmin: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val items = listOf(
        Triple(Icons.Rounded.NotificationsActive, "Notifications", "Routine alerts & 3-day update check"),
        Triple(Icons.Rounded.Bluetooth, "Bluetooth", "Fetch real paired car & earbud devices"),
        Triple(Icons.Rounded.SimCard, "Phone / SIMs", "Detect SIM 1 / SIM 2 & call state"),
        Triple(Icons.Rounded.LocationOn, "Location", "Wi-Fi SSID discovery & Lost Mode GPS"),
        Triple(Icons.Rounded.Sms, "SMS", "Secret passphrase rescue trigger & reply"),
        Triple(Icons.Rounded.Mic, "Microphone", "Voice note vault recordings"),
        Triple(Icons.Rounded.CameraAlt, "Camera", "Flashlight & private video capture"),
        Triple(Icons.Rounded.Sensors, "Activity / Sensors", "Step detector & motion triggers")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Permissions Hub", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
        Text(
            "Grant access once so Route-in can fetch your real devices & run routines automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            items.forEachIndexed { idx, (icon, label, desc) ->
                val isOk = granted[label] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = if (isOk) glass.coralBg else colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(desc, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    if (isOk) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                    }
                }
                if (idx != items.lastIndex) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(glass.subtleDivider))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onRequestAll,
            shape = RoundedCornerShape(99.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Grant All Runtime Permissions")
        }

        Spacer(modifier = Modifier.height(8.dp))

        FrostedGlassCard(onClick = onEnableAdmin, contentPadding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = glass.coralBg)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isDeviceAdminActive) "Force-Lock Admin Active" else "Optional: Enable Force-Lock Admin",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text("Only requests screen lock (<force-lock />) — zero wipe rights.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FeelStep(
    settings: AppSettingsPrefs,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleClickSound: (Boolean) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Tune Your Feel", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
        Text(
            "Customize look, touch haptics, and battery preference. You can change these anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Theme", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(colors.background)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                    .padding(4.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = settings.themeMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) glass.inkTileBg else Color.Transparent)
                            .bouncyClick { onSelectTheme(mode) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) glass.inkTileFg else colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Motion Mode", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PerformanceMode.entries.forEach { mode ->
                    val selected = settings.performanceMode == mode
                    val bg by animateColorAsState(if (selected) glass.coralBg else colors.background, label = "pmBg")
                    val fg by animateColorAsState(if (selected) glass.coralFg else colors.onSurface, label = "pmFg")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bg)
                            .border(1.dp, if (selected) glass.coralBg else glass.glassBorder, RoundedCornerShape(18.dp))
                            .bouncyClick { onSelectPerformanceMode(mode) }
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = if (mode == PerformanceMode.PERFORMANCE) Icons.Rounded.Speed else Icons.Rounded.BatterySaver,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(mode.displayName, style = MaterialTheme.typography.labelLarge, color = fg)
                        Text(
                            text = if (mode == PerformanceMode.PERFORMANCE) "Full shimmer & bounce" else "Minimal animations",
                            style = MaterialTheme.typography.labelSmall,
                            color = fg.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Haptic feedback", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text("Crisp vibration ticks on taps & switches", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Switch(checked = settings.hapticsEnabled, onCheckedChange = onToggleHaptics)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(glass.subtleDivider))
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Click sounds", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text("Subtle system tap feedback sounds", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Switch(checked = settings.clickSoundEnabled, onCheckedChange = onToggleClickSound)
            }
        }
    }
}
