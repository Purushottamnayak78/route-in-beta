package com.pulseroutines.app.domain.model

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    BLACK("Black")
}

enum class ScreenTransitionStyle(val displayName: String) {
    FADE("Fade"),
    SLIDE("Slide"),
    NONE("None")
}

enum class ScreenSpeedMode(val displayName: String) {
    AUTO("Phone decides"),
    FASTEST("Fastest"),
    HZ_60("60 Hz")
}

enum class LightPreset(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    OCEAN("Ocean", 0xFF2563EB, 0xFF22D3EE),
    CORAL("Coral", 0xFFF26649, 0xFFFF9F76),
    AURORA("Aurora", 0xFF7C3AED, 0xFF22D3EE),
    EMERALD("Emerald", 0xFF10B981, 0xFF34D399),
    AMBER("Amber", 0xFFF59E0B, 0xFFF97316),
    MONO("Mono", 0xFFE4E4E7, 0xFF71717A)
}

enum class LightRenderStyle(val displayName: String) {
    SMOOTH("Smooth"),
    BANDS("Bands"),
    OFF("Off")
}

enum class CardCornerStyle(val displayName: String, val radiusDp: Int) {
    SOFT("Soft", 26),
    BALANCED("Balanced", 20),
    CRISP("Crisp", 14)
}

enum class PerformanceMode(val displayName: String, val description: String) {
    PERFORMANCE("Performance", "Full 120Hz glass shimmer, orbs & bouncy springs"),
    BATTERY_SAVER("Reduce motion", "Calmer, quicker animations to save battery")
}

enum class MatchMode(val label: String, val description: String) {
    ALL("ALL (AND)", "Trigger only when every IF condition is true"),
    ANY("ANY (OR)", "Trigger when any single IF condition is true")
}

enum class ConditionJoiner(val label: String) {
    AND("AND"),
    OR("OR")
}

enum class EndBehavior(val displayName: String, val description: String) {
    KEEP_CHANGES("Keep changes", "Leave volume, brightness, ringer & wallpaper as set"),
    RESTORE_PREVIOUS("Revert earlier state", "Restore previous ringer, volumes, brightness & wallpaper"),
    RUN_FOLLOWUP("Run follow-up action", "Run one extra action right after this routine finishes")
}

data class AppSettingsPrefs(
    val themeMode: ThemeMode = ThemeMode.BLACK,
    val fontScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val clickSoundEnabled: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.PERFORMANCE,
    val screenTransition: ScreenTransitionStyle = ScreenTransitionStyle.FADE,
    val screenSpeed: ScreenSpeedMode = ScreenSpeedMode.FASTEST,
    val lightPreset: LightPreset = LightPreset.OCEAN,
    val lightStyle: LightRenderStyle = LightRenderStyle.SMOOTH,
    val cardCornerStyle: CardCornerStyle = CardCornerStyle.BALANCED,
    val glowIntensity: Float = 0.72f,
    val autoCheckUpdatesEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val lastUpdateCheckMillis: Long = 0L
)

