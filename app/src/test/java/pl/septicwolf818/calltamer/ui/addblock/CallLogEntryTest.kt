package pl.septicwolf818.calltamer.ui.addblock

import org.junit.Assert.assertEquals
import org.junit.Test

class CallLogEntryTest {
    @Test
    fun displayTitleFallsBackToNumberWhenCachedNameIsBlank() {
        val entry = CallLogEntry(
            number = "123456789",
            name = "",
            date = 0L
        )

        assertEquals("123456789", entry.displayTitle)
    }

    @Test
    fun displayTitleFallsBackToNumberWhenCachedNameIsWhitespace() {
        val entry = CallLogEntry(
            number = "123456789",
            name = "  ",
            date = 0L
        )

        assertEquals("123456789", entry.displayTitle)
    }

    @Test
    fun displayTitleUsesNonBlankCachedName() {
        val entry = CallLogEntry(
            number = "123456789",
            name = "Test caller",
            date = 0L
        )

        assertEquals("Test caller", entry.displayTitle)
    }
}
