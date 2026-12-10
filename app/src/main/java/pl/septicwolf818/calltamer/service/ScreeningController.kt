package pl.septicwolf818.calltamer.service

import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central owner of the persistent [ScreeningService] foreground service.
 *
 * The foreground service keeps the app process alive (LMK-protected) while there
 * is at least one active block. This is required because:
 *   * AlarmManager.setExactAndAllowWhileIdle does NOT restart a killed process on
 *     this device, so without process protection block-expiry notifications silently fail.
 *   * CallTamerScreenService is bound by the system on incoming calls and has no
 *     process protection, so it cannot screen calls if the process is dead.
 *
 * [syncActiveBlocks] reconciles the running state with the number of active rules:
 *   * count > 0  -> start the FGS (if not already running)
 *   * count == 0 -> stop the FGS (if running)
 *
 * It is idempotent and safe to call from any component. It is typically driven by
 * observing the live rule flow in [CallTamerApp] (which re-asserts the FGS on every
 * process start, including boot).
 */
@Singleton
class ScreeningController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var isRunning = false
    private val serviceIntent = Intent(context, ScreeningService::class.java)

    fun syncActiveBlocks(activeCount: Int) {
        if (activeCount > 0) {
            startIfNotRunning()
        } else {
            stopIfRunning()
        }
    }

    private fun startIfNotRunning() {
        if (isRunning) return
        try {
            // startForegroundService() is the correct API on O+ (and minSdk 33)
            // to launch a foreground service from a non-activity context.
            context.startForegroundService(serviceIntent)
            isRunning = true
            Log.i("ScreeningController", "started FGS")
        } catch (e: Exception) {
            // e.g. IllegalForegroundServiceException if launched from a background
            // context on some API levels; the FGS will be re-asserted on the next
            // foreground activity (MainActivity.onResume) / process start.
            Log.e("ScreeningController", "Failed to start FGS", e)
        }
    }

    private fun stopIfRunning() {
        if (!isRunning) return
        try {
            context.stopService(serviceIntent)
            isRunning = false
            Log.i("ScreeningController", "stopped FGS")
        } catch (e: Exception) {
            Log.e("ScreeningController", "Failed to stop FGS", e)
            isRunning = false
        }
    }
}