enum class ConditionType(
    val displayName: String,
    val subtitle: String,
    val category: String
) {
    // Modes & Manual
    MODE_ACTIVE("Mode active", "When a specific Mode is turned on", "Modes"),
    MANUAL("Start manually", "Run whenever you tap the routine", "Everyday"),

    // Hardware Sensors (live via SensorMonitorService)
    SHAKE_PHONE("Phone shaken", "Gyro / accelerometer shake gesture (sensitivity)", "Sensors"),
    TWIST_GESTURE("Double wrist twist", "Quick gyroscope rotation around axis", "Sensors"),
    FLIP_FACE_DOWN("Flipped face down", "Phone placed screen-down on flat surface", "Sensors"),
    PROXIMITY_NEAR("Proximity covered", "Hand wave or pocket covers top sensor", "Sensors"),
    LIGHT_BELOW("Dark room (lux)", "Ambient light drops below threshold lux", "Sensors"),
    LIGHT_ABOVE("Bright light (lux)", "Sunlight / bright room above lux", "Sensors"),
    MAGNET_DETECTED("Magnetic dock / field", "Strong magnetic field near magnetometer", "Sensors"),
    STEP_MOTION("Walking / step motion", "Step detector senses movement", "Sensors"),
    PRESSURE_CHANGE("Barometer pressure", "Air pressure shifts (S24 Ultra barometer)", "Sensors"),

    // Time & Place
    SPECIFIC_TIME("Specific time", "At an exact hour and minute", "Time"),
    TIME_PERIOD("Time period", "Start–end range (supports overnight)", "Time"),
    PLACE("Place (geofence)", "Arriving within radius of GPS coordinates", "Place"),

    // Connections (with real device fetching!)
    WIFI_NETWORK("Wi-Fi network", "Connected to a specific Wi-Fi SSID", "Connections"),
    WIFI_STRENGTH("Wi-Fi strength", "Signal bars above/below threshold", "Connections"),
    WIFI_STATE("Wi-Fi on / off", "When Wi-Fi radio is enabled or disabled", "Connections"),
    BLUETOOTH_DEVICE("Bluetooth device", "Pick from real paired Bluetooth devices", "Connections"),
    NFC_TAGGED("NFC tag", "When an NFC tag is scanned", "Connections"),
    FLIGHT_MODE("Flight mode", "When Airplane mode is turned on or off", "Connections"),
    MOBILE_DATA("Mobile data", "Cellular data state / SIM selection", "Connections"),
    MOBILE_HOTSPOT("Mobile Hotspot", "When phone hotspot is active", "Connections"),

    // Connected devices (from Samsung screenshot!)
    ANDROID_AUTO_CONNECTED("Android Auto", "Connected to car display / projection", "Connected"),
    SAMSUNG_DEX("Samsung DeX / Desktop", "External desktop / DeX display active", "Connected"),
    SMART_VIEW("Smart View / Cast", "Screen casting / wireless display active", "Connected"),
    LINK_TO_WINDOWS("Link to Windows", "Phone companion PC link state", "Connected"),
    MULTI_CONTROL("Multi control", "Cross-device keyboard/mouse link", "Connected"),

    // Device (from Samsung screenshot!)
    HEADPHONES_CONNECTED("Wired headphones", "Headset or USB-C audio plugged in", "Device"),
    CHARGING_CONNECTED("Charging status", "USB, AC, or wireless charger connected", "Device"),
    BATTERY_BELOW("Battery below %", "Battery level drops below threshold", "Device"),
    BATTERY_ABOVE("Battery above %", "Battery level rises above threshold", "Device"),
    BATTERY_LOW("Battery low alert", "System triggers low-battery alert", "Device"),
    POWER_SAVING("Power saving mode", "When Android Battery Saver is active", "Device"),
    RINGER_MODE("Sound mode", "Normal, Vibrate, or Silent ringer", "Device"),
    DARK_MODE("Dark mode", "When system dark theme is active", "Device"),

    // Events (from Samsung screenshot!)
    APP_OPENED("App opened", "Pick an installed app (needs Usage Access)", "Events"),
    GAME_PLAYED("Game is being played", "When a game launches in foreground", "Events"),
    SMS_KEYWORD("Message received", "Secret hashed passphrase + sender allowlist", "Events"),
    NOTIFICATION_RECEIVED("Notification received", "Matches app or notification keyword", "Events"),
    MEDIA_PLAYING("Media is being played", "When music or video audio is playing", "Events"),
    SCREEN_STATE("Screen lock / unlock", "When screen is locked or unlocked", "Events"),
    INCOMING_CALL("Incoming call", "When phone is ringing", "Events"),
    DURING_CALL("During call", "While an active call is connected", "Events"),
    CALL_ENDED("Call ended", "Right after a call finishes", "Events"),

    // Clock (from Samsung screenshot!)
    ALARM_RINGING("Alarm ringing", "When a clock alarm starts ringing", "Clock"),
    ALARM_DISMISSED("Alarm dismissed", "When an alarm is dismissed", "Clock"),

    // Routines+ (from Samsung screenshot!)
    S_PEN_ACTION("S Pen action", "S24 Ultra stylus / air action", "Routines+"),
    BUTTON_ACTION("Side button action", "Quick double-press or shortcut trigger", "Routines+")
}

