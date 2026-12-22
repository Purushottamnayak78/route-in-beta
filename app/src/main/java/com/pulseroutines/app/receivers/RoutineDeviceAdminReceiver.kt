package com.pulseroutines.app.receivers

import android.app.admin.DeviceAdminReceiver

/**
 * Minimal Device Admin receiver requesting ONLY <force-lock /> so Lost Mode routines
 * can immediately lock the screen. Requests zero wipe or password-reset policies.
 */
class RoutineDeviceAdminReceiver : DeviceAdminReceiver()
