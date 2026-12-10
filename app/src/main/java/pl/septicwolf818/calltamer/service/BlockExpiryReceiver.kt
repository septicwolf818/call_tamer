package pl.septicwolf818.calltamer.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.septicwolf818.calltamer.domain.BlockExpiryScheduler
import pl.septicwolf818.calltamer.data.repository.BlockRepository
import javax.inject.Inject

@AndroidEntryPoint
class BlockExpiryReceiver : BroadcastReceiver() {

    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        Log.i("BlockExpiryReceiver", "onReceive action=${intent.action} ruleId=${intent.getLongExtra(BlockExpiryScheduler.EXTRA_RULE_ID, -1L)}")
        val ruleId = intent.getLongExtra(BlockExpiryScheduler.EXTRA_RULE_ID, -1L)
        if (ruleId == -1L) {
            Log.i("BlockExpiryReceiver", "ruleId==-1, returning (no extra)")
            return
        }
        Log.i("BlockExpiryReceiver", "fetching rule $ruleId")
        CoroutineScope(Dispatchers.IO).launch {
            val rule = blockRepository.getRuleById(ruleId)
            Log.i("BlockExpiryReceiver", "rule=$rule")
            if (rule != null) {
                blockRepository.deactivateRule(ruleId)
                notificationHelper.notifyBlockExpired(ruleId, rule.rawNumberDisplay)
            } else {
                Log.w("BlockExpiryReceiver", "rule null for $ruleId, no notification")
            }
        }
    }
}