data class RoutineCondition(
    val type: ConditionType,
    val textParam: String = "",
    val intParam: Int = 0,
    val startMinute: Int = 19 * 60,
    val endMinute: Int = 7 * 60,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val boolParam: Boolean = true,
    val secretSalt: String = "",
    val secretHash: String = "",
    val trustedSenders: Set<String> = emptySet(),
    val label: String = "",
    /** Boolean operator connecting THIS condition to the PREVIOUS one (ignored for index 0). */
    val joinWithPrev: ConditionJoiner = ConditionJoiner.AND,
    /** Whether keyword matching is case-sensitive (for SMS & Notification triggers). */
    val caseSensitive: Boolean = false
)

enum class ActionType(
    val displayName: String,
    val shortDescription: String,
    val category: String,
    val needsOsNote: String? = null
) {
    DELAY("Wait before next action", "Pause seconds before next step", "Flow"),

    PLAY_AUDIO_STANDALONE(
        "Play audio file (standalone)",
        "Plays local clip via transient focus — never replaces music player",
        "Sound"
    ),
    PLAY_SIREN(
        "Play emergency siren",
        "Synthesized dual-tone alarm siren (works even on silent)",
        "Sound"
    ),
    SET_VOLUME("Set volume level", "Set Alarm, Ring, and Media volume (%)", "Sound"),
    SET_RINGER_MODE(
        "Sound mode",
        "Switch between Normal, Vibrate, or Silent",
        "Sound",
        needsOsNote = "Silent mode may require Do Not Disturb access."
    ),
    SPEAK_TEXT("Read text aloud (TTS)", "Speaks custom message with transient focus", "Sound"),

    SEND_LIVE_LOCATION(
        "Send live location SMS",
        "Sends fresh GPS link, accuracy & battery % to predefined number(s)",
        "Security"
    ),
    LOCK_SCREEN("Lock screen", "Locks immediately via minimal Device Admin", "Security"),
    SET_LOST_WALLPAPER(
        "Set temporary lost wallpaper",
        "Displays return details & backs up original wallpaper",
        "Security"
    ),
    SHOW_LOST_SCREEN(
        "Show return-phone card",
        "Full-screen owner contact overlay above lock screen",
        "Security"
    ),
    RECORD_AUDIO(
        "Record audio clip",
        "Saves private .m4a inside app vault for chosen duration",
        "Security"
    ),
    RECORD_VIDEO(
        "Record video clip",
        "Direct Camera2 capture (Front/Rear + chosen duration) saved to vault",
        "Security"
    ),
    TAKE_PHOTO(
        "Take photo",
        "Direct Camera2 photo (Front or Rear camera) saved privately to vault",
        "Security"
    ),

    OPEN_APP("Open an app", "Launch any installed app on your phone", "Apps"),
    TOGGLE_FLASHLIGHT("Flashlight (On / Off / Toggle)", "Control or flip camera torch state", "Device"),
    SET_BRIGHTNESS(
        "Screen brightness",
        "Sets brightness if Modify System Settings is allowed",
        "Device",
        needsOsNote = "Requires 'Modify system settings' permission."
    ),
    TOGGLE_BATTERY_SAVER(
        "Power saving",
        "Enables directly with Pro ADB unlock or opens Battery Saver",
        "Device",
        needsOsNote = "Silent toggle requires one-time Pro Mode (ADB) setup — see Settings → Pro Mode."
    ),
    TOGGLE_DND(
        "Do not disturb",
        "Toggles DND when Notification Policy access is granted",
        "Device",
        needsOsNote = "Requires Do Not Disturb access permission."
    ),
    VIBRATE("Vibrate", "Plays a crisp tactile alert pattern", "Device"),
    SHOW_NOTIFICATION("Show notification", "Posts a custom alert notification", "Apps"),

    TOGGLE_WIFI(
        "Wi-Fi (On / Off)",
        "Turns Wi-Fi ON/OFF directly on Android 8–9 or with Pro ADB; opens panel on Android 10+",
        "Connections",
        needsOsNote = "Android 10+ blocks silent Wi-Fi toggles without Pro Mode (ADB) — see Settings → Pro Mode."
    ),
    TOGGLE_MOBILE_DATA(
        "Mobile data (On / Off)",
        "Turns Mobile Data ON/OFF silently with Pro ADB or opens Data panel",
        "Connections",
        needsOsNote = "Tip: Keep Mobile Data ON always for Lost Mode. Silent toggle needs Settings → Pro Mode (ADB)."
    ),
    TOGGLE_LOCATION(
        "Location / GPS (On / Off)",
        "Turns Location ON/OFF silently with Pro ADB or opens Location settings",
        "Connections",
        needsOsNote = "Tip: Keep Location ON always for Lost Mode. Silent toggle needs Settings → Pro Mode (ADB)."
    ),
    OPEN_BLUETOOTH_PANEL("Open Bluetooth settings", "Jumps to connected Bluetooth devices", "Connections")
}

