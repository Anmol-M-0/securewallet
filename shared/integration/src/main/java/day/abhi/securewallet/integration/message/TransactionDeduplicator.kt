package day.abhi.securewallet.integration.message

import day.abhi.securewallet.data.model.TransactionId
import java.security.MessageDigest
import java.util.Locale
import javax.inject.Inject

interface TransactionDeduplicator {
    fun dedupeKey(message: IncomingMessage, parsed: ParsedBankTransaction): String
    suspend fun findExistingTransactionId(dedupeKey: String): TransactionId?
    suspend fun markIngested(dedupeKey: String, transactionId: TransactionId)
}

class DefaultTransactionDeduplicator @Inject constructor(
    private val integrationStore: MessageIntegrationStore
) : TransactionDeduplicator {

    override fun dedupeKey(message: IncomingMessage, parsed: ParsedBankTransaction): String {
        val normalizedBank = parsed.bank.trim().uppercase(Locale.ENGLISH)
        val normalizedCurrency = parsed.currency.trim().uppercase(Locale.ENGLISH)
        val reference = parsed.bankReference?.trim()?.takeIf { ref -> ref.isNotEmpty() }

        val rawKey = when {
            reference != null -> {
                "$normalizedBank|${parsed.direction.name}|${parsed.amountMinor}|" +
                    "$normalizedCurrency|ref:${reference.lowercase(Locale.ENGLISH)}"
            }

            message.platformKey != null -> {
                "$normalizedBank|${parsed.direction.name}|${parsed.amountMinor}|" +
                    "$normalizedCurrency|msg:${message.platformKey.value}"
            }

            else -> {
                val normalizedBodyHash = sha256(message.body.trim())
                "$normalizedBank|${parsed.accountSuffix.orEmpty()}|${parsed.direction.name}|" +
                    "${parsed.amountMinor}|$normalizedCurrency|${parsed.transactionDate}|" +
                    "${message.receivedAt.toEpochMilli()}|$normalizedBodyHash"
            }
        }
        return sha256(rawKey)
    }

    override suspend fun findExistingTransactionId(dedupeKey: String): TransactionId? {
        return integrationStore.findIngestedTransactionId(dedupeKey)
    }

    override suspend fun markIngested(dedupeKey: String, transactionId: TransactionId) {
        integrationStore.recordIngestedTransaction(dedupeKey, transactionId)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte ->
            "%02x".format(byte)
        }
    }
}
