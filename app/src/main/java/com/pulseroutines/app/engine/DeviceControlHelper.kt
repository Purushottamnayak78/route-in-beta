package com.pulseroutines.app.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.UiModeManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.camera2.CameraManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.InstalledAppRef
import com.pulseroutines.app.receivers.RoutineDeviceAdminReceiver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DeviceControlHelper {

    fun deviceAdminComponent(context: Context): ComponentName =
        ComponentName(context, RoutineDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isAdminActive(deviceAdminComponent(context))
    }

    fun lockScreen(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return if (dpm.isAdminActive(deviceAdminComponent(context))) {
            dpm.lockNow()
            true
        } else false
    }

    fun setVolumePercent(context: Context, percent: Int): String {
        val clamped = percent.coerceIn(0, 100)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        listOf(AudioManager.STREAM_ALARM, AudioManager.STREAM_RING, AudioManager.STREAM_MUSIC).forEach { stream ->
            runCatching {
                val max = audio.getStreamMaxVolume(stream)
                val target = ((max * clamped) / 100f).toInt().coerceIn(0, max)
                audio.setStreamVolume(stream, target, 0)
            }
        }
        return "Volume set to $clamped%"
    }

    fun setRingerMode(context: Context, mode: Int): String {
        val safeMode = mode.coerceIn(0, 2)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (safeMode == AudioManager.RINGER_MODE_SILENT && !nm.isNotificationPolicyAccessGranted) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return "Opened DND access (needed for Silent mode)"
        }
        return runCatching {
            audio.ringerMode = safeMode
            when (safeMode) {
                AudioManager.RINGER_MODE_SILENT -> "Sound mode: Silent"
                AudioManager.RINGER_MODE_VIBRATE -> "Sound mode: Vibrate"
                else -> "Sound mode: Normal"
            }
        }.getOrDefault("Could not change sound mode")
    }

    fun setBrightnessPercent(context: Context, percent: Int): String {
        if (!Settings.System.canWrite(context)) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return "Opened Modify System Settings (needed for brightness)"
        }
        val clamped = percent.coerceIn(5, 100)
        val value = ((clamped / 100f) * 255f).toInt().coerceIn(10, 255)
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            "Brightness set to $clamped%"
        }.getOrDefault("Could not set brightness")
    }

    fun toggleDnd(context: Context, enable: Boolean): String {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return "Opened DND access settings"
        }
        val filter = if (enable) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(filter)
        return if (enable) "Do Not Disturb ON" else "Do Not Disturb OFF"
    }

    fun openApp(context: Context, packageName: String): String {
        if (packageName.isBlank()) return "No app selected"
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return "App not installed: $packageName"
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return "Opened $packageName"
    }

    fun openBluetoothSettings(context: Context): String {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return "Opened Bluetooth settings"
    }

    @Volatile
    private var torchEnabledState: Boolean = false

    fun registerTorchCallback(context: Context) {
        runCatching {
            val cam = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cam.registerTorchCallback(
                object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        torchEnabledState = enabled
                    }
                },
                null
            )
        }
    }

    /** mode: 0 = OFF, 1 = ON, 2 = TOGGLE (flip current state!) */
    fun toggleFlashlightMode(context: Context, mode: Int): Pair<Boolean, Boolean> {
        val target = when (mode) {
            0 -> false
            1 -> true
            else -> !torchEnabledState
        }
        val ok = toggleFlashlight(context, target)
        if (ok) torchEnabledState = target
        return ok to target
    }

    fun toggleFlashlight(context: Context, enable: Boolean): Boolean = try {
        val cam = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cam.cameraIdList.firstOrNull() ?: return false
        cam.setTorchMode(cameraId, enable)
        torchEnabledState = enable
        true
    } catch (_: Exception) {
        false
    }

    fun vibrate(context: Context, durationMs: Long = 1000L) {
        val pattern = longArrayOf(0, 280, 120, 280, 120, durationMs.coerceAtMost(1500L))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vib?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    fun tryEnableBatterySaver(context: Context): String {
        val hasWriteSecure = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasWriteSecure) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "low_power", 1)
            }.isSuccess
            if (ok) return "Power saving enabled"
        }
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return "Opened Battery Saver settings"
    }

    fun tryEnableWifiAndData(context: Context): String {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            if (wm?.setWifiEnabled(true) == true) "Wi-Fi enabled" else "Could not enable Wi-Fi"
        } else {
            runCatching {
                context.startActivity(
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            "Opened Internet panel (Android 10+ restriction)"
        }
    }

    fun getBatteryInfo(context: Context): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return pct to charging
    }

    fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun isAndroidAutoMode(context: Context): Boolean {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            ?: return false
        return uiMode.currentModeType == Configuration.UI_MODE_TYPE_CAR
    }

    fun buildCurrentSnapshot(
        context: Context,
        eventType: ConditionType,
        bluetoothName: String = "",
        bluetoothAddress: String = "",
        isHeadphones: Boolean = false,
        isBatteryLowEvent: Boolean = false,
        smsSender: String = "",
        smsBody: String = ""
    ): DeviceSnapshot {
        val (pct, charging) = getBatteryInfo(context)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return DeviceSnapshot(
            eventType = eventType,
            nowMillis = System.currentTimeMillis(),
            isAndroidAutoConnected = eventType == ConditionType.ANDROID_AUTO_CONNECTED || isAndroidAutoMode(context),
            bluetoothDeviceName = bluetoothName,
            bluetoothDeviceAddress = bluetoothAddress,
            isWifiConnected = isWifiConnected(context),
            isHeadphonesConnected = isHeadphones || eventType == ConditionType.HEADPHONES_CONNECTED,
            isCharging = charging || eventType == ConditionType.CHARGING_CONNECTED,
            batteryPercent = pct,
            isBatteryLowEvent = isBatteryLowEvent,
            ringerMode = audio.ringerMode,
            isScreenUnlocked = !keyguard.isKeyguardLocked,
            smsSender = smsSender,
            smsBody = smsBody
        )
    }

    fun getInstalledApps(context: Context): List<InstalledAppRef> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return infos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            InstalledAppRef(pkg, label)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendLiveLocationSms(
        context: Context,
        recipients: List<String>,
        includeBatteryAndTime: Boolean = true,
        ownerName: String = ""
    ): String {
        if (recipients.isEmpty()) {
            return "Skipped SMS: no recipient number set"
        }
        val hasSms = ContextCompat.checkSelfPermission(
            context, Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSms) return "SEND_SMS permission not granted"

        val hasLoc = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val loc: Location? = if (hasLoc) {
            fetchFreshOrLastLocation(context)
        } else null

        val header = if (ownerName.isNotBlank()) {
            "PulseRoutines Alert ($ownerName)"
        } else {
            "PulseRoutines Alert"
        }

        val details = buildList {
            if (includeBatteryAndTime) {
                val (battery, _) = getBatteryInfo(context)
                val timeText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                add(timeText)
                add("Battery: $battery%")
            }
            if (loc != null) {
                val lat = String.format(Locale.US, "%.6f", loc.latitude)
                val lng = String.format(Locale.US, "%.6f", loc.longitude)
                val acc = if (loc.hasAccuracy()) " (±${loc.accuracy.toInt()}m)" else ""
                add("Location$acc: https://maps.google.com/?q=$lat,$lng")
            } else {
                add("GPS unavailable right now (turn on Location)")
            }
        }
        val message = "$header | ${details.joinToString(" | ")}"

        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val parts = smsManager.divideMessage(message)
            var sentCount = 0
            recipients.forEach { number ->
                runCatching {
                    if (parts.size > 1) {
                        smsManager.sendMultipartTextMessage(number, null, parts, null, null)
                    } else {
                        smsManager.sendTextMessage(number, null, message, null, null)
                    }
                    sentCount++
                }
            }
            if (sentCount > 0) {
                "Location SMS sent to $sentCount number${if (sentCount == 1) "" else "s"}"
            } else {
                "Failed to send SMS"
            }
        } catch (e: Exception) {
            "SMS failed: ${e.message ?: "error"}"
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFreshOrLastLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val cached = getBestLastKnownLocation(context)
        val isFreshCache = cached != null && (System.currentTimeMillis() - cached.time) < 60_000L
        if (isFreshCache) return cached

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider != null) {
                val fresh = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                    kotlinx.coroutines.suspendCancellableCoroutine<Location?> { cont ->
                        val cancelSignal = android.os.CancellationSignal()
                        cont.invokeOnCancellation { cancelSignal.cancel() }
                        runCatching {
                            lm.getCurrentLocation(
                                provider,
                                cancelSignal,
                                ContextCompat.getMainExecutor(context)
                            ) { location ->
                                if (cont.isActive) cont.resumeWith(Result.success(location))
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resumeWith(Result.success(null))
                        }
                    }
                }
                if (fresh != null) return fresh
            }
        }
        return cached
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        return listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }
}
