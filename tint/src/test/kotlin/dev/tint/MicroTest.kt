package dev.tint

import org.junit.Assert.assertEquals
import org.junit.Test

class MicroTest {
    @Test fun rollingPartsSplitsDigitsOnly() {
        assertEquals(listOf("1", "2", " of ", "1", "5", " done"), rollingParts("12 of 15 done"))
        assertEquals(listOf("All read"), rollingParts("All read"))
    }

    @Test fun leadingNumberReadsFirstNumber() {
        assertEquals(12, leadingNumber("12 of 15 done"))
        assertEquals(null, leadingNumber("All read"))
    }
}
