package day.abhi.securewallet.integration.message

import com.ivy.data.ledger.LedgerAccountEntity
import com.ivy.data.ledger.LedgerDao
import com.ivy.domain.ledger.JournalDraft
import com.ivy.domain.ledger.JournalLineDraft
import com.ivy.domain.ledger.JournalSide
import com.ivy.domain.ledger.LedgerPostingService
import com.ivy.domain.ledger.LedgerSystemAccounts
import day.abhi.securewallet.data.model.Account
import day.abhi.securewallet.data.model.Transaction
import java.time.ZoneOffset
import javax.inject.Inject

interface DoubleEntryLedgerBridge {
    suspend fun post(
        validated: ValidatedBankTransaction,
        account: Account,
        transaction: Transaction,
        dedupeKey: String
    ): String
}

class RoomDoubleEntryLedgerBridge @Inject constructor(
    private val ledgerDao: LedgerDao,
    private val ledgerPostingService: LedgerPostingService
) : DoubleEntryLedgerBridge {

    override suspend fun post(
        validated: ValidatedBankTransaction,
        account: Account,
        transaction: Transaction,
        dedupeKey: String
    ): String {
        val currencyCode = validated.currency.code.uppercase()
        val systemAccounts = LedgerSystemAccounts.forCurrency(
            currencyCode = currencyCode,
            currencyScale = DEFAULT_CURRENCY_SCALE
        )
        ledgerDao.insertSystemAccountsIfMissing(systemAccounts)

        val assetAccountId = account.id.value.toString()
        if (ledgerDao.getAccount(assetAccountId) == null) {
            ledgerDao.insertSystemAccountsIfMissing(
                listOf(
                    LedgerAccountEntity(
                        id = assetAccountId,
                        code = "ASSET-${assetAccountId.take(ASSET_CODE_PREFIX_LEN)}",
                        name = account.name.value,
                        accountType = "ASSET",
                        normalSide = "DEBIT",
                        currencyCode = currencyCode,
                        currencyScale = DEFAULT_CURRENCY_SCALE,
                        isSystem = false,
                        isActive = true
                    )
                )
            )
        }

        val expenseSystemId = systemAccounts.first { entity ->
            entity.code.startsWith(EXPENSE_SYSTEM_PREFIX)
        }.id
        val incomeSystemId = systemAccounts.first { entity ->
            entity.code.startsWith(INCOME_SYSTEM_PREFIX)
        }.id

        val lines = when (validated.direction) {
            TransactionDirection.DEBIT -> listOf(
                JournalLineDraft(
                    accountId = expenseSystemId,
                    side = JournalSide.DEBIT,
                    amountMinor = validated.amountMinor,
                    memo = transaction.title?.value,
                    counterpartyName = validated.counterparty
                ),
                JournalLineDraft(
                    accountId = assetAccountId,
                    side = JournalSide.CREDIT,
                    amountMinor = validated.amountMinor
                )
            )

            TransactionDirection.CREDIT -> listOf(
                JournalLineDraft(
                    accountId = assetAccountId,
                    side = JournalSide.DEBIT,
                    amountMinor = validated.amountMinor,
                    counterpartyName = validated.counterparty
                ),
                JournalLineDraft(
                    accountId = incomeSystemId,
                    side = JournalSide.CREDIT,
                    amountMinor = validated.amountMinor,
                    memo = transaction.title?.value
                )
            )
        }

        val effectiveAt = validated.transactionDate
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val draft = JournalDraft(
            effectiveAt = effectiveAt,
            description = transaction.title?.value ?: validated.bank,
            currencyCode = currencyCode,
            currencyScale = DEFAULT_CURRENCY_SCALE,
            sourceType = validated.source,
            sourceId = transaction.id.value.toString(),
            idempotencyKey = "msg:$dedupeKey",
            lines = lines
        )

        return ledgerPostingService.post(draft)
    }

    private companion object {
        const val DEFAULT_CURRENCY_SCALE = 2
        const val ASSET_CODE_PREFIX_LEN = 8
        const val EXPENSE_SYSTEM_PREFIX = "5990-"
        const val INCOME_SYSTEM_PREFIX = "4990-"
    }
}
