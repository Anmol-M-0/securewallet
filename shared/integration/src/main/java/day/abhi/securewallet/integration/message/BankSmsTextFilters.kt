package day.abhi.securewallet.integration.message

internal object BankSmsTextFilters {

    @Suppress("ReturnCount")
    fun detectIgnoreReason(body: String): IgnoreReason? {
        if (OTP_REGEX.containsMatchIn(body)) {
            return IgnoreReason.OTP
        }
        if (NON_SPEND_ALERT_REGEX.containsMatchIn(body)) {
            return IgnoreReason.NON_TRANSACTIONAL
        }
        if (PROMOTIONAL_REGEX.containsMatchIn(body) && !ACTION_VERB_REGEX.containsMatchIn(body)) {
            return IgnoreReason.PROMOTIONAL
        }
        if (BALANCE_ALERT_REGEX.containsMatchIn(body) &&
            !ACTION_VERB_REGEX.containsMatchIn(body) &&
            !STATUS_FAILURE_PENDING_REGEX.containsMatchIn(body)
        ) {
            return IgnoreReason.BALANCE_ALERT
        }
        return null
    }

    fun detectStatus(body: String): BankTransactionStatus {
        return when {
            FAILED_REGEX.containsMatchIn(body) -> BankTransactionStatus.FAILED
            PENDING_REGEX.containsMatchIn(body) -> BankTransactionStatus.PENDING
            REFUND_REGEX.containsMatchIn(body) -> BankTransactionStatus.REFUNDED
            REVERSAL_REGEX.containsMatchIn(body) -> BankTransactionStatus.REVERSED
            else -> BankTransactionStatus.COMPLETED
        }
    }

    fun detectDirection(body: String, status: BankTransactionStatus): TransactionDirection? {
        val primaryClause = body.substringBefore(';')
        val primaryDebit = DEBIT_REGEX.find(primaryClause)
        val primaryCredit = CREDIT_REGEX.find(primaryClause)

        return when {
            primaryDebit != null && primaryCredit != null -> {
                if (primaryDebit.range.first <= primaryCredit.range.first) {
                    TransactionDirection.DEBIT
                } else {
                    TransactionDirection.CREDIT
                }
            }

            primaryDebit != null -> TransactionDirection.DEBIT
            primaryCredit != null -> TransactionDirection.CREDIT
            else -> detectFallbackDirection(body, status)
        }
    }

    private fun detectFallbackDirection(
        body: String,
        status: BankTransactionStatus
    ): TransactionDirection? {
        val fullDebit = DEBIT_REGEX.containsMatchIn(body) || USING_CARD_REGEX.containsMatchIn(body)
        val fullCredit = CREDIT_REGEX.containsMatchIn(body)
        return when {
            fullDebit && !fullCredit -> TransactionDirection.DEBIT
            fullCredit && !fullDebit -> TransactionDirection.CREDIT
            status == BankTransactionStatus.REFUNDED ||
                status == BankTransactionStatus.REVERSED -> TransactionDirection.CREDIT
            status == BankTransactionStatus.FAILED ||
                status == BankTransactionStatus.PENDING -> TransactionDirection.DEBIT
            else -> null
        }
    }

    private val OTP_REGEX = Regex(
        """\b(otp|one time password|verification code)\b""",
        RegexOption.IGNORE_CASE
    )
    private val NON_SPEND_ALERT_REGEX = Regex(
        pattern = "\\b(will be debited|statement\\b[^.\\n]*\\bis generated|" +
            "converted into a\\b[^.\\n]*\\bemi|returned unpaid)\\b",
        option = RegexOption.IGNORE_CASE
    )
    private val PROMOTIONAL_REGEX = Regex(
        """\b(offer|pre-approved|apply now|cashback offer|reward points|upgrade now|win)\b""",
        RegexOption.IGNORE_CASE
    )
    private val BALANCE_ALERT_REGEX = Regex(
        """\b(available balance|avl bal|clear balance|account balance)\b""",
        RegexOption.IGNORE_CASE
    )
    private val ACTION_VERB_REGEX = Regex(
        pattern = "\\b(debited|credited|spent|paid|withdrawn|deducted|charged|" +
            "sent|received|deposited|refund|refunded|reversed|reversal|has been used)\\b|" +
            "\\b(?:Dr|Cr)\\.",
        option = RegexOption.IGNORE_CASE
    )
    private val STATUS_FAILURE_PENDING_REGEX = Regex(
        """\b(failed|declined|unsuccessful|pending|initiated)\b""",
        RegexOption.IGNORE_CASE
    )
    private val FAILED_REGEX = Regex(
        """\b(failed|declined|unsuccessful|could not be processed|rejected)\b""",
        RegexOption.IGNORE_CASE
    )
    private val PENDING_REGEX = Regex(
        """\b(pending|initiated|in progress|awaiting)\b""",
        RegexOption.IGNORE_CASE
    )
    private val REFUND_REGEX = Regex("""\b(refunded|refund)\b""", RegexOption.IGNORE_CASE)
    private val REVERSAL_REGEX = Regex("""\b(reversed|reversal)\b""", RegexOption.IGNORE_CASE)

    private val DEBIT_REGEX = Regex(
        """\b(debited|spent|paid|withdrawn|deducted|charged|sent|has been used|purchase)\b|\bDr\.""",
        RegexOption.IGNORE_CASE
    )
    private val CREDIT_REGEX = Regex(
        """\b(credited|received|deposited)\b|\bCr\.""",
        RegexOption.IGNORE_CASE
    )
    private val USING_CARD_REGEX = Regex(
        """\bthank you for using\b[^.\n]*\bcard\b""",
        RegexOption.IGNORE_CASE
    )
}
