package com.pulseroutines.app.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.UiModeManager
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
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
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.InstalledAppRef
import com.pulseroutines.app.receivers.RoutineDeviceAdminReceiver
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

object DeviceControlHelper {

    data class ActionResult(val ok: Boolean, val message: String)

    private val smsReqCounter = AtomicInteger(5000)

    fun deviceAdminComponent(context: Context): ComponentName =
        ComponentName(context, RoutineDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isAdminActive(deviceAdminComponent(context))
    }

    fun isNotificationListenerEnabled(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun openNotificationListenerSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isLocationServiceEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
        }
    }

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun lockScreen(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return if (dpm.isAdminActive(deviceAdminComponent(context))) {
            dpm.lockNow()
            true
        } else false
    }

    fun setVolumePercent(context: Context, percent: Int): ActionResult {
        val clamped = percent.coerceIn(0, 100)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var changed = 0
        listOf(AudioManager.STREAM_ALARM, AudioManager.STREAM_RING, AudioManager.STREAM_MUSIC).forEach { stream ->
            runCatching {
                val max = audio.getStreamMaxVolume(stream)
                val target = ((max * clamped) / 100f).toInt().coerceIn(0, max)
                audio.setStreamVolume(stream, target, 0)
                changed++
            }
        }
        return if (changed > 0) ActionResult(true, "Volume set to $clamped%")
        else ActionResult(false, "Could not change volume")
    }

    fun setRingerMode(context: Context, mode: Int): ActionResult {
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
            return ActionResult(false, "DND access required for Silent mode (opened Settings)")
        }
        return runCatching {
            audio.ringerMode = safeMode
            val label = when (safeMode) {
                AudioManager.RINGER_MODE_SILENT -> "Silent"
                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                else -> "Normal"
            }
            ActionResult(true, "Sound mode: $label")
        }.getOrElse { ActionResult(false, "Could not change sound mode") }
    }

    fun setBrightnessPercent(context: Context, percent: Int): ActionResult {
        if (!Settings.System.canWrite(context)) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return ActionResult(false, "Modify System Settings needed for brightness")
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
            ActionResult(true, "Brightness set to $clamped%")
        }.getOrElse { ActionResult(false, "Could not set brightness") }
    }

    fun toggleDnd(context: Context, enable: Boolean): ActionResult {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return ActionResult(false, "DND access required (opened Settings)")
        }
        val filter = if (enable) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(filter)
        return ActionResult(true, if (enable) "Do Not Disturb ON" else "Do Not Disturb OFF")
    }

    fun openApp(context: Context, packageName: String): ActionResult {
        if (packageName.isBlank()) return ActionResult(false, "No app selected")
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionResult(false, "App not installed: $packageName")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            ActionResult(true, "Opened $packageName")
        }.getOrElse { ActionResult(false, "Could not open $packageName") }
    }

    fun openBluetoothSettings(context: Context): ActionResult {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return ActionResult(true, "Opened Bluetooth settings")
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

    fun tryEnableBatterySaver(context: Context, enable: Boolean = true): ActionResult {
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "low_power", if (enable) 1 else 0)
            }.isSuccess
            if (ok) return ActionResult(true, if (enable) "Power saving ON" else "Power saving OFF")
        }
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return ActionResult(false, "Opened Battery Saver (ADB needed for silent toggle)")
    }

    /** Separate explicit Wi-Fi ON / OFF action */
    fun setWifi(context: Context, enable: Boolean): ActionResult {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            val ok = wm?.setWifiEnabled(enable) == true
            return ActionResult(ok, if (ok) "Wi-Fi turned ${if (enable) "ON" else "OFF"}" else "Could not toggle Wi-Fi")
        }
        // Check if already in requested state
        if (wm?.isWifiEnabled == enable) {
            return ActionResult(true, "Wi-Fi is already ${if (enable) "ON" else "OFF"}")
        }
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "wifi_on", if (enable) 1 else 0)
            }.isSuccess
            if (ok) return ActionResult(true, "Requested Wi-Fi ${if (enable) "ON" else "OFF"}")
        }
        runCatching {
            context.startActivity(
                Intent(Settings.Panel.ACTION_WIFI)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return ActionResult(
            false,
            "Opened Wi-Fi panel to turn ${if (enable) "ON" else "OFF"} (use Settings → Pro Mode ADB for silent toggle)"
        )
    }

    /** Separate explicit Mobile Data ON / OFF action */
    fun setMobileData(context: Context, enable: Boolean): ActionResult {
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "mobile_data", if (enable) 1 else 0)
            }.isSuccess
            if (ok) return ActionResult(true, "Mobile data turned ${if (enable) "ON" else "OFF"}")
        }
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            } else {
                Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            }
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        return ActionResult(
            false,
            "Opened Data panel to turn ${if (enable) "ON" else "OFF"} (needs ADB WRITE_SECURE_SETTINGS for silent toggle)"
        )
    }

    /** Separate explicit Location (GPS) ON / OFF action */
    fun setLocationEnabled(context: Context, enable: Boolean): ActionResult {
        if (isLocationServiceEnabled(context) == enable) {
            return ActionResult(true, "Location is already ${if (enable) "ON" else "OFF"}")
        }
        if (hasWriteSecureSettings(context)) {
            val ok = runCatching {
                @Suppress("DEPRECATION")
                val mode = if (enable) Settings.Secure.LOCATION_MODE_HIGH_ACCURACY else Settings.Secure.LOCATION_MODE_OFF
                @Suppress("DEPRECATION")
                Settings.Secure.putInt(context.contentResolver, Settings.Secure.LOCATION_MODE, mode)
            }.isSuccess
            if (ok && isLocationServiceEnabled(context) == enable) {
                return ActionResult(true, "Location turned ${if (enable) "ON" else "OFF"}")
            }
        }
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return ActionResult(
            false,
            "Opened Location settings to turn ${if (enable) "ON" else "OFF"} (needs ADB WRITE_SECURE_SETTINGS for silent toggle)"
        )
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

    /**
     * Builds a FULL real-time DeviceSnapshot populating Wi-Fi, Mobile Data, Airplane,
     * Power Saver, Dark Mode, Active Modes, Notifications, Battery, Audio, and Screen state.
     */
    @SuppressLint("MissingPermission")
    fun buildCurrentSnapshot(
        context: Context,
        eventType: ConditionType,
        bluetoothName: String = "",
        bluetoothAddress: String = "",
        isHeadphones: Boolean = false,
        isBatteryLowEvent: Boolean = false,
        smsSender: String = "",
        smsBody: String = "",
        notificationText: String = "",
        activeModeNames: Set<String> = emptySet(),
        openedAppPackage: String = "",
        callState: String = ""
    ): DeviceSnapshot {
        val (pct, charging) = getBatteryInfo(context)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val wifiConnected = isWifiConnected(context)

        val hasLoc = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val ssid = if (wifiConnected && hasLoc) {
            runCatching {
                @Suppress("DEPRECATION")
                wm?.connectionInfo?.ssid.orEmpty()
                    .removePrefix("\"").removeSuffix("\"")
                    .takeUnless { it.equals("<unknown ssid>", ignoreCase = true) }
                    .orEmpty()
            }.getOrDefault("")
        } else ""

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)
        val mobileDataOn = runCatching {
            Settings.Global.getInt(context.contentResolver, "mobile_data", 0) == 1
        }.getOrDefault(false)
        val darkModeOn = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        return DeviceSnapshot(
            eventType = eventType,
            nowMillis = System.currentTimeMillis(),
            isAndroidAutoConnected = eventType == ConditionType.ANDROID_AUTO_CONNECTED || isAndroidAutoMode(context),
            bluetoothDeviceName = bluetoothName,
            bluetoothDeviceAddress = bluetoothAddress,
            isWifiConnected = wifiConnected,
            isWifiOn = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false),
            wifiSsid = ssid,
            isAirplaneModeOn = airplaneOn,
            isMobileDataOn = mobileDataOn,
            isHeadphonesConnected = isHeadphones || eventType == ConditionType.HEADPHONES_CONNECTED,
            isCharging = charging || eventType == ConditionType.CHARGING_CONNECTED,
            batteryPercent = pct,
            isBatteryLowEvent = isBatteryLowEvent,
            isPowerSavingOn = power?.isPowerSaveMode == true,
            isDarkModeOn = darkModeOn,
            ringerMode = audio.ringerMode,
            isScreenUnlocked = !keyguard.isKeyguardLocked,
            smsSender = smsSender,
            smsBody = smsBody,
            notificationText = notificationText,
            activeModeNames = activeModeNames,
            openedAppPackage = openedAppPackage,
            callState = callState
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
    ): ActionResult {
        if (recipients.isEmpty()) {
            return ActionResult(false, "SMS failed: no recipient number set")
        }
        val hasSms = ContextCompat.checkSelfPermission(
            context, Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSms) {
            return ActionResult(false, "SMS failed: SEND_SMS permission not granted")
        }

        val hasLoc = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val gpsEnabled = isLocationServiceEnabled(context)
        val loc: Location? = if (hasLoc && gpsEnabled) {
            fetchFreshOrLastLocation(context)
        } else if (hasLoc) {
            getBestLastKnownLocation(context)
        } else null

        val header = if (ownerName.isNotBlank()) "Route-in Alert ($ownerName)" else "Route-in Alert"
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
                val stale = if (!gpsEnabled) " [GPS off, last known]" else ""
                add("Location$acc$stale: https://maps.google.com/?q=$lat,$lng")
            } else {
                add(
                    when {
                        !hasLoc -> "Location permission missing"
                        !gpsEnabled -> "Phone Location/GPS is turned OFF"
                        else -> "GPS fix unavailable right now"
                    }
                )
            }
        }
        val message = "$header | ${details.joinToString(" | ")}"

        return try {
            val smsManager = resolveSmsManager(context)
            val parts = smsManager.divideMessage(message)
            val failures = mutableListOf<String>()
            var sentOkCount = 0

            for (number in recipients) {
                val status = sendSmsAwaitCarrierResult(context, smsManager, number, message, parts)
                if (status == null) {
                    sentOkCount++
                } else {
                    failures.add("$number: $status")
                }
            }

            val gpsNote = when {
                loc != null && gpsEnabled -> "with live GPS"
                loc != null -> "with last-known GPS (GPS OFF)"
                !hasLoc -> "(NO Location permission)"
                !gpsEnabled -> "(GPS is OFF!)"
                else -> "(GPS fix unavailable)"
            }

            if (sentOkCount > 0 && failures.isEmpty()) {
                ActionResult(
                    ok = loc != null,
                    message = "SMS sent to $sentOkCount number${if (sentOkCount == 1) "" else "s"} $gpsNote"
                )
            } else if (sentOkCount > 0) {
                ActionResult(false, "Sent $sentOkCount, failed ${failures.joinToString(", ")}")
            } else {
                ActionResult(false, "SMS rejected: ${failures.joinToString(", ").ifBlank { "carrier error" }}")
            }
        } catch (e: Exception) {
            ActionResult(false, "SMS failed: ${e.message ?: "error"}")
        }
    }

    private fun resolveSmsManager(context: Context): SmsManager {
        val defaultSubId = SubscriptionManager.getDefaultSmsSubscriptionId()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = context.getSystemService(SmsManager::class.java)
            if (defaultSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                base.createForSubscriptionId(defaultSubId)
            } else base
        } else {
            @Suppress("DEPRECATION")
            if (defaultSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                SmsManager.getSmsManagerForSubscriptionId(defaultSubId)
            } else {
                SmsManager.getDefault()
            }
        }
    }

    /**
     * Waits up to 10s for Android's actual carrier sent-status callback so Route-in
     * reports REAL SMS success or exact failure reason (NO_SERVICE, RADIO_OFF, etc.).
     */
    private suspend fun sendSmsAwaitCarrierResult(
        context: Context,
        smsManager: SmsManager,
        number: String,
        message: String,
        parts: ArrayList<String>
    ): String? {
        val reqCode = smsReqCounter.incrementAndGet()
        val actionName = "com.pulseroutines.app.SMS_SENT_$reqCode"
        val sentIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            Intent(actionName).setPackage(context.packageName),
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val result = withTimeoutOrNull(10_000L) {
            suspendCancellableCoroutine<String?> { cont ->
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(c: Context?, intent: Intent?) {
                        runCatching { context.unregisterReceiver(this) }
                        val err = when (resultCode) {
                            Activity.RESULT_OK -> null
                            SmsManager.RESULT_ERROR_NO_SERVICE -> "No cellular service"
                            SmsManager.RESULT_ERROR_RADIO_OFF -> "Radio/Airplane mode ON"
                            SmsManager.RESULT_ERROR_NULL_PDU -> "Null PDU"
                            SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "Carrier rejected (check balance/SIM)"
                            else -> "SMS error ($resultCode)"
                        }
                        if (cont.isActive) cont.resume(err)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(receiver, IntentFilter(actionName), Context.RECEIVER_NOT_EXPORTED)
                } else {
                    context.registerReceiver(receiver, IntentFilter(actionName))
                }
                cont.invokeOnCancellation { runCatching { context.unregisterReceiver(receiver) } }

                runCatching {
                    if (parts.size > 1) {
                        val sentIntents = ArrayList<PendingIntent>(parts.size).apply {
                            repeat(parts.size - 1) { add(sentIntent) }
                            add(sentIntent)
                        }
                        smsManager.sendMultipartTextMessage(number, null, parts, sentIntents, null)
                    } else {
                        smsManager.sendTextMessage(number, null, message, sentIntent, null)
                    }
                }.onFailure { ex ->
                    runCatching { context.unregisterReceiver(receiver) }
                    if (cont.isActive) cont.resume(ex.message ?: "send exception")
                }
            }
        }
        return result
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
                val fresh = withTimeoutOrNull(7_000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val cancelSignal = android.os.CancellationSignal()
                        cont.invokeOnCancellation { cancelSignal.cancel() }
                        runCatching {
                            lm.getCurrentLocation(
                                provider,
                                cancelSignal,
                                ContextCompat.getMainExecutor(context)
                            ) { location ->
                                if (cont.isActive) cont.resume(location)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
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
