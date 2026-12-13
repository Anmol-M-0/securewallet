package day.abhi.securewallet.integration

import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.TransactionId
import day.abhi.securewallet.integration.message.ParsedBankTransaction
import day.abhi.securewallet.integration.message.ValidatedBankTransaction

/**
 * Input sources feeding SecureWallet's integration layer.
 * Future document integrations (e.g., Docling-extracted bank statements or receipts)
 * should add a dedicated [FUTURE_DOCUMENT] source adapter that feeds [TransactionIngestionGateway]
 * rather than coupling document runtimes into message parsing.
 */
enum class IntegrationSourceType {
    BANK_SMS,
    MANUAL_MESSAGE_IMPORT,
    FUTURE_DOCUMENT
}

interface IntegrationSource {
    val sourceKey: String
    val sourceType: IntegrationSourceType
}

data class IngestionCandidate(
    val sourceType: IntegrationSourceType,
    val dedupeKey: String,
    val parsed: ParsedBankTransaction,
    val validated: ValidatedBankTransaction,
    val preferredAccount: AccountId?
)

sealed interface IngestionOutcome {
    data class Ingested(
        val transaction: TransactionId,
        val account: AccountId
    ) : IngestionOutcome

    data class Duplicate(
        val dedupeKey: String,
        val existingTransaction: TransactionId?
    ) : IngestionOutcome

    data class NoMatchingAccount(
        val currencyCode: String
    ) : IngestionOutcome

    data class Failed(
        val reason: String
    ) : IngestionOutcome
}

/**
 * Single boundary into SecureWallet's existing transaction persistence pipeline.
 * All external input integrations (messages now, documents later) normalize into
 * SecureWallet's domain model and persist through this gateway.
 */
interface TransactionIngestionGateway {
    suspend fun ingest(candidate: IngestionCandidate): IngestionOutcome
}
