package com.ivy.domain.ledger

import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.ivy.data.ledger.LedgerAccountEntity
import com.ivy.data.ledger.LedgerDao
import com.ivy.data.ledger.LedgerJournalEntryEntity
import com.ivy.data.ledger.LedgerJournalLineEntity
import java.util.UUID

/**
 * Validates and atomically posts a journal draft. The supplied RoomDatabase must be
 * Ivy's existing database instance, not a separate ledger-only database.
 */
class LedgerPostingService(
    private val database: RoomDatabase,
    private val ledgerDao: LedgerDao,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun reverse(
        postedEntryId: String,
        effectiveAt: Long,
        reason: String? = null,
    ): String {
        val original = requireNotNull(ledgerDao.getJournalEntry(postedEntryId)) {
            "Journal entry $postedEntryId does not exist."
        }
        require(original.status == LedgerJournalEntryEntity.STATUS_POSTED) {
            "Only a posted journal entry can be reversed."
        }
        require(original.reversalOfEntryId == null) {
            "A reversal entry cannot itself be reversed by this operation."
        }
        val originalLines = ledgerDao.getJournalLines(postedEntryId)
        require(originalLines.size >= 2) { "Original journal entry has no valid line set." }

        val reversal = JournalDraft(
            effectiveAt = effectiveAt,
            description = reason ?: "Reversal of ${original.description.orEmpty()}".trim(),
            currencyCode = original.currencyCode,
            currencyScale = original.currencyScale,
            sourceType = "LEDGER_REVERSAL",
            sourceId = postedEntryId,
            idempotencyKey = "reversal:$postedEntryId",
            reversalOfEntryId = postedEntryId,
            lines = originalLines.map { line ->
                JournalLineDraft(
                    accountId = line.accountId,
                    side = if (line.side == JournalSide.DEBIT.name) JournalSide.CREDIT else JournalSide.DEBIT,
                    amountMinor = line.amountMinor,
                    memo = "Reversal: ${line.memo.orEmpty()}".trim(),
                    counterpartyId = line.counterpartyId,
                    counterpartyName = line.counterpartyName,
                )
            },
        )
        return post(reversal)
    }

    suspend fun post(draft: JournalDraft): String {
        val errors = LedgerDraftValidator.validate(draft)
        require(errors.isEmpty()) { errors.joinToString(separator = " ") }

        return database.withTransaction {
            // Return the existing post instead of duplicating it on import/retry.
            draft.idempotencyKey?.let { key ->
                ledgerDao.findJournalEntryByIdempotencyKey(key)?.let { existing ->
                    check(existing.status == LedgerJournalEntryEntity.STATUS_POSTED) {
                        "An idempotency key is already attached to a non-posted entry."
                    }
                    return@withTransaction existing.id
                }
            }

            val accountIds = draft.lines.map { it.accountId }.distinct()
            val accounts = ledgerDao.getAccountsByIds(accountIds).associateBy(LedgerAccountEntity::id)
            require(accounts.size == accountIds.size) { "One or more ledger accounts do not exist." }

            accounts.values.forEach { account ->
                require(account.isActive) { "Ledger account ${account.code} is inactive." }
                require(account.currencyCode.equals(draft.currencyCode, ignoreCase = true)) {
                    "Ledger account ${account.code} uses ${account.currencyCode}, not ${draft.currencyCode}."
                }
                require(account.currencyScale == draft.currencyScale) {
                    "Ledger account ${account.code} uses scale ${account.currencyScale}, not ${draft.currencyScale}."
                }
            }

            val timestamp = nowMillis()
            val entryId = newId()
            ledgerDao.insertJournalEntry(
                LedgerJournalEntryEntity(
                    id = entryId,
                    effectiveAt = draft.effectiveAt,
                    description = draft.description,
                    currencyCode = draft.currencyCode.uppercase(),
                    currencyScale = draft.currencyScale,
                    sourceType = draft.sourceType,
                    sourceId = draft.sourceId,
                    idempotencyKey = draft.idempotencyKey,
                    status = LedgerJournalEntryEntity.STATUS_DRAFT,
                    createdAt = timestamp,
                    reversalOfEntryId = draft.reversalOfEntryId,
                ),
            )
            ledgerDao.insertJournalLines(
                draft.lines.map { line ->
                    LedgerJournalLineEntity(
                        id = newId(),
                        journalEntryId = entryId,
                        accountId = line.accountId,
                        side = line.side.name,
                        amountMinor = line.amountMinor,
                        memo = line.memo,
                        counterpartyId = line.counterpartyId,
                        counterpartyName = line.counterpartyName,
                    )
                },
            )

            check(ledgerDao.markPosted(entryId, nowMillis()) == 1) {
                "Could not transition ledger entry $entryId from DRAFT to POSTED."
            }
            entryId
        }
    }
}
