package com.pulseroutines.app.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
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
        } else {
            false
        }
    }

    fun setMaxVolume(context: Context) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        listOf(
            AudioManager.STREAM_ALARM,
            AudioManager.STREAM_RING,
            AudioManager.STREAM_MUSIC
        ).forEach { stream ->
            runCatching {
                val max = audio.getStreamMaxVolume(stream)
                audio.setStreamVolume(stream, max, 0)
            }
        }
    }

    fun toggleFlashlight(context: Context, enable: Boolean): Boolean {
        return try {
            val cam = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cam.cameraIdList.firstOrNull() ?: return false
            cam.setTorchMode(cameraId, enable)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun vibrate(context: Context, durationMs: Long = 1200L) {
        val pattern = longArrayOf(0, 350, 150, 350, 150, durationMs.coerceAtMost(1500L))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vib?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    /**
     * Enables Battery Saver silently if optional WRITE_SECURE_SETTINGS was granted via ADB;
     * otherwise safely opens Android's Battery Saver screen.
     */
    fun tryEnableBatterySaver(context: Context): String {
        val hasWriteSecure = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasWriteSecure) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "low_power", 1)
            }.isSuccess
            if (ok) return "Battery Saver enabled automatically"
        }

        runCatching {
            val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        return "Opened Battery Saver settings (Android requires system privilege for silent toggle)"
    }

    /**
     * Enables Wi-Fi directly on Android 8-9; on Android 10+ opens the Internet Connectivity panel
     * because Google restricts silent background Wi-Fi/Mobile Data toggling.
     */
    fun tryEnableWifiAndData(context: Context): String {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val enabled = wm?.setWifiEnabled(true) == true
            if (enabled) "Wi-Fi enabled" else "Could not enable Wi-Fi"
        } else {
            runCatching {
                val panel = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(panel)
            }
            "Opened Internet panel (Android 10+ blocks silent background Wi-Fi/Data toggles)"
        }
    }

    fun getBatteryPercent(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else -1
    }

    @SuppressLint("MissingPermission")
    fun sendLiveLocationSms(context: Context, recipient: String): String {
        if (recipient.isBlank()) return "Skipped SMS: no recipient phone number"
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

        val loc: Location? = if (hasLoc) getBestLastKnownLocation(context) else null
        val battery = getBatteryPercent(context)
        val timeText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

        val message = if (loc != null) {
            val lat = String.format(Locale.US, "%.6f", loc.latitude)
            val lng = String.format(Locale.US, "%.6f", loc.longitude)
            "PulseRoutines Alert ($timeText) | Battery: $battery% | Location: https://maps.google.com/?q=$lat,$lng"
        } else {
            "PulseRoutines Alert ($timeText) | Battery: $battery% | GPS unavailable right now."
        }

        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(recipient, null, message, null, null)
            "Live location SMS sent to $recipient"
        } catch (e: Exception) {
            "Failed to send SMS: ${e.message ?: "unknown error"}"
        }
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }
}
