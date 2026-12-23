package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.CardCornerStyle
import com.pulseroutines.app.domain.model.LightPreset
import com.pulseroutines.app.domain.model.LightRenderStyle
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ScreenTransitionStyle
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.ui.components.GradientBorderChip
import com.pulseroutines.app.ui.components.InfoTooltipButton
import com.pulseroutines.app.ui.components.MinimalTopBar
import com.pulseroutines.app.ui.components.RouteInLogoMark
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette

/**
 * Refined Theme & Colors screen nested inside Settings,
 * directly matching the third attached reference photo with live preview & full user control.
 */
@Composable
fun ThemeColorsScreen(
    settings: AppSettingsPrefs,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectTransition: (ScreenTransitionStyle) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onSelectLightPreset: (LightPreset) -> Unit,
    onSelectLightStyle: (LightRenderStyle) -> Unit,
    onSelectCardCorner: (CardCornerStyle) -> Unit,
    onGlowIntensityChange: (Float) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme

    var expandPresets by remember { mutableStateOf(false) }
    var expandLightStyle by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        MinimalTopBar(title = "Theme & colors", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live mini-preview card (top pill matching reference photo 3)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(99.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RouteInLogoMark(size = 40.dp, animated = false)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Route-in • ${settings.lightPreset.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = glass.coralBg
                            )
                            Text(
                                text = "${settings.themeMode.displayName} • ${settings.lightStyle.displayName} • ${settings.cardCornerStyle.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(colors.outline.copy(alpha = 0.5f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(settings.glowIntensity.coerceIn(0.15f, 1f))
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(glass.accentBrush)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.8.dp, glass.accentBrush, CircleShape)
                                .background(glass.glassSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Theme and motion group
            item {
                SectionLabelWithInfo(
                    label = "Theme and motion",
                    infoTitle = "Theme & Motion",
                    infoText = "Choose System, Light frosted glass, Charcoal Dark, or pure AMOLED Black. Customize screen transitions and reduce motion to save battery."
                )
                Spacer(modifier = Modifier.height(8.dp))
                StackedGroupCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Theme", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(glass.coralBg))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(99.dp))
                                .background(glass.canvas.copy(alpha = 0.45f))
                                .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                GradientBorderChip(
                                    label = mode.displayName,
                                    selected = settings.themeMode == mode,
                                    modifier = Modifier.weight(1f)
                                ) { onSelectTheme(mode) }
                            }
                        }
                    }

                    StackedDivider()

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Changing screens", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(99.dp))
                                .background(glass.canvas.copy(alpha = 0.45f))
                                .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ScreenTransitionStyle.entries.forEach { style ->
                                GradientBorderChip(
                                    label = style.displayName,
                                    selected = settings.screenTransition == style,
                                    modifier = Modifier.weight(1f)
                                ) { onSelectTransition(style) }
                            }
                        }
                    }

                    StackedDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduce motion", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("Calmer, quicker animations", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.performanceMode == PerformanceMode.BATTERY_SAVER,
                            onCheckedChange = onToggleReduceMotion
                        )
                    }
                }
            }

            // Your light group
            item {
                SectionLabelWithInfo(
                    label = "Your light",
                    infoTitle = "Ambient Glass Light",
                    infoText = "Choose the gradient palette for ambient glow orbs, active pill borders, profile photo ring, and bottom island shimmer."
                )
                Spacer(modifier = Modifier.height(8.dp))
                StackedGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(scaleDown = 0.985f) { expandPresets = !expandPresets }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Preset", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(settings.lightPreset.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(glass.coralBg))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(settings.lightPreset.primaryHex), Color(settings.lightPreset.secondaryHex))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
                    }

                    AnimatedVisibility(visible = expandPresets) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LightPreset.entries.forEach { preset ->
                                val selected = settings.lightPreset == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.bouncyClick { onSelectLightPreset(preset) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 58.dp, height = 38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(preset.primaryHex), Color(preset.secondaryHex))
                                                )
                                            )
                                            .border(
                                                width = if (selected) 2.2.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.onSurface else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    StackedDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(scaleDown = 0.985f) { expandLightStyle = !expandLightStyle }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smooth or bands", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(settings.lightStyle.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
                    }

                    AnimatedVisibility(visible = expandLightStyle) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LightRenderStyle.entries.forEach { style ->
                                GradientBorderChip(
                                    label = style.displayName,
                                    selected = settings.lightStyle == style,
                                    modifier = Modifier.weight(1f)
                                ) { onSelectLightStyle(style) }
                            }
                        }
                    }
                }
            }

            // Accent & Glass Geometry group
            item {
                SectionLabelWithInfo(
                    label = "Accent & glass",
                    infoTitle = "Customize Card Shape & Glow",
                    infoText = "Fine-tune card corner roundness and ambient light glow intensity across every screen in Route-in."
                )
                Spacer(modifier = Modifier.height(8.dp))
                StackedGroupCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Card corners", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardCornerStyle.entries.forEach { style ->
                                GradientBorderChip(
                                    label = style.displayName,
                                    selected = settings.cardCornerStyle == style,
                                    modifier = Modifier.weight(1f)
                                ) { onSelectCardCorner(style) }
                            }
                        }
                    }

                    StackedDivider()

                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Glass glow intensity", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("${(settings.glowIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
                        }
                        Slider(
                            value = settings.glowIntensity,
                            onValueChange = onGlowIntensityChange,
                            valueRange = 0f..1f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabelWithInfo(
    label: String,
    infoTitle: String,
    infoText: String
) {
    Row(
        modifier = Modifier.padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        InfoTooltipButton(title = infoTitle, explanation = infoText)
    }
}
