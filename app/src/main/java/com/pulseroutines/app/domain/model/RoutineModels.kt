package com.pulseroutines.app.domain.model

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class MatchMode(val label: String, val description: String) {
    ALL("ALL (AND)", "Trigger only when every IF condition is true"),
    ANY("ANY (OR)", "Trigger when any single IF condition is true")
}

enum class ConditionType(
    val displayName: String,
    val subtitle: String,
    val category: String
) {
    // Hardware Sensors (works live via SensorMonitorService!)
    SHAKE_PHONE("Phone shaken", "Gyro / accelerometer shake gesture (set sensitivity)", "Sensors"),
    FLIP_FACE_DOWN("Flipped face down", "Phone placed screen-down on a flat surface", "Sensors"),
    TWIST_GESTURE("Double wrist twist", "Quick gyroscope rotation around phone axis", "Sensors"),
    PROXIMITY_NEAR("Proximity covered", "Hand wave or pocket covers top sensor", "Sensors"),
    LIGHT_BELOW("Dark room (light lux)", "Ambient light drops below threshold lux", "Sensors"),
    LIGHT_ABOVE("Bright light (lux)", "Sunlight / bright room above threshold lux", "Sensors"),
    MAGNET_DETECTED("Magnetic dock / field", "Strong magnetic field near magnetometer", "Sensors"),
    STEP_MOTION("Walking / step motion", "Step detector senses movement", "Sensors"),
    PRESSURE_CHANGE("Altitude / barometer", "Air pressure drops or rises (S24 Ultra barometer)", "Sensors"),

    // Connections
    ANDROID_AUTO_CONNECTED("Android Auto", "Connected to car display", "Connections"),
    BLUETOOTH_CONNECTED("Bluetooth device", "Specific car stereo or headset connects", "Connections"),
    WIFI_CONNECTED("Wi-Fi connected", "Connected to Wi-Fi (optional network name)", "Connections"),
    HEADPHONES_CONNECTED("Wired headphones", "Headset plugged into device", "Connections"),

    // Time & Schedule
    TIME_PERIOD("Time period", "Active during start–end time (supports overnight)", "Time"),

    // Battery & Power
    CHARGING_CONNECTED("Charging", "Device is plugged in / charging", "Battery"),
    BATTERY_BELOW("Battery below %", "Battery level drops below threshold", "Battery"),
    BATTERY_ABOVE("Battery above %", "Battery level rises above threshold", "Battery"),
    BATTERY_LOW("Battery low alert", "System triggers low-battery broadcast", "Battery"),

    // Device & Sound
    RINGER_MODE("Sound mode", "Normal, Vibrate, or Silent ringer", "Device"),
    SCREEN_STATE("Screen state", "When screen is locked or unlocked", "Device"),

    // Security & Messages
    SMS_KEYWORD("Secret SMS received", "Hashed passphrase from trusted sender", "Security"),

    // Manual
    MANUAL("Start manually", "Run whenever you tap the routine", "Everyday")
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
    val label: String = ""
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
        "Saves private .m4a inside app vault (visible mic indicator)",
        "Security"
    ),
    RECORD_VIDEO(
        "Record video clip",
        "Opens camera & saves privately inside app vault",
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
        "Enables directly with ADB privilege or opens Battery Saver",
        "Device",
        needsOsNote = "Silent toggle requires WRITE_SECURE_SETTINGS via ADB."
    ),
    TOGGLE_DND(
        "Do not disturb",
        "Toggles DND when Notification Policy access is granted",
        "Device",
        needsOsNote = "Requires Do Not Disturb access permission."
    ),
    VIBRATE("Vibrate", "Plays a crisp tactile alert pattern", "Device"),
    SHOW_NOTIFICATION("Show notification", "Posts a custom alert notification", "Apps"),

    TOGGLE_WIFI_DATA(
        "Wi-Fi & Mobile data",
        "Toggles Wi-Fi on Android 8–9 or opens Internet panel on 10+",
        "Connections",
        needsOsNote = "Android 10+ restricts silent background Wi-Fi/Data toggles."
    ),
    OPEN_BLUETOOTH_PANEL("Open Bluetooth settings", "Jumps to connected Bluetooth devices", "Connections")
}

data class RoutineAction(
    val type: ActionType,
    val durationSeconds: Int = 2,
    /** For TOGGLE_FLASHLIGHT: 0=OFF, 1=ON, 2=TOGGLE(flip!) */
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
    val createdAtMillis: Long = System.currentTimeMillis()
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
    val createdAtMillis: Long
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
