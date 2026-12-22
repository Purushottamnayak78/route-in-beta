package com.pulseroutines.app.engine

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pulseroutines.app.MainActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.R
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.HardwareSensorInfo
import com.pulseroutines.app.domain.model.Routine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Battery-smart foreground sensor service that listens ONLY to the exact hardware sensors
 * required by currently enabled routines (Gyroscope, Accelerometer, Proximity, Light,
 * Magnetometer, Step Detector, Barometer) and stops itself automatically when none are enabled.
 */
class SensorMonitorService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var sensorManager: SensorManager

    @Volatile
    private var cachedRoutines: List<Routine> = emptyList()

    @Volatile
    private var lastTriggerMap = mutableMapOf<Long, Long>()

    @Volatile
    private var wasFaceDown = false

    @Volatile
    private var wasNear = false

    @Volatile
    private var lastPressureHpa: Float = -1f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat(buildNotification("Sensor triggers active", "Monitoring enabled routines"))

        val app = applicationContext as PulseRoutinesApp
        scope.launch {
            app.routineRepository.routinesFlow.collectLatest { all ->
                val sensorRoutines = all.filter { r ->
                    r.isEnabled && r.conditions.any { isSensorCondition(it.type) }
                }
                cachedRoutines = sensorRoutines
                if (sensorRoutines.isEmpty()) {
                    sensorManager.unregisterListener(this@SensorMonitorService)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    registerNeededSensors(sensorRoutines)
                }
            }
        }
        return START_STICKY
    }

    private fun registerNeededSensors(routines: List<Routine>) {
        sensorManager.unregisterListener(this)
        val types = routines.flatMap { it.conditions }.map { it.type }.toSet()

        if (ConditionType.SHAKE_PHONE in types || ConditionType.FLIP_FACE_DOWN in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
        if (ConditionType.TWIST_GESTURE in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
        if (ConditionType.PROXIMITY_NEAR in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
        if (ConditionType.LIGHT_BELOW in types || ConditionType.LIGHT_ABOVE in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
        if (ConditionType.MAGNET_DETECTED in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
        if (ConditionType.STEP_MOTION in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
        if (ConditionType.PRESSURE_CHANGE in types) {
            sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
        updateNotification(
            "Sensors active (${routines.size})",
            types.joinToString(", ") { it.displayName }.take(64)
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val routines = cachedRoutines
        if (routines.isEmpty()) return

        val now = System.currentTimeMillis()
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                // Shake check per routine's sensitivity threshold (default 15 m/s²)
                routines.filter { r -> r.conditions.any { it.type == ConditionType.SHAKE_PHONE } }
                    .forEach { routine ->
                        val threshold = routine.conditions
                            .firstOrNull { it.type == ConditionType.SHAKE_PHONE }
                            ?.intParam?.takeIf { it > 0 }?.toFloat() ?: 15f
                        if (SensorGestureDetector.isShake(x, y, z, threshold)) {
                            fireSensorEvent(routine, ConditionType.SHAKE_PHONE, "Phone shaken", now)
                        }
                    }

                val faceDown = SensorGestureDetector.isFaceDown(z)
                if (faceDown && !wasFaceDown) {
                    routines.forEach {
                        fireSensorEvent(it, ConditionType.FLIP_FACE_DOWN, "Flipped face down", now)
                    }
                }
                wasFaceDown = faceDown
            }

            Sensor.TYPE_GYROSCOPE -> {
                if (SensorGestureDetector.isTwist(event.values[0], event.values[1], event.values[2])) {
                    routines.forEach {
                        fireSensorEvent(it, ConditionType.TWIST_GESTURE, "Gyro wrist twist", now)
                    }
                }
            }

            Sensor.TYPE_PROXIMITY -> {
                val isNear = event.values[0] < (event.sensor.maximumRange * 0.5f)
                if (isNear && !wasNear) {
                    routines.forEach {
                        fireSensorEvent(it, ConditionType.PROXIMITY_NEAR, "Proximity covered", now)
                    }
                }
                wasNear = isNear
            }

            Sensor.TYPE_LIGHT -> {
                val lux = event.values[0]
                routines.forEach { r ->
                    val darkCond = r.conditions.firstOrNull { it.type == ConditionType.LIGHT_BELOW }
                    if (darkCond != null && lux <= darkCond.intParam.coerceAtLeast(1)) {
                        fireSensorEvent(r, ConditionType.LIGHT_BELOW, "Light ${lux.toInt()} lux", now, lightLux = lux)
                    }
                    val brightCond = r.conditions.firstOrNull { it.type == ConditionType.LIGHT_ABOVE }
                    if (brightCond != null && lux >= brightCond.intParam.coerceAtLeast(10)) {
                        fireSensorEvent(r, ConditionType.LIGHT_ABOVE, "Light ${lux.toInt()} lux", now, lightLux = lux)
                    }
                }
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                val mag = SensorGestureDetector.magneticFieldMagnitude(
                    event.values[0], event.values[1], event.values[2]
                )
                if (mag >= 95f) {
                    routines.forEach {
                        fireSensorEvent(it, ConditionType.MAGNET_DETECTED, "Magnet (${mag.toInt()} µT)", now, magnetUt = mag)
                    }
                }
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                routines.forEach {
                    fireSensorEvent(it, ConditionType.STEP_MOTION, "Step detected", now)
                }
            }

            Sensor.TYPE_PRESSURE -> {
                val hpa = event.values[0]
                if (lastPressureHpa > 0f && kotlin.math.abs(hpa - lastPressureHpa) >= 0.6f) {
                    routines.forEach {
                        fireSensorEvent(it, ConditionType.PRESSURE_CHANGE, "Pressure ${hpa.toInt()} hPa", now)
                    }
                }
                lastPressureHpa = hpa
            }
        }
    }

    private fun fireSensorEvent(
        routine: Routine,
        type: ConditionType,
        label: String,
        nowMillis: Long,
        lightLux: Float = 100f,
        magnetUt: Float = 45f
    ) {
        if (routine.conditions.none { it.type == type }) return
        val last = maxOf(lastTriggerMap[routine.id] ?: 0L, routine.lastTriggeredMillis)
        val minCooldownMs = maxOf(2_500L, routine.cooldownSeconds.coerceAtLeast(2) * 1000L)
        if (nowMillis - last < minCooldownMs) return

        val snapshot = DeviceControlHelper.buildCurrentSnapshot(
            context = this,
            eventType = type
        ).copy(
            lightLux = lightLux,
            magnetMicroTesla = magnetUt,
            sensorEventActive = true
        )

        if (TriggerMatcher.shouldTrigger(routine.copy(lastTriggeredMillis = last), snapshot)) {
            lastTriggerMap[routine.id] = nowMillis
            RoutineExecutorService.startRoutine(this, routine.id, label)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(SENSOR_NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(SENSOR_NOTIF_ID, notification)
        }
    }

    private fun updateNotification(title: String, text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(SENSOR_NOTIF_ID, buildNotification(title, text))
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, PulseRoutinesApp.RUNNER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
        scope.cancel()
    }

    companion object {
        private const val SENSOR_NOTIF_ID = 8200

        private val sensorTypes = setOf(
            ConditionType.SHAKE_PHONE,
            ConditionType.FLIP_FACE_DOWN,
            ConditionType.TWIST_GESTURE,
            ConditionType.PROXIMITY_NEAR,
            ConditionType.LIGHT_BELOW,
            ConditionType.LIGHT_ABOVE,
            ConditionType.MAGNET_DETECTED,
            ConditionType.STEP_MOTION,
            ConditionType.PRESSURE_CHANGE
        )

        fun isSensorCondition(type: ConditionType): Boolean = type in sensorTypes

        fun syncWithRoutines(context: Context, routines: List<Routine>) {
            val needed = routines.any { r -> r.isEnabled && r.conditions.any { isSensorCondition(it.type) } }
            val intent = Intent(context, SensorMonitorService::class.java)
            if (needed) {
                runCatching { ContextCompat.startForegroundService(context, intent) }
            } else {
                runCatching { context.stopService(intent) }
            }
        }

        fun listHardwareSensors(context: Context): List<HardwareSensorInfo> {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            return sm.getSensorList(Sensor.TYPE_ALL)
                .distinctBy { it.name }
                .sortedBy { it.name }
                .map {
                    HardwareSensorInfo(
                        name = it.name,
                        type = it.type,
                        vendor = it.vendor,
                        powerMa = it.power,
                        maxRange = it.maximumRange
                    )
                }
        }
    }
}
