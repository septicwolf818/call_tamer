package pl.septicwolf818.calltamer.ui.addblock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.septicwolf818.calltamer.data.model.BlockBehavior
import pl.septicwolf818.calltamer.data.model.BlockType
import pl.septicwolf818.calltamer.data.repository.BlockRepository
import pl.septicwolf818.calltamer.domain.BlockExpiryScheduler
import pl.septicwolf818.calltamer.domain.ContactNameResolver
import pl.septicwolf818.calltamer.domain.NumberNormalizer
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

@HiltViewModel
class DurationSelectionViewModel @Inject constructor(
    private val blockRepository: BlockRepository,
    private val numberNormalizer: NumberNormalizer,
    private val expiryScheduler: BlockExpiryScheduler,
    private val contactNameResolver: ContactNameResolver
) : ViewModel() {

    private val _state = MutableStateFlow(DurationSelectionState())
    val state: StateFlow<DurationSelectionState> = _state.asStateFlow()

    fun setPhoneNumber(number: String) {
        _state.value = _state.value.copy(phoneNumber = number)
    }

    fun setExistingRule(ruleId: Long) {
        viewModelScope.launch {
            val rule = blockRepository.getRuleById(ruleId) ?: return@launch
            _state.value = _state.value.copy(
                phoneNumber = rule.rawNumberDisplay,
                selectedBehavior = rule.behavior,
                selectedDuration = rule.blockType.toChoice(),
                existingRuleId = ruleId,
                customDateMillis = rule.expiresAt
            )
        }
    }

    fun setBehavior(behavior: BlockBehavior) {
        _state.value = _state.value.copy(selectedBehavior = behavior)
    }

    fun selectDuration(choice: DurationChoice) {
        _state.value = _state.value.copy(selectedDuration = choice)
    }

    fun selectCustomDate(millis: Long) {
        _state.value = _state.value.copy(
            selectedDuration = DurationChoice.CUSTOM,
            customDateMillis = millis
        )
    }

    fun clearSelections() {
        _state.value = _state.value.copy(selectedDuration = null, customDateMillis = null)
    }

    /** Creates (or updates) the block from the selected behavior + duration. */
    fun createBlock() {
        val current = _state.value
        if (current.isSaving) return
        val choice = current.selectedDuration ?: return
        val expiresAt = choice.toExpiry(current.customDateMillis)
        val blockType = if (expiresAt == null) BlockType.PERMANENT else BlockType.TEMPORARY
        saveBlock(blockType = blockType, expiresAt = expiresAt)
    }

    private fun saveBlock(blockType: BlockType, expiresAt: Long?) {
        val current = _state.value
        if (current.isSaving) return
        _state.value = current.copy(isSaving = true)

        viewModelScope.launch {
            val normalized = numberNormalizer.normalize(current.phoneNumber)
            val now = System.currentTimeMillis()
            val existingId = current.existingRuleId

            if (existingId != null) {
                val rule = blockRepository.getRuleById(existingId)
                if (rule != null) {
                    blockRepository.updateRule(
                        rule.copy(
                            blockType = blockType,
                            behavior = current.selectedBehavior,
                            expiresAt = expiresAt
                        )
                    )
                    if (expiresAt != null) {
                        expiryScheduler.scheduleExpiry(existingId, expiresAt)
                    } else {
                        expiryScheduler.cancelExpiry(existingId)
                    }
                }
            } else {
                val contactName = contactNameResolver.resolveName(current.phoneNumber)
                val ruleId = blockRepository.insertRule(
                    phoneNumberNormalized = normalized,
                    rawNumberDisplay = current.phoneNumber,
                    contactName = contactName,
                    blockType = blockType,
                    behavior = current.selectedBehavior,
                    createdAt = now,
                    expiresAt = expiresAt
                )

                if (expiresAt != null) {
                    expiryScheduler.scheduleExpiry(ruleId, expiresAt)
                }
            }

            _state.value = _state.value.copy(isSaving = false, saved = true)
        }
    }

    private fun DurationChoice.toExpiry(customDateMillis: Long?): Long? = when (this) {
        DurationChoice.TEMP_60 ->
            Instant.now().plus(Duration.ofMinutes(60L)).toEpochMilli()
        DurationChoice.TEMP_120 ->
            Instant.now().plus(Duration.ofMinutes(120L)).toEpochMilli()
        DurationChoice.TEMP_480 ->
            Instant.now().plus(Duration.ofMinutes(480L)).toEpochMilli()
        DurationChoice.UNTIL_TOMORROW -> {
            val zone = ZoneId.systemDefault()
            ZonedDateTime.now(zone)
                .toLocalDate()
                .plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        }
        DurationChoice.CUSTOM -> customDateMillis
        DurationChoice.PERMANENT -> null
    }

    private fun BlockType.toChoice(): DurationChoice = when (this) {
        BlockType.TEMPORARY -> DurationChoice.TEMP_60
        BlockType.PERMANENT -> DurationChoice.PERMANENT
    }
}
