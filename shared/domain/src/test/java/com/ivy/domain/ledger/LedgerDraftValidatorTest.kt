package com.ivy.domain.ledger

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerDraftValidatorTest {
    private fun balancedDraft() = JournalDraft(
        effectiveAt = 1_700_000_000_000,
        description = "Groceries",
        currencyCode = "INR",
        currencyScale = 2,
        sourceType = "TEST",
        lines = listOf(
            JournalLineDraft("expense-groceries", JournalSide.DEBIT, 90_587),
            JournalLineDraft("bank-main", JournalSide.CREDIT, 90_587),
        ),
    )

    @Test
    fun `accepts a balanced two-line entry`() {
        assertTrue(LedgerDraftValidator.validate(balancedDraft()).isEmpty())
    }

    @Test
    fun `rejects an unbalanced entry`() {
        val draft = balancedDraft().copy(
            lines = balancedDraft().lines.mapIndexed { index, line ->
                if (index == 1) line.copy(amountMinor = 90_588) else line
            },
        )
        assertTrue(LedgerDraftValidator.validate(draft).any { it.contains("not balanced") })
    }

    @Test
    fun `rejects a one-line entry`() {
        val draft = balancedDraft().copy(lines = balancedDraft().lines.take(1))
        assertTrue(LedgerDraftValidator.validate(draft).any { it.contains("at least two") })
    }

    @Test
    fun `rejects zero and negative line amounts`() {
        val draft = balancedDraft().copy(
            lines = listOf(
                JournalLineDraft("expense", JournalSide.DEBIT, 0),
                JournalLineDraft("bank", JournalSide.CREDIT, -1),
            ),
        )
        assertTrue(LedgerDraftValidator.validate(draft).any { it.contains("must be positive") })
    }

    @Test
    fun `uses overflow-safe arithmetic for totals`() {
        val max = Long.MAX_VALUE
        val draft = balancedDraft().copy(
            lines = listOf(
                JournalLineDraft("asset-1", JournalSide.DEBIT, max),
                JournalLineDraft("asset-2", JournalSide.DEBIT, max),
                JournalLineDraft("equity-1", JournalSide.CREDIT, max),
                JournalLineDraft("equity-2", JournalSide.CREDIT, max),
            ),
        )
        assertTrue(LedgerDraftValidator.validate(draft).isEmpty())
    }

    @Test
    fun `rejects unsupported currency scale`() {
        val errors = LedgerDraftValidator.validate(balancedDraft().copy(currencyScale = 9))
        assertFalse(errors.isEmpty())
    }
}
