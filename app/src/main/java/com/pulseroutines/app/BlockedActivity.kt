package com.pulseroutines.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulseroutines.app.focusin.domain.RuleMutationResult
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.ui.components.FrostedBackdrop
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import com.pulseroutines.app.ui.theme.PulseRoutinesTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BlockedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })

        val displayTitle = intent.getStringExtra(EXTRA_TITLE) ?: "App Blocked"
        val ruleName = intent.getStringExtra(EXTRA_RULE_NAME) ?: "Focus-in Schedule"
        val startMs = intent.getLongExtra(EXTRA_START_MS, System.currentTimeMillis())
        val endMs = intent.getLongExtra(EXTRA_END_MS, System.currentTimeMillis() + 3600_000L)
        val isTamper = intent.getBooleanExtra(EXTRA_IS_TAMPER, false)
        val tamperMessage = intent.getStringExtra(EXTRA_TAMPER_MSG)
        val ruleId = intent.getLongExtra(EXTRA_RULE_ID, -1L)
        val canUseBypass = intent.getBooleanExtra(EXTRA_CAN_BYPASS, false) && !isTamper && ruleId > 0L

        val app = application as PulseRoutinesApp

        setContent {
            val scope = rememberCoroutineScope()
            val settings by app.vaultPreferences.appSettingsFlow.collectAsStateWithLifecycle(
                initialValue = com.pulseroutines.app.domain.model.AppSettingsPrefs()
            )
            var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var showBypassConfirm by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                while (true) {
                    nowMs = System.currentTimeMillis()
                    delay(1000L)
                }
            }
            val remaining = (endMs - nowMs).coerceAtLeast(0L)
            val total = (endMs - startMs).coerceAtLeast(1L)
            val progress = ((nowMs - startMs).toFloat() / total.toFloat()).coerceIn(0f, 1f)

            PulseRoutinesTheme(
                themeMode = settings.themeMode,
                lightPreset = settings.lightPreset,
                lightStyle = settings.lightStyle,
                cardCornerStyle = settings.cardCornerStyle,
                glowIntensity = settings.glowIntensity
            ) {
                val glass = LocalGlassPalette.current
                val colors = MaterialTheme.colorScheme
                FrostedBackdrop {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(glass.coralBg.copy(alpha = 0.16f))
                                .border(2.dp, glass.accentBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isTamper) Icons.Rounded.Shield else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = glass.coralBg,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = if (isTamper) "Protected by Focus-in" else "Blocked by Focus-in",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.coralBg
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = tamperMessage ?: "Blocked by \"$ruleName\". Stay focused — this schedule cannot be edited or deleted while running.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        StackedGroupCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = ScheduleTimeEvaluator.formatCountdown(remaining),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "Unlocks at ${ScheduleTimeEvaluator.formatEpochTime(endMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(26.dp))
                        Button(
                            onClick = { goHome() },
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.coralBg,
                                contentColor = glass.coralFg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Back to Home", style = MaterialTheme.typography.titleMedium)
                        }

                        if (canUseBypass) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { showBypassConfirm = true },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Use 5-min bypass (once)")
                            }
                        }
                    }
                }

                if (showBypassConfirm) {
                    AlertDialog(
                        onDismissRequest = { showBypassConfirm = false },
                        title = { Text("Use one-time 5-min bypass?") },
                        text = {
                            Text("You can unlock apps in \"$ruleName\" for 5 minutes ONLY ONCE during this schedule window. System & anti-uninstall guards remain locked.")
                        },
                        confirmButton = {
                            Button(onClick = {
                                showBypassConfirm = false
                                scope.launch {
                                    when (val res = app.focusRepository.activateFiveMinBypass(ruleId)) {
                                        is RuleMutationResult.Success -> {
                                            Toast.makeText(
                                                this@BlockedActivity,
                                                "5-min bypass started for \"$ruleName\"",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            finish()
                                        }
                                        is RuleMutationResult.Invalid -> {
                                            Toast.makeText(this@BlockedActivity, res.message, Toast.LENGTH_SHORT).show()
                                        }
                                        is RuleMutationResult.Locked -> Unit
                                    }
                                }
                            }) {
                                Text("Unlock for 5 mins")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showBypassConfirm = false }) { Text("Stay focused") }
                        }
                    )
                }
            }
        }
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
        finish()
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_RULE_NAME = "extra_rule_name"
        private const val EXTRA_START_MS = "extra_start_ms"
        private const val EXTRA_END_MS = "extra_end_ms"
        private const val EXTRA_IS_TAMPER = "extra_is_tamper"
        private const val EXTRA_TAMPER_MSG = "extra_tamper_msg"
        private const val EXTRA_RULE_ID = "extra_rule_id"
        private const val EXTRA_CAN_BYPASS = "extra_can_bypass"

        fun createIntent(
            context: Context,
            displayTitle: String,
            ruleName: String,
            windowStartMillis: Long,
            windowEndMillis: Long,
            isTamper: Boolean,
            tamperMessage: String?,
            ruleId: Long = -1L,
            canUseBypass: Boolean = false
        ): Intent = Intent(context, BlockedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_TITLE, displayTitle)
            putExtra(EXTRA_RULE_NAME, ruleName)
            putExtra(EXTRA_START_MS, windowStartMillis)
            putExtra(EXTRA_END_MS, windowEndMillis)
            putExtra(EXTRA_IS_TAMPER, isTamper)
            putExtra(EXTRA_TAMPER_MSG, tamperMessage)
            putExtra(EXTRA_RULE_ID, ruleId)
            putExtra(EXTRA_CAN_BYPASS, canUseBypass)
        }
    }
}
