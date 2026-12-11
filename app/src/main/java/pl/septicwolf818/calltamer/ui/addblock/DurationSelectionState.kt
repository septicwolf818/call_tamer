package pl.septicwolf818.calltamer.ui.addblock

import pl.septicwolf818.calltamer.data.model.BlockBehavior

enum class DurationChoice {
    TEMP_60,
    TEMP_120,
    TEMP_480,
    UNTIL_TOMORROW,
    CUSTOM,
    PERMANENT
}

data class DurationSelectionState(
    val phoneNumber: String = "",
    val selectedBehavior: BlockBehavior = BlockBehavior.REJECT,
    val selectedDuration: DurationChoice? = null,
    val customDateMillis: Long? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val existingRuleId: Long? = null
)
