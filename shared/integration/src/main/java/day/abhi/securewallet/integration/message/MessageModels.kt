package day.abhi.securewallet.integration.message

import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.TransactionId
import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.model.primitive.PositiveDouble
import java.time.Instant
import java.time.LocalDate

enum class MessageSourceType {
    ANDROID_SMS,
    USER_IMPORT
}

@JvmInline
value class MessagePlatformKey(val value: String)

data class IncomingMessage(
    val sender: String,
    val body: String,
    val receivedAt: Instant,
    val sourceType: MessageSourceType,
    val platformKey: MessagePlatformKey?
)

enum class BankCode {
    ICICI,
    HDFC,
    SBI,
    AXIS,
    KOTAK,
    PNB,
    BOB,
    INDUSIND,
    YES_BANK,
    UNION_BANK,
    IDFC_FIRST,
    FEDERAL,
    CANARA,
    INDIAN_BANK,
    BOI,
    CENTRAL_BANK,
    RBL,
    AU_BANK,
    STANDARD_CHARTERED,
    HSBC,
    AMEX,
    SBI_CARD,
    ONECARD,
    JUPITER,
    FI_MONEY,
    GOOGLE_PAY,
    PHONEPE,
    PAYTM,
    AMAZON_PAY,
    UNKNOWN
}

enum class DetectionConfidence {
    HIGH,
    LOW,
    NONE
}

data class BankDetectionResult(
    val bank: BankCode,
    val confidence: DetectionConfidence,
    val looksTransactional: Boolean
)

enum class TransactionDirection {
    DEBIT,
    CREDIT
}

enum class BankTransactionStatus {
    COMPLETED,
    PENDING,
    FAILED,
    REVERSED,
    REFUNDED
}

data class ParsedBankTransaction(
    val source: String,
    val bank: String,
    val accountSuffix: String?,
    val direction: TransactionDirection,
    val amountMinor: Long,
    val currency: String,
    val transactionDate: LocalDate?,
    val counterparty: String?,
    val paymentMethod: String?,
    val bankReference: String?,
    val status: BankTransactionStatus,
    val parser: String
)

enum class IgnoreReason {
    OTP,
    PROMOTIONAL,
    BALANCE_ALERT,
    NON_TRANSACTIONAL,
    INTEGRATION_DISABLED,
    CONSENT_NOT_GRANTED
}

sealed interface BankParseResult {
    data class Parsed(val transaction: ParsedBankTransaction) : BankParseResult
    data class Ignored(val reason: IgnoreReason) : BankParseResult
    data class Unrecognized(
        val reason: String,
        val looksTransactional: Boolean
    ) : BankParseResult
}

enum class ValidationError {
    INVALID_AMOUNT,
    INVALID_CURRENCY,
    MISSING_TRANSACTION_DATE,
    INVALID_TRANSACTION_DATE
}

data class ValidatedBankTransaction(
    val source: String,
    val bank: String,
    val accountSuffix: String?,
    val direction: TransactionDirection,
    val amountMinor: Long,
    val amountMajor: PositiveDouble,
    val currency: AssetCode,
    val transactionDate: LocalDate,
    val counterparty: String?,
    val paymentMethod: String?,
    val bankReference: String?,
    val status: BankTransactionStatus,
    val parser: String
)

enum class ReviewReason {
    UNKNOWN_SENDER,
    UNSUPPORTED_FORMAT,
    NO_MATCHING_CURRENCY_ACCOUNT
}

sealed interface MessageProcessingResult {
    data class Ingested(
        val transaction: TransactionId,
        val account: AccountId,
        val parsed: ParsedBankTransaction
    ) : MessageProcessingResult

    data class Duplicate(
        val dedupeKey: String,
        val existingTransaction: TransactionId?
    ) : MessageProcessingResult

    data class NonCompleted(
        val status: BankTransactionStatus,
        val parsed: ParsedBankTransaction
    ) : MessageProcessingResult

    data class NeedsReview(
        val reason: ReviewReason,
        val bankHint: BankCode,
        val fallbackAttempted: Boolean
    ) : MessageProcessingResult

    data class Ignored(
        val reason: IgnoreReason
    ) : MessageProcessingResult

    data class ValidationFailed(
        val errors: List<ValidationError>
    ) : MessageProcessingResult
}
