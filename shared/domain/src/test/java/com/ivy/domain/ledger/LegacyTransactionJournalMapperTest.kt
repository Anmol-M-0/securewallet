package com.ivy.domain.ledger

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class LegacyTransactionJournalMapperTest {
    private fun snapshot(kind: LegacyTransactionKind) = LegacyTransactionSnapshot(
        id = "old-transaction-1",
        kind = kind,
        amount = BigDecimal("905.87"),
        currencyCode = "INR",
        currencyScale = 2,
        sourceAssetLedgerAccountId = "bank-main",
        destinationAssetLedgerAccountId = "cash-wallet",
        categoryLedgerAccountId = if (kind == LegacyTransactionKind.INCOME) "salary-income" else "groceries-expense",
        effectiveAt = 1_700_000_000_000,
        title = "Vendor payment",
        counterpartyName = "Vendor Foo",
    )

    @Test
    fun `expense debits category and credits asset account`() {
        val draft = LegacyTransactionJournalMapper.toDraft(snapshot(LegacyTransactionKind.EXPENSE))
        assertEquals(JournalSide.DEBIT, draft.lines[0].side)
        assertEquals("groceries-expense", draft.lines[0].accountId)
        assertEquals(JournalSide.CREDIT, draft.lines[1].side)
        assertEquals("bank-main", draft.lines[1].accountId)
        assertEquals(90_587L, draft.lines[0].amountMinor)
    }

    @Test
    fun `income debits asset and credits category`() {
        val draft = LegacyTransactionJournalMapper.toDraft(snapshot(LegacyTransactionKind.INCOME))
        assertEquals(JournalSide.DEBIT, draft.lines[0].side)
        assertEquals("bank-main", draft.lines[0].accountId)
        assertEquals(JournalSide.CREDIT, draft.lines[1].side)
        assertEquals("salary-income", draft.lines[1].accountId)
    }

    @Test
    fun `transfer debits destination and credits source without income category`() {
        val draft = LegacyTransactionJournalMapper.toDraft(snapshot(LegacyTransactionKind.TRANSFER))
        assertEquals("cash-wallet", draft.lines[0].accountId)
        assertEquals(JournalSide.DEBIT, draft.lines[0].side)
        assertEquals("bank-main", draft.lines[1].accountId)
        assertEquals(JournalSide.CREDIT, draft.lines[1].side)
    }

    @Test
    fun `legacy id creates stable idempotency key`() {
        val draft = LegacyTransactionJournalMapper.toDraft(snapshot(LegacyTransactionKind.EXPENSE))
        assertEquals("legacy-transaction:old-transaction-1", draft.idempotencyKey)
    }
}
