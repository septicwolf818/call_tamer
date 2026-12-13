package pl.septicwolf818.calltamer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import pl.septicwolf818.calltamer.data.repository.BlockRepository
import pl.septicwolf818.calltamer.service.NotificationHelper
import pl.septicwolf818.calltamer.service.ScreeningController
import pl.septicwolf818.calltamer.worker.ExpiryReconciliationWorker
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CallTamerApp : Application(), Configuration.Provider {

    // Hilt instantiates the Application via a no-arg constructor and then does
    // field injection (as with the original app). A parameterized @Inject
    // constructor would remove the no-arg constructor the system requires.
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var screeningController: ScreeningController
    // Create notification channels at app startup so Android's notification
    // settings can show them before the screening role/service is activated.
    @Inject lateinit var notificationHelper: NotificationHelper

    private val appScope = CoroutineScope(Dispatchers.Main)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        ExpiryReconciliationWorker.enqueue(this)
        observeActiveRulesAndSyncScreening()
    }

    /**
     * Keeps the persistent foreground service in sync with the number of active
     * blocks. Running across the app process lifetime means:
     *   * it (re)starts the FGS whenever the process starts with >= 1 active
     *     block (including after boot, or after the process was killed in the
     *     background and relaunched),
     *   * it stops the FGS when the last block expires / is unblocked,
     *   * it re-asserts whenever the rule set changes while the process is alive.
     */
    private fun observeActiveRulesAndSyncScreening() {
        appScope.launch {
            blockRepository.observeActiveRules().collect { rules ->
                screeningController.syncActiveBlocks(rules.size)
            }
        }
    }
}
