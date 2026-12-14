package day.abhi.securewallet.integration.message

import day.abhi.securewallet.data.model.Account
import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.repository.AccountRepository
import day.abhi.securewallet.data.repository.TransactionRepository
import day.abhi.securewallet.integration.IngestionCandidate
import day.abhi.securewallet.integration.IngestionOutcome
import day.abhi.securewallet.integration.TransactionIngestionGateway
import java.util.Locale
import javax.inject.Inject

class RepositoryTransactionIngestionGateway @Inject constructor(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val transactionDeduplicator: TransactionDeduplicator,
    private val transactionNormalizer: TransactionNormalizer,
    private val doubleEntryLedgerBridge: DoubleEntryLedgerBridge
) : TransactionIngestionGateway {

    @Suppress("ReturnCount")
    override suspend fun ingest(candidate: IngestionCandidate): IngestionOutcome {
        val existingId = transactionDeduplicator.findExistingTransactionId(candidate.dedupeKey)
        if (existingId != null) {
            return IngestionOutcome.Duplicate(
                dedupeKey = candidate.dedupeKey,
                existingTransaction = existingId
            )
        }

        val targetAccount = resolveAccount(
            preferredAccountId = candidate.preferredAccount,
            bank = candidate.validated.bank,
            accountSuffix = candidate.validated.accountSuffix,
            currency = candidate.validated.currency
        ) ?: return IngestionOutcome.NoMatchingAccount(
            currencyCode = candidate.validated.currency.code
        )

        val transaction = transactionNormalizer.normalize(
            validated = candidate.validated,
            accountId = targetAccount.id,
            dedupeKey = candidate.dedupeKey
        )

        transactionRepository.save(transaction)
        doubleEntryLedgerBridge.post(
            validated = candidate.validated,
            account = targetAccount,
            transaction = transaction,
            dedupeKey = candidate.dedupeKey
        )
        transactionDeduplicator.markIngested(candidate.dedupeKey, transaction.id)

        return IngestionOutcome.Ingested(
            transaction = transaction.id,
            account = targetAccount.id
        )
    }

    @Suppress("ReturnCount")
    private suspend fun resolveAccount(
        preferredAccountId: AccountId?,
        bank: String,
        accountSuffix: String?,
        currency: AssetCode
    ): Account? {
        val accounts = accountRepository.findAll()
        if (accounts.isEmpty()) return null

        val preferred = preferredAccountId?.let { id ->
            accounts.firstOrNull { acc -> acc.id == id && acc.asset == currency }
        }
        if (preferred != null) return preferred

        val currencyAccounts = accounts.filter { acc -> acc.asset == currency }
        if (currencyAccounts.isEmpty()) return null

        val suffixLower = accountSuffix?.trim()?.lowercase(Locale.ENGLISH)
        val bankLower = bank.trim().lowercase(Locale.ENGLISH)

        val matchedByBankAndSuffix = if (suffixLower != null) {
            currencyAccounts.firstOrNull { acc ->
                val name = acc.name.value.lowercase(Locale.ENGLISH)
                name.contains(bankLower) && name.contains(suffixLower)
            }
        } else {
            null
        }
        if (matchedByBankAndSuffix != null) return matchedByBankAndSuffix

        val matchedBySuffix = if (suffixLower != null) {
            currencyAccounts.firstOrNull { acc ->
                acc.name.value.lowercase(Locale.ENGLISH).contains(suffixLower)
            }
        } else {
            null
        }
        if (matchedBySuffix != null) return matchedBySuffix

        val matchedByBank = currencyAccounts.firstOrNull { acc ->
            acc.name.value.lowercase(Locale.ENGLISH).contains(bankLower)
        }
        return matchedByBank ?: currencyAccounts.first()
    }
}
