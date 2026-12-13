package com.ivy.domain.ledger

import java.math.BigDecimal

/** Stable, UI-independent representation of an old Ivy transaction for migration. */
enum class LegacyTransactionKind {
    INCOME,
    EXPENSE,
    TRANSFER,
}

data class LegacyTransactionSnapshot(
    val id: String,
    val kind: LegacyTransactionKind,
    val amount: BigDecimal,
    val currencyCode: String,
    val currencyScale: Int,
    /** Existing Ivy account mapped to its ASSET ledger account ID. */
    val sourceAssetLedgerAccountId: String,
    /** Required for transfer; mapped destination Ivy account's ASSET ledger account ID. */
    val destinationAssetLedgerAccountId: String? = null,
    /** Existing Ivy category mapped to an INCOME or EXPENSE ledger account ID. */
    val categoryLedgerAccountId: String? = null,
    /** System Uncategorized Expense/Income ledger account, used when category is absent. */
    val uncategorizedLedgerAccountId: String? = null,
    val effectiveAt: Long,
    val title: String? = null,
    val counterpartyName: String? = null,
)

/**
 * Maps Ivy's legacy single-row transaction types to balanced ledger lines.
 * IDs supplied here must already have been mapped to ledger-account IDs.
 */
object LegacyTransactionJournalMapper {
    fun toDraft(transaction: LegacyTransactionSnapshot): JournalDraft {
        require(transaction.id.isNotBlank()) { "Legacy transaction ID is required." }
        val amountMinor = transaction.amount.toMinorUnits(transaction.currencyScale)
        require(amountMinor > 0L) { "Legacy transaction amount must be positive." }

        val lines = when (transaction.kind) {
            LegacyTransactionKind.INCOME -> {
                val incomeAccountId = transaction.categoryLedgerAccountId
                    ?: transaction.uncategorizedLedgerAccountId
                    ?: error("An income category or Uncategorized Income account is required.")
                listOf(
                    JournalLineDraft(
                        accountId = transaction.sourceAssetLedgerAccountId,
                        side = JournalSide.DEBIT,
                        amountMinor = amountMinor,
                        counterpartyName = transaction.counterpartyName,
                    ),
                    JournalLineDraft(
                        accountId = incomeAccountId,
                        side = JournalSide.CREDIT,
                        amountMinor = amountMinor,
                        memo = transaction.title,
                    ),
                )
            }

            LegacyTransactionKind.EXPENSE -> {
                val expenseAccountId = transaction.categoryLedgerAccountId
                    ?: transaction.uncategorizedLedgerAccountId
                    ?: error("An expense category or Uncategorized Expense account is required.")
                listOf(
                    JournalLineDraft(
                        accountId = expenseAccountId,
                        side = JournalSide.DEBIT,
                        amountMinor = amountMinor,
                        memo = transaction.title,
                        counterpartyName = transaction.counterpartyName,
                    ),
                    JournalLineDraft(
                        accountId = transaction.sourceAssetLedgerAccountId,
                        side = JournalSide.CREDIT,
                        amountMinor = amountMinor,
                    ),
                )
            }

            LegacyTransactionKind.TRANSFER -> {
                val destination = transaction.destinationAssetLedgerAccountId
                    ?: error("A destination asset account is required for a transfer.")
                listOf(
                    JournalLineDraft(
                        accountId = destination,
                        side = JournalSide.DEBIT,
                        amountMinor = amountMinor,
                    ),
                    JournalLineDraft(
                        accountId = transaction.sourceAssetLedgerAccountId,
                        side = JournalSide.CREDIT,
                        amountMinor = amountMinor,
                    ),
                )
            }
        }

        return JournalDraft(
            effectiveAt = transaction.effectiveAt,
            description = transaction.title,
            currencyCode = transaction.currencyCode.uppercase(),
            currencyScale = transaction.currencyScale,
            sourceType = "IVY_LEGACY_TRANSACTION",
            sourceId = transaction.id,
            idempotencyKey = "legacy-transaction:${transaction.id}",
            lines = lines,
        )
    }
}
