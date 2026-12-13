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
 * [syncActiveBlocks] reconciles the running state and notification with the
 * number of active rules:
 *   * count > 0  -> start the FGS or update its notification when count changes
 *   * count == 0 -> stop the FGS (if running), removing its notification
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
    private var lastActiveCount = 0
    private val serviceIntent = Intent(context, ScreeningService::class.java)

    fun syncActiveBlocks(activeCount: Int) {
        if (activeCount < 1) {
            lastActiveCount = 0
            stopIfRunning()
        } else if (!isRunning || activeCount != lastActiveCount) {
            startOrUpdate(activeCount)
        }
    }

    private fun startOrUpdate(activeCount: Int) {
        val intent = Intent(serviceIntent)
            .putExtra(ScreeningService.EXTRA_ACTIVE_BLOCK_COUNT, activeCount)
        try {
            // Calling startForegroundService for an already-running service
            // delivers a new start command, allowing it to refresh the same
            // foreground notification ID with the latest active count.
            context.startForegroundService(intent)
            isRunning = true
            lastActiveCount = activeCount
            Log.i("ScreeningController", "started/updated FGS count=$activeCount")
        } catch (e: Exception) {
            // e.g. IllegalForegroundServiceException if launched from a background
            // context on some API levels; the FGS will be re-asserted on the next
            // foreground activity (MainActivity.onResume) / process start.
            Log.e("ScreeningController", "Failed to start/update FGS", e)
            isRunning = false
            lastActiveCount = 0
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
