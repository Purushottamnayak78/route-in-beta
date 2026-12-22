package com.pulseroutines.app.domain.model

enum class TriggerType(
    val displayName: String,
    val subtitle: String,
    val category: String
) {
    ANDROID_AUTO_CONNECTED(
        "Android Auto Connected",
        "When phone connects to your car display",
        "Driving"
    ),
    BLUETOOTH_CONNECTED(
        "Bluetooth Device Connected",
        "When a specific car or speaker connects",
        "Connections"
    ),
    SMS_KEYWORD(
        "Secret SMS Received",
        "When a message contains your hashed passphrase",
        "Security"
    ),
    HEADPHONES_CONNECTED(
        "Headphones Connected",
        "When wired headset plugs in",
        "Connections"
    ),
    CHARGING_CONNECTED(
        "Charging Started",
        "When power cable is connected",
        "Battery"
    ),
    BATTERY_LOW(
        "Battery Low",
        "When system triggers low battery alert",
        "Battery"
    ),
    MANUAL(
        "Manual Quick-Run",
        "Run anytime with one tap inside the app",
        "Everyday"
    )
}

enum class ActionType(
    val displayName: String,
    val shortDescription: String,
    val needsOsNote: String? = null
) {
    DELAY(
        "Wait / Delay",
        "Pause for a set number of seconds before the next step"
    ),
    PLAY_AUDIO_STANDALONE(
        "Play Audio File (Standalone)",
        "Plays your selected clip using transient audio focus without opening or replacing your music player"
    ),
    SEND_LIVE_LOCATION(
        "Send Live Location SMS",
        "Replies with GPS coordinates link, battery %, and timestamp"
    ),
    LOCK_SCREEN(
        "Lock Screen",
        "Immediately locks the phone using minimal Device Admin"
    ),
    MAX_VOLUME(
        "Set Volume to Maximum",
        "Raises Alarm, Ring, and Media volumes to 100%"
    ),
    PLAY_SIREN(
        "Play Emergency Siren",
        "Synthesized dual-tone alarm siren (works even on silent)"
    ),
    SET_LOST_WALLPAPER(
        "Apply Lost-Mode Wallpaper",
        "Temporarily sets wallpaper with your return details (auto-backup)"
    ),
    SHOW_LOST_SCREEN(
        "Show Return-Phone Screen",
        "Full-screen owner contact card visible over lock screen"
    ),
    TOGGLE_BATTERY_SAVER(
        "Toggle Battery Saver",
        "Attempts Battery Saver toggle or opens Battery Saver screen",
        needsOsNote = "Automatic only if WRITE_SECURE_SETTINGS is granted via ADB; otherwise opens Battery Saver settings."
    ),
    TOGGLE_WIFI_DATA(
        "Wi-Fi & Mobile Data On",
        "Enables Wi-Fi on Android 8–9 or opens Internet panel on Android 10+",
        needsOsNote = "Android 10+ restricts silent background Wi-Fi/Data toggles for security; opens quick panel or prompts."
    ),
    TOGGLE_FLASHLIGHT(
        "Flashlight On / Off",
        "Turns camera torch on or off natively"
    ),
    RECORD_AUDIO(
        "Record Audio Clip",
        "Records private .m4a clip into encrypted app storage (visible mic indicator)"
    ),
    RECORD_VIDEO(
        "Record Video Clip",
        "Opens camera recorder and saves privately in app vault"
    ),
    SPEAK_TEXT(
        "Speak Message (TTS)",
        "Reads custom text aloud using transient focus"
    ),
    VIBRATE(
        "Vibrate Alert",
        "Triggers a strong vibration pattern"
    ),
    SHOW_NOTIFICATION(
        "Show Alert Notification",
        "Posts a high-priority status notification"
    )
}

data class RoutineAction(
    val type: ActionType,
    val durationSeconds: Int = 2,
    val textValue: String = "",
    val uriString: String = "",
    val boolValue: Boolean = true,
    val label: String = ""
)

data class Routine(
    val id: Long = 0L,
    val name: String,
    val description: String,
    val iconKey: String = "car",
    val isEnabled: Boolean = true,
    val triggerType: TriggerType,
    val triggerParam: String = "",
    val triggerSecretSalt: String = "",
    val triggerSecretHash: String = "",
    val trustedSenders: Set<String> = emptySet(),
    val cooldownSeconds: Int = 30,
    val actions: List<RoutineAction>,
    val lastTriggeredMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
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