data class RoutineAction(
    val type: ActionType,
    val durationSeconds: Int = 2,
    val intValue: Int = 100,
    val textValue: String = "",
    val uriString: String = "",
    val boolValue: Boolean = true,
    val label: String = ""
)

data class Routine(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val isMode: Boolean = false,
    val iconKey: String = "routine",
    val isEnabled: Boolean = true,
    val conditionMatchMode: MatchMode = MatchMode.ALL,
    val conditions: List<RoutineCondition> = emptyList(),
    val actions: List<RoutineAction> = emptyList(),
    val cooldownSeconds: Int = 30,
    val lastTriggeredMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val endBehavior: EndBehavior = EndBehavior.KEEP_CHANGES,
    val followUpAction: RoutineAction? = null
)

data class UserProfile(
    val name: String = "",
    val bio: String = "",
    val emailOrPhone: String = "",
    val photoPath: String = ""
)

data class LostModeProfile(
    val ownerName: String = "",
    val contactPhone: String = "",
    val message: String = "Lost phone — please call the number below to return it safely.",
    val rewardNote: String = ""
)

data class VaultRecording(
    val fileName: String,
    val absolutePath: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val createdAtMillis: Long,
    val isPhoto: Boolean = false
)

data class InstalledAppRef(
    val packageName: String,
    val label: String
)

data class HardwareSensorInfo(
    val name: String,
    val type: Int,
    val vendor: String,
    val powerMa: Float,
    val maxRange: Float
)

data class BluetoothDeviceRef(
    val name: String,
    val address: String,
    val isConnected: Boolean = false
)

data class SimCardRef(
    val slotIndex: Int,
    val carrierName: String,
    val displayName: String,
    val subscriptionId: Int
)

data class ConnectedDevicesState(
    val bluetoothDevices: List<BluetoothDeviceRef> = emptyList(),
    val simCards: List<SimCardRef> = emptyList(),
    val currentWifiSsid: String = "",
    val isWifiOn: Boolean = false,
    val isAndroidAutoInstalled: Boolean = false,
    val isAndroidAutoActive: Boolean = false,
    val hasBluetoothPerm: Boolean = false,
    val hasPhoneStatePerm: Boolean = false,
    val hasLocationPerm: Boolean = false
)
