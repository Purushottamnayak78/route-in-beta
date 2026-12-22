package com.pulseroutines.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.engine.SirenGenerator
import com.pulseroutines.app.engine.WallpaperHelper
import com.pulseroutines.app.ui.theme.AmberAccent
import com.pulseroutines.app.ui.theme.CoralAlert
import com.pulseroutines.app.ui.theme.CoralContainer
import com.pulseroutines.app.ui.theme.ObsidianBg
import com.pulseroutines.app.ui.theme.ObsidianSurface
import com.pulseroutines.app.ui.theme.PulseRoutinesTheme
import com.pulseroutines.app.ui.theme.TealAccent
import com.pulseroutines.app.ui.theme.TextMuted
import com.pulseroutines.app.ui.theme.TextPrimary
import com.pulseroutines.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Full-screen high-contrast return-phone overlay visible over the lock screen.
 * Displays owner contact info from the encrypted vault, a dial button, Stop Siren,
 * and Exit + Restore Original Wallpaper.
 */
class LostModeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val app = applicationContext as PulseRoutinesApp

        setContent {
            PulseRoutinesTheme {
                val profile by app.vaultPreferences.lostModeProfileFlow
                    .collectAsState(initial = LostModeProfile())
                val scope = rememberCoroutineScope()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(CoralContainer, ObsidianBg, ObsidianBg)
                            )
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CoralAlert,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "LOST PHONE",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralAlert
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Please Return Safely",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(ObsidianSurface)
                                .border(1.5.dp, TealAccent.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("OWNER", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = profile.ownerName.ifBlank { "Device Owner" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("CALLBACK NUMBER", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = profile.contactPhone.ifBlank { "Not configured" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = TealAccent
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = profile.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (profile.rewardNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = profile.rewardNote,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberAccent,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (profile.contactPhone.isNotBlank()) {
                                Button(
                                    onClick = {
                                        val dial = Intent(Intent.ACTION_DIAL).apply {
                                            data = Uri.parse("tel:${profile.contactPhone}")
                                        }
                                        runCatching { startActivity(dial) }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealAccent,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Call Owner")
                                }
                            }

                            OutlinedButton(
                                onClick = { SirenGenerator.stop() },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeOff, contentDescription = null, tint = CoralAlert)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Silence Siren", color = CoralAlert)
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        SirenGenerator.stop()
                                        WallpaperHelper.restoreOriginalWallpaper(this@LostModeActivity)
                                        app.vaultPreferences.setHasWallpaperBackup(false)
                                        app.vaultPreferences.setLostModeActive(false)
                                        finish()
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TextSecondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Found Phone • Restore Wallpaper", color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, LostModeActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
    }
}
