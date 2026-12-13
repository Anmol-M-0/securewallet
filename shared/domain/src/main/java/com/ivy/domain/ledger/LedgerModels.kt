package com.ivy.domain.ledger

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/** The account side affected by a line. */
enum class JournalSide {
    DEBIT,
    CREDIT,
}

data class JournalLineDraft(
    val accountId: String,
    val side: JournalSide,
    val amountMinor: Long,
    val memo: String? = null,
    val counterpartyId: String? = null,
    val counterpartyName: String? = null,
)

data class JournalDraft(
    val effectiveAt: Long,
    val description: String?,
    val currencyCode: String,
    val currencyScale: Int,
    val sourceType: String,
    val sourceId: String? = null,
    val idempotencyKey: String? = null,
    val lines: List<JournalLineDraft>,
    val reversalOfEntryId: String? = null,
)

object LedgerDraftValidator {
    /** Returns all deterministic validation errors; an empty list means the draft is structurally valid. */
    fun validate(draft: JournalDraft): List<String> {
        val errors = mutableListOf<String>()

        if (draft.currencyCode.isBlank()) errors += "Currency code is required."
        if (draft.currencyCode.length !in 3..12) errors += "Currency code must contain 3 to 12 characters."
        if (draft.currencyScale !in 0..8) errors += "Currency scale must be between 0 and 8."
        if (draft.sourceType.isBlank()) errors += "Source type is required."
        if (draft.lines.size < 2) errors += "A journal entry must contain at least two lines."
        if (draft.lines.any { it.accountId.isBlank() }) errors += "Every journal line must reference an account."
        if (draft.lines.any { it.amountMinor <= 0L }) errors += "Every journal line amount must be positive."

        val debits = draft.lines
            .asSequence()
            .filter { it.side == JournalSide.DEBIT }
            .fold(BigInteger.ZERO) { total, line -> total + BigInteger.valueOf(line.amountMinor) }
        val credits = draft.lines
            .asSequence()
            .filter { it.side == JournalSide.CREDIT }
            .fold(BigInteger.ZERO) { total, line -> total + BigInteger.valueOf(line.amountMinor) }

        if (debits == BigInteger.ZERO || credits == BigInteger.ZERO) {
            errors += "A journal entry must have at least one debit and one credit."
        } else if (debits != credits) {
            errors += "Journal entry is not balanced: debits=$debits, credits=$credits."
        }

        return errors
    }
}

/** Convert user-entered decimal money to an exact scaled integer. Rounding is never implicit. */
fun BigDecimal.toMinorUnits(currencyScale: Int): Long {
    require(currencyScale in 0..8) { "Currency scale must be between 0 and 8." }
    return setScale(currencyScale, RoundingMode.UNNECESSARY)
        .movePointRight(currencyScale)
        .longValueExact()
}
