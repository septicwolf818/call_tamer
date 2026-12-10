package pl.septicwolf818.calltamer.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.septicwolf818.calltamer.data.repository.BlockRepository
import pl.septicwolf818.calltamer.domain.BlockExpiryScheduler
import javax.inject.Inject

/**
 * Reschedules all active expiry alarms after device reboot, since
 * AlarmManager alarms are cleared on reboot.
 *
 * Also re-asserts the persistent [ScreeningService] foreground service so the
 * process is kept alive (LMK-protected) for the remainder of the session,
 * which is required for the exact-alarm expiry path to fire.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var expiryScheduler: BlockExpiryScheduler
    @Inject lateinit var screeningController: ScreeningController

    override fun onReceive(context: Context, intent: Intent) {
        Log.i("BootReceiver", "onReceive action=${intent.action} pid=${Process.myPid()}")
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        CoroutineScope(Dispatchers.IO).launch {
            val activeRules = blockRepository.getAllActiveRules()
            Log.i("BootReceiver", "activeRules=${activeRules.map { Pair(it.id.toString(), it.expiresAt?.toString() + " (active)") }}")
            val pairs = activeRules
                .filter { it.expiresAt != null }
                .map { BlockExpiryScheduler.LongPair(it.id, it.expiresAt!!) }
            Log.i("BootReceiver", "pairs=$pairs")
            expiryScheduler.rescheduleAll(pairs)
            screeningController.syncActiveBlocks(activeRules.size)
        }
    }
}
