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
 * `mediaPlayback` is the foreground-service type with no runtime grant requirement
 * (only the FOREGROUND_SERVICE permission, declared in the manifest) and no time
 * limit, so it survives the whole background session.
 *
 * [ScreeningController] owns the start/stop decision; this service only raises
 * the ongoing foreground notification.
 */
@AndroidEntryPoint
class ScreeningService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main)

    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            val count = blockRepository.getAllActiveRules().count { it.isActive }
            startForeground(
                NotificationHelper.FGS_NOTIFICATION_ID,
                notificationHelper.buildScreeningNotification(count)
            )
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): android.os.IBinder? {
        // This is a pure foreground service, not a bound service.
        return null
    }

    override fun onDestroy() {
        scope.cancel()
    }
}
