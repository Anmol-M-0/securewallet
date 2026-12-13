package day.abhi.securewallet.integration.message

import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.Expense
import day.abhi.securewallet.data.model.Income
import day.abhi.securewallet.data.model.PositiveValue
import day.abhi.securewallet.data.model.Transaction
import day.abhi.securewallet.data.model.TransactionId
import day.abhi.securewallet.data.model.TransactionMetadata
import day.abhi.securewallet.data.model.primitive.NotBlankTrimmedString
import java.time.ZoneOffset
import java.util.UUID
import javax.inject.Inject

interface TransactionNormalizer {
    fun deterministicTransactionId(dedupeKey: String): TransactionId
    fun normalize(
        validated: ValidatedBankTransaction,
        accountId: AccountId,
        dedupeKey: String
    ): Transaction
}

class DefaultTransactionNormalizer @Inject constructor() : TransactionNormalizer {

    override fun deterministicTransactionId(dedupeKey: String): TransactionId {
        val uuid = UUID.nameUUIDFromBytes(
            "$TRANSACTION_ID_NAMESPACE:$dedupeKey".toByteArray(Charsets.UTF_8)
        )
        return TransactionId(uuid)
    }

    override fun normalize(
        validated: ValidatedBankTransaction,
        accountId: AccountId,
        dedupeKey: String
    ): Transaction {
        val id = deterministicTransactionId(dedupeKey)
        val value = PositiveValue(
            amount = validated.amountMajor,
            asset = validated.currency
        )
        val time = validated.transactionDate.atStartOfDay(ZoneOffset.UTC).toInstant()
        val title = buildTitle(validated)
        val description = buildProvenanceDescription(validated)
        val metadata = TransactionMetadata(
            recurringRuleId = null,
            paidForDateTime = null,
            loanId = null,
            loanRecordId = null
        )

        return when (validated.direction) {
            TransactionDirection.CREDIT -> Income(
                id = id,
                title = title,
                description = description,
                category = null,
                time = time,
                settled = true,
                metadata = metadata,
                tags = emptyList(),
                value = value,
                account = accountId
            )

            TransactionDirection.DEBIT -> Expense(
                id = id,
                title = title,
                description = description,
                category = null,
                time = time,
                settled = true,
                metadata = metadata,
                tags = emptyList(),
                value = value,
                account = accountId
            )
        }
    }

    private fun buildTitle(validated: ValidatedBankTransaction): NotBlankTrimmedString? {
        val baseTitle = validated.counterparty ?: when (validated.direction) {
            TransactionDirection.DEBIT -> "${validated.bank} Debit"
            TransactionDirection.CREDIT -> "${validated.bank} Credit"
        }
        val prefixed = when (validated.status) {
            BankTransactionStatus.REFUNDED -> "Refund: $baseTitle"
            BankTransactionStatus.REVERSED -> "Reversal: $baseTitle"
            BankTransactionStatus.COMPLETED,
            BankTransactionStatus.PENDING,
            BankTransactionStatus.FAILED -> baseTitle
        }
        return NotBlankTrimmedString.from(prefixed).getOrNull()
    }

    private fun buildProvenanceDescription(validated: ValidatedBankTransaction): NotBlankTrimmedString? {
        val parts = buildList {
            add("Source: ${validated.source}")
            val accountPart = validated.accountSuffix?.let { suffix -> " (xx$suffix)" }.orEmpty()
            add("Bank: ${validated.bank}$accountPart")
            validated.paymentMethod?.let { method -> add("Method: $method") }
            validated.bankReference?.let { reference -> add("Ref: $reference") }
            add("Parser: ${validated.parser}")
        }
        return NotBlankTrimmedString.from(parts.joinToString(separator = " • ")).getOrNull()
    }

    private companion object {
        const val TRANSACTION_ID_NAMESPACE = "SECUREWALLET_MSG_TXN"
    }
}
