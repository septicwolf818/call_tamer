package pl.septicwolf818.calltamer.service

import android.app.Service
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import pl.septicwolf818.calltamer.data.repository.BlockRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Persistent foreground service that pins the app process alive while there is
 * at least one active block.
 *
 * Why a foreground service (and not just a regular service):
 *   * AlarmManager.setExactAndAllowWhileIdle does NOT restart a killed process
 *     (empirically confirmed on this device), so without process protection the
 *     block-expiry notification silently fails.
 *   * CallTamerScreenService is bound by the system on incoming calls and has no
 *     process protection, so it cannot screen calls if the process is dead.
 *
 * A foreground service is pinned by the OS (LMK-protected), so both the exact
 * alarm AND the call-screening path keep working through the full background
 * session, including when the user closes the app.
 *
 * `phoneCall` is the foreground-service type that matches this app's purpose.
 * It is a dangerous permission on Android 14+ (API 34), requiring runtime user
 * consent (requested in the onboarding wizard). It carries no time restriction,
 * so it survives the whole background session.
 *
 * [ScreeningController] owns the start/stop decision; this service only raises
 * the ongoing foreground notification.
 */
@AndroidEntryPoint
class ScreeningService : Service() {

    companion object {
        const val EXTRA_ACTIVE_BLOCK_COUNT =
            "pl.septicwolf818.calltamer.extra.ACTIVE_BLOCK_COUNT"

        private const val UNKNOWN_ACTIVE_BLOCK_COUNT = -1
    }

    private val scope = CoroutineScope(Dispatchers.Main)

    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val requestedCount = intent?.getIntExtra(
            EXTRA_ACTIVE_BLOCK_COUNT,
            UNKNOWN_ACTIVE_BLOCK_COUNT
        ) ?: UNKNOWN_ACTIVE_BLOCK_COUNT

        if (requestedCount != UNKNOWN_ACTIVE_BLOCK_COUNT) {
            updateForegroundNotification(requestedCount, startId)
        } else {
            // START_STICKY can restart the service without the original Intent.
            scope.launch {
                val count = blockRepository.getAllActiveRules().count { it.isActive }
                updateForegroundNotification(count, startId)
            }
        }
        return START_STICKY
    }

    private fun updateForegroundNotification(activeCount: Int, startId: Int) {
        if (activeCount < 1) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return
        }

        // Reusing the foreground notification ID replaces its contents in place
        // when the active-block count changes.
        startForeground(
            NotificationHelper.FGS_NOTIFICATION_ID,
            notificationHelper.buildScreeningNotification(activeCount)
        )
    }

    override fun onBind(intent: Intent?): android.os.IBinder? {
        // This is a pure foreground service, not a bound service.
        return null
    }

    override fun onDestroy() {
        scope.cancel()
    }
}
