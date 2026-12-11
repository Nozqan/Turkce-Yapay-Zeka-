package com.nozqan.turkcezeka.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TokenCounterTest {
    @Test
    fun estimatesByCharacterCountAndNeverReturnsZero() {
        assertEquals(1, TokenCounter.estimate(""))
        assertEquals(1, TokenCounter.estimate("abc"))
        assertEquals(1, TokenCounter.estimate("abcd"))
        assertEquals(2, TokenCounter.estimate("abcde"))
    }

    @Test
    fun handlesLongTextWithoutIntegerOverflow() {
        assertEquals(25_000, TokenCounter.estimate("x".repeat(100_000)))
    }
}
