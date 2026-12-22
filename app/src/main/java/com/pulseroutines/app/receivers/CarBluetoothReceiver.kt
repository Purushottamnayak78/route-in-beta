package com.pulseroutines.app.receivers

import android.annotation.SuppressLint
import android.app.UiModeManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.TriggerMatcher
import kotlinx.coroutines.launch

/**
 * Detects Android Auto car mode, specific Bluetooth car stereos, and wired headsets.
 */
class CarBluetoothReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val app = context.applicationContext as PulseRoutinesApp

        app.appScope.launch {
            try {
                val now = System.currentTimeMillis()
                val routines = app.routineRepository.getAllRoutinesOnce()

                when (action) {
                    UiModeManager.ACTION_ENTER_CAR_MODE -> {
                        routines
                            .filter { TriggerMatcher.matchesAndroidAuto(it, now) }
                            .forEach { routine ->
                                RoutineExecutorService.startRoutine(
                                    context = app,
                                    routineId = routine.id,
                                    triggerLabel = "Android Auto connected"
                                )
                            }
                    }

                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(
                                BluetoothDevice.EXTRA_DEVICE,
                                BluetoothDevice::class.java
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        val name = runCatching { device?.name.orEmpty() }.getOrDefault("")
                        val addr = device?.address.orEmpty()
                        val displayName = name.ifBlank { addr.ifBlank { "Bluetooth device" } }

                        routines
                            .filter { TriggerMatcher.matchesBluetooth(it, name, addr, now) }
                            .forEach { routine ->
                                RoutineExecutorService.startRoutine(
                                    context = app,
                                    routineId = routine.id,
                                    triggerLabel = "Connected: $displayName"
                                )
                            }
                    }

                    Intent.ACTION_HEADSET_PLUG -> {
                        val state = intent.getIntExtra("state", -1)
                        if (state == 1) {
                            routines
                                .filter {
                                    TriggerMatcher.matchesSimpleTrigger(
                                        it, TriggerType.HEADPHONES_CONNECTED, now
                                    )
                                }
                                .forEach { routine ->
                                    RoutineExecutorService.startRoutine(
                                        context = app,
                                        routineId = routine.id,
                                        triggerLabel = "Headphones plugged in"
                                    )
                                }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
