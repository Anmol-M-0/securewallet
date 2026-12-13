package day.abhi.securewallet.integration.message

internal object CommonBankSmsExtractor {

    private const val SOURCE_BANK_SMS = "BANK_SMS"

    @Suppress("ReturnCount")
    fun parse(profile: BankProfile, message: IncomingMessage): BankParseResult {
        val body = message.body.trim()
        if (body.isEmpty()) {
            return BankParseResult.Unrecognized(
                reason = "Empty message body",
                looksTransactional = false
            )
        }

        BankSmsTextFilters.detectIgnoreReason(body)?.let { ignoreReason ->
            return BankParseResult.Ignored(ignoreReason)
        }

        val status = BankSmsTextFilters.detectStatus(body)
        val direction = BankSmsTextFilters.detectDirection(body, status)
        val money = BankSmsFieldExtractors.extractMoney(body)
        val date = BankSmsFieldExtractors.extractDate(body)

        if (direction == null || money == null) {
            val looksTransactional = direction != null ||
                money != null ||
                status != BankTransactionStatus.COMPLETED
            return BankParseResult.Unrecognized(
                reason = "Missing required ${profile.displayCode} transaction fields",
                looksTransactional = looksTransactional
            )
        }

        val (currency, amountMinor) = money
        val (paymentMethod, bankReference) = BankSmsFieldExtractors.extractMethodAndReference(body)

        return BankParseResult.Parsed(
            ParsedBankTransaction(
                source = SOURCE_BANK_SMS,
                bank = profile.displayCode,
                accountSuffix = BankSmsFieldExtractors.extractAccountSuffix(body),
                direction = direction,
                amountMinor = amountMinor,
                currency = currency,
                transactionDate = date,
                counterparty = BankSmsFieldExtractors.extractCounterparty(body),
                paymentMethod = paymentMethod,
                bankReference = bankReference,
                status = status,
                parser = profile.parserCode
            )
        )
    }
}

class ProfileBankSmsParser(
    private val profile: BankProfile
) : BankMessageParser {

    override val bank: BankCode = profile.bank
    override val parserCode: String = profile.parserCode
    override val version: Int = PARSER_VERSION

    override fun supports(message: IncomingMessage, detection: BankDetectionResult): Boolean {
        return detection.bank == profile.bank
    }

    override fun parse(message: IncomingMessage): BankParseResult {
        return CommonBankSmsExtractor.parse(profile, message)
    }

    private companion object {
        const val PARSER_VERSION = 1
    }
}
