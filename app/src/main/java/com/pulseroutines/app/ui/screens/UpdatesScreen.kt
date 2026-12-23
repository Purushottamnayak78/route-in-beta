package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.engine.ReleaseUpdateInfo
import com.pulseroutines.app.engine.UpdateDownloadState
import com.pulseroutines.app.ui.components.InfoTooltipButton
import com.pulseroutines.app.ui.components.MinimalTopBar
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated Software Updates hub:
 * - Current version hero + Check for updates button
 * - Auto-update toggle (ON by default, checks every 1 day)
 * - Animated glowing download progress bar with MB transferred & Cancel
 * - Full list of previous GitHub releases for rollback / reinstall
 */
@Composable
fun UpdatesScreen(
    settings: AppSettingsPrefs,
    latestUpdate: ReleaseUpdateInfo?,
    releases: List<ReleaseUpdateInfo>,
    isChecking: Boolean,
    isLoadingReleases: Boolean,
    downloadState: UpdateDownloadState?,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onRefreshReleases: () -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onInstallRelease: (ReleaseUpdateInfo) -> Unit,
    onCancelDownload: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    var rollbackTarget by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        if (releases.isEmpty() && !isLoadingReleases) {
            onRefreshReleases()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        MinimalTopBar(
            title = "Software update",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { onCheckUpdates(); onRefreshReleases() }, enabled = !isChecking) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = colors.onBackground)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current Version Hero Card
            item {
                StackedGroupCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(glass.coralBg.copy(alpha = 0.16f))
                                    .border(1.dp, glass.coralBg.copy(alpha = 0.35f), RoundedCornerShape(15.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Route-in v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.onSurface)
                                val lastCheckText = if (settings.lastUpdateCheckMillis > 0L) {
                                    "Checked ${SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(settings.lastUpdateCheckMillis))}"
                                } else {
                                    "Direct updates from GitHub Releases"
                                }
                                Text(lastCheckText, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }

                        Button(
                            onClick = { onCheckUpdates(); onRefreshReleases() },
                            enabled = !isChecking && downloadState == null,
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Checking GitHub…")
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Check for updates")
                            }
                        }
                    }
                }
            }

            // Animated Download Progress Bar Card
            item {
                AnimatedVisibility(visible = downloadState != null) {
                    downloadState?.let { dl ->
                        val animatedProgress by animateFloatAsState(
                            targetValue = dl.progress,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "dlProgress"
                        )
                        val shimmerTransition = rememberInfiniteTransition(label = "dlShimmer")
                        val shimmerOffset by shimmerTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(950, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "shimmerOffset"
                        )
                        val dlMb = dl.downloadedBytes / (1024f * 1024f)
                        val totalMb = dl.totalBytes / (1024f * 1024f)

                        StackedGroupCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Downloading ${dl.tag}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface
                                        )
                                    }
                                    IconButton(onClick = onCancelDownload, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Smooth animated glowing progress bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(colors.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        glass.coralBg.copy(alpha = 0.78f + 0.22f * shimmerOffset),
                                                        glass.coralBg,
                                                        Color.White.copy(alpha = 0.35f + 0.25f * shimmerOffset)
                                                    )
                                                )
                                            )
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${"%.1f".format(dlMb)} / ${"%.1f".format(totalMb)} MB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.coralBg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Latest Update Available banner (if newer)
            if (latestUpdate != null && latestUpdate.isUpdateAvailable) {
                item {
                    StackedGroupCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("New update: ${latestUpdate.latestTag}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = glass.coralBg)
                                Text("${"%.1f".format(latestUpdate.apkSizeBytes / (1024f * 1024f))} MB", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                            Text(latestUpdate.changelog, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 6, overflow = TextOverflow.Ellipsis)
                            Button(
                                onClick = { onInstallRelease(latestUpdate) },
                                enabled = downloadState == null,
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Download & Install ${latestUpdate.latestTag}")
                            }
                        }
                    }
                }
            }

            // Auto-update setting (ON by default, every 1 day)
            item {
                StackedGroupCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Morning auto-update", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Spacer(modifier = Modifier.width(6.dp))
                                InfoTooltipButton(
                                    title = "Automatic Morning Self-Update",
                                    explanation = "Enabled by default. Every morning (~7:30 AM), Route-in checks GitHub Releases, downloads updates automatically, and installs them silently via Android 12+ PackageInstaller once Route-in is its own installer of record (first update asks once)."
                                )
                            }
                            Text(
                                text = if (settings.autoCheckUpdatesEnabled) "Enabled • Checks & installs every morning" else "Paused • Manual checks only",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(checked = settings.autoCheckUpdatesEnabled, onCheckedChange = onToggleAutoUpdate)
                    }
                }
            }

            // Previous Releases & Rollback
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("All releases & rollback", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    }
                    if (isLoadingReleases) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                }
            }

            item {
                StackedGroupCard {
                    if (releases.isEmpty() && !isLoadingReleases) {
                        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No releases loaded yet", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(onClick = onRefreshReleases, shape = RoundedCornerShape(99.dp)) {
                                Text("Load release history")
                            }
                        }
                    } else {
                        releases.forEachIndexed { idx, rel ->
                            val sizeMb = rel.apkSizeBytes / (1024f * 1024f)
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    rel.isCurrent -> Color(0xFF16A34A)
                                                    rel.isUpdateAvailable -> glass.coralBg
                                                    else -> colors.onSurfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rel.latestTag}${if (rel.isCurrent) " • Installed" else ""}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (rel.isCurrent) Color(0xFF16A34A) else colors.onSurface
                                        )
                                        Text(
                                            text = "${rel.publishedAt.ifBlank { "Release" }} • ${"%.1f".format(sizeMb)} MB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }

                                    when {
                                        rel.isCurrent -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Current", tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                                        rel.isUpdateAvailable -> Button(
                                            onClick = { onInstallRelease(rel) },
                                            enabled = downloadState == null,
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) { Text("Update", style = MaterialTheme.typography.labelLarge) }
                                        else -> OutlinedButton(
                                            onClick = { rollbackTarget = rel },
                                            enabled = downloadState == null,
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) { Text("Rollback", style = MaterialTheme.typography.labelLarge) }
                                    }
                                }
                                if (rel.changelog.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = rel.changelog.lineSequence().firstOrNull { it.isNotBlank() && !it.startsWith("Download ") }.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 20.dp)
                                    )
                                }
                            }
                            if (idx != releases.lastIndex) StackedDivider()
                        }
                    }
                }
            }
        }
    }

    rollbackTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rollbackTarget = null },
            title = { Text("Rollback to ${target.latestTag}?") },
            text = {
                Text("This downloads Route-in ${target.latestTag} from GitHub Releases. Note: Android only allows installing an older version after uninstalling the newer one — export a JSON backup first from Settings → Backup & restore so you don't lose your routines.")
            },
            confirmButton = {
                Button(onClick = {
                    rollbackTarget = null
                    onInstallRelease(target)
                }) { Text("Download ${target.latestTag}") }
            },
            dismissButton = {
                TextButton(onClick = { rollbackTarget = null }) { Text("Cancel") }
            }
        )
    }
}
