package com.ivy.domain.ledger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerSystemAccountsTest {
    @Test
    fun `system chart is deterministic and currency scoped`() {
        val first = LedgerSystemAccounts.forCurrency("INR", 2)
        val second = LedgerSystemAccounts.forCurrency("inr", 2)

        assertEquals(first, second)
        assertEquals(5, first.size)
        assertTrue(first.all { it.currencyCode == "INR" && it.currencyScale == 2 && it.isSystem })
        assertEquals(first.size, first.map { it.id }.distinct().size)
    }
}
