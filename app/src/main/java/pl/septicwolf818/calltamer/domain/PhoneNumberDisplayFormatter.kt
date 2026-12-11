package pl.septicwolf818.calltamer.domain

import android.telephony.PhoneNumberUtils

object PhoneNumberDisplayFormatter {
    fun format(normalizedNumber: String, regionIso: String): String {
        if (normalizedNumber.isBlank() || regionIso.isBlank()) return normalizedNumber

        val formattedNumber = PhoneNumberUtils.formatNumber(normalizedNumber, regionIso)
        return formattedNumber?.takeIf { it.isNotBlank() } ?: normalizedNumber
    }
}
