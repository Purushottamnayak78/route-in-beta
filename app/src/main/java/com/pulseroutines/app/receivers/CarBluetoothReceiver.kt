package com.pulseroutines.app.receivers

import android.annotation.SuppressLint
import android.app.UiModeManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.TriggerMatcher
import kotlinx.coroutines.launch

class CarBluetoothReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val app = context.applicationContext as PulseRoutinesApp

        app.appScope.launch {
            try {
                val (snapshot, label) = when (action) {
                    UiModeManager.ACTION_ENTER_CAR_MODE -> {
                        DeviceControlHelper.buildCurrentSnapshot(
                            app, ConditionType.ANDROID_AUTO_CONNECTED
                        ) to "Android Auto connected"
                    }

                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        val name = runCatching { device?.name.orEmpty() }.getOrDefault("")
                        val addr = device?.address.orEmpty()
                        DeviceControlHelper.buildCurrentSnapshot(
                            app,
                            ConditionType.BLUETOOTH_CONNECTED,
                            bluetoothName = name,
                            bluetoothAddress = addr
                        ) to "Bluetooth: ${name.ifBlank { addr.ifBlank { "Device" } }}"
                    }

                    Intent.ACTION_HEADSET_PLUG -> {
                        if (intent.getIntExtra("state", -1) != 1) return@launch
                        DeviceControlHelper.buildCurrentSnapshot(
                            app, ConditionType.HEADPHONES_CONNECTED, isHeadphones = true
                        ) to "Wired headphones connected"
                    }

                    else -> return@launch
                }

                app.routineRepository.getAllRoutinesOnce()
                    .filter { TriggerMatcher.shouldTrigger(it, snapshot) }
                    .forEach { routine ->
                        RoutineExecutorService.startRoutine(app, routine.id, label)
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
