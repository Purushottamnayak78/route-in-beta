package com.pulseroutines.app.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.UiModeManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.pulseroutines.app.domain.model.BluetoothDeviceRef
import com.pulseroutines.app.domain.model.ConnectedDevicesState
import com.pulseroutines.app.domain.model.SimCardRef

/**
 * Fetches REAL paired Bluetooth devices, active dual-SIM cards, current Wi-Fi SSID,
 * and Android Auto status straight from the user's phone!
 */
object DeviceDiscoveryHelper {

    @SuppressLint("MissingPermission")
    fun inspect(context: Context): ConnectedDevicesState {
        val hasBt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val hasPhone = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val hasLoc = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val btDevices = if (hasBt) {
            runCatching {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bm?.adapter?.bondedDevices
                    ?.map { dev ->
                        val name = runCatching { dev.name.orEmpty() }.getOrDefault("").ifBlank { "Unnamed device" }
                        val connected = runCatching {
                            dev.javaClass.getMethod("isConnected").invoke(dev) as? Boolean ?: false
                        }.getOrDefault(false)
                        BluetoothDeviceRef(
                            name = name,
                            address = dev.address.orEmpty(),
                            isConnected = connected
                        )
                    }
                    ?.sortedWith(compareByDescending<BluetoothDeviceRef> { it.isConnected }.thenBy { it.name.lowercase() })
                    .orEmpty()
            }.getOrDefault(emptyList())
        } else emptyList()

        val sims = if (hasPhone) {
            runCatching {
                val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                sm?.activeSubscriptionInfoList
                    ?.map { info ->
                        SimCardRef(
                            slotIndex = info.simSlotIndex,
                            carrierName = info.carrierName?.toString().orEmpty(),
                            displayName = info.displayName?.toString().orEmpty().ifBlank { "SIM ${info.simSlotIndex + 1}" },
                            subscriptionId = info.subscriptionId
                        )
                    }
                    ?.sortedBy { it.slotIndex }
                    .orEmpty()
            }.getOrDefault(emptyList())
        } else emptyList()

        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val isWifiOn = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val wifiConnected = cm?.activeNetwork?.let { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        } == true

        val ssid = if (wifiConnected && hasLoc) {
            runCatching {
                @Suppress("DEPRECATION")
                val raw = wm?.connectionInfo?.ssid.orEmpty()
                raw.removePrefix("\"").removeSuffix("\"").takeUnless {
                    it.equals("<unknown ssid>", ignoreCase = true)
                }.orEmpty()
            }.getOrDefault("")
        } else ""

        val aaInstalled = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    "com.google.android.projection.gearhead",
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo("com.google.android.projection.gearhead", 0)
            }
            true
        }.getOrDefault(false)

        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val aaActive = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_CAR

        return ConnectedDevicesState(
            bluetoothDevices = btDevices,
            simCards = sims,
            currentWifiSsid = ssid,
            isWifiOn = isWifiOn,
            isAndroidAutoInstalled = aaInstalled,
            isAndroidAutoActive = aaActive,
            hasBluetoothPerm = hasBt,
            hasPhoneStatePerm = hasPhone,
            hasLocationPerm = hasLoc
        )
    }
}
