package day.abhi.securewallet.integration.message

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class IciciBankSmsParserTest {

    private lateinit var detector: DefaultBankDetector
    private lateinit var parser: IciciBankSmsParser

    @Before
    fun setup() {
        detector = DefaultBankDetector()
        parser = IciciBankSmsParser()
    }

    @Test
    fun `parses icici debit upi message with exact minor units`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.DEBIT_UPI)

        // When
        val detection = detector.detect(message)
        val result = parser.parse(message)

        // Then
        detection.bank shouldBe BankCode.ICICI
        detection.confidence shouldBe DetectionConfidence.HIGH
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed shouldBe ParsedBankTransaction(
            source = "BANK_SMS",
            bank = "ICICI",
            accountSuffix = "123",
            direction = TransactionDirection.DEBIT,
            amountMinor = 90_587L,
            currency = "INR",
            transactionDate = LocalDate.of(2026, 12, 13),
            counterparty = "VenFoo Inc.",
            paymentMethod = "UPI",
            bankReference = "123657492324",
            status = BankTransactionStatus.COMPLETED,
            parser = "ICICI_SMS_V1"
        )
    }

    @Test
    fun `parses icici credit message`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.CREDIT_UPI)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.direction shouldBe TransactionDirection.CREDIT
        parsed.amountMinor shouldBe 250_000L
        parsed.currency shouldBe "INR"
        parsed.accountSuffix shouldBe "123"
        parsed.transactionDate shouldBe LocalDate.of(2026, 12, 14)
        parsed.counterparty shouldBe "Acme Corp"
        parsed.paymentMethod shouldBe "UPI"
        parsed.bankReference shouldBe "998877665544"
        parsed.status shouldBe BankTransactionStatus.COMPLETED
    }

    @Test
    fun `parses indian comma formatted amount and space month date`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.AMOUNT_INDIAN_COMMAS)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.amountMinor shouldBe 12_500_050L
        parsed.currency shouldBe "INR"
        parsed.accountSuffix shouldBe "456"
        parsed.transactionDate shouldBe LocalDate.of(2026, 12, 13)
        parsed.counterparty shouldBe "CloudNine Store"
        parsed.paymentMethod shouldBe "UPI"
        parsed.bankReference shouldBe "554433221100"
    }

    @Test
    fun `parses integer rupee symbol amount and slash date`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.AMOUNT_INTEGER_RUPEE_SYMBOL)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.amountMinor shouldBe 50_000L
        parsed.currency shouldBe "INR"
        parsed.accountSuffix shouldBe "789"
        parsed.paymentMethod shouldBe "CARD"
        parsed.transactionDate shouldBe LocalDate.of(2026, 12, 13)
        parsed.counterparty shouldBe "Metro Fuel"
    }

    @Test
    fun `parses trailing currency iso date and imps reference`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.AMOUNT_TRAILING_CURRENCY)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.amountMinor shouldBe 105_025L
        parsed.currency shouldBe "INR"
        parsed.transactionDate shouldBe LocalDate.of(2026, 12, 13)
        parsed.counterparty shouldBe "GreenMart"
        parsed.paymentMethod shouldBe "IMPS"
        parsed.bankReference shouldBe "776655443322"
    }

    @Test
    fun `parses transaction with missing account suffix`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.MISSING_ACCOUNT_SUFFIX)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.accountSuffix shouldBe null
        parsed.amountMinor shouldBe 32_000L
        parsed.transactionDate shouldBe LocalDate.of(2026, 12, 13)
        parsed.counterparty shouldBe "CoffeeDay"
        parsed.bankReference shouldBe "111222333444"
    }

    @Test
    fun `parses transaction with missing reference`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.MISSING_REFERENCE)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.bankReference shouldBe null
        parsed.amountMinor shouldBe 45_000L
        parsed.counterparty shouldBe "BookShop"
    }

    @Test
    fun `identifies failed transaction status`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.FAILED_TXN)

        // When
        val result = parser.parse(message)

        // Then
        val parsed = result.shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        parsed.status shouldBe BankTransactionStatus.FAILED
        parsed.amountMinor shouldBe 120_000L
    }

    @Test
    fun `identifies refund and reversal messages`() {
        // Given
        val refundMsg = incomingSms(IciciSmsFixtures.REFUND_TXN)
        val reversalMsg = incomingSms(IciciSmsFixtures.REVERSAL_TXN)

        // When
        val refund = parser.parse(refundMsg).shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        val reversal = parser.parse(reversalMsg).shouldBeInstanceOf<BankParseResult.Parsed>().transaction

        // Then
        refund.status shouldBe BankTransactionStatus.REFUNDED
        refund.direction shouldBe TransactionDirection.CREDIT
        reversal.status shouldBe BankTransactionStatus.REVERSED
        reversal.direction shouldBe TransactionDirection.CREDIT
    }

    @Test
    fun `ignores otp promotional and balance alert messages`() {
        // When
        val otpResult = parser.parse(incomingSms(IciciSmsFixtures.OTP_MSG))
        val promoResult = parser.parse(incomingSms(IciciSmsFixtures.PROMOTIONAL_MSG))
        val balanceResult = parser.parse(incomingSms(IciciSmsFixtures.BALANCE_ALERT_MSG))
        val preDebitResult = parser.parse(incomingSms(IciciSmsFixtures.PRE_DEBIT_EMANDATE))
        val statementResult = parser.parse(incomingSms(IciciSmsFixtures.CREDIT_CARD_STATEMENT))

        // Then
        otpResult shouldBe BankParseResult.Ignored(IgnoreReason.OTP)
        promoResult shouldBe BankParseResult.Ignored(IgnoreReason.PROMOTIONAL)
        balanceResult shouldBe BankParseResult.Ignored(IgnoreReason.BALANCE_ALERT)
        preDebitResult shouldBe BankParseResult.Ignored(IgnoreReason.NON_TRANSACTIONAL)
        statementResult shouldBe BankParseResult.Ignored(IgnoreReason.NON_TRANSACTIONAL)
    }

    @Test
    fun `detects trai dlt sender suffixes and parses icici credit card and imps templates`() {
        // Given
        val cardMessage = incomingSms(
            body = IciciSmsFixtures.CREDIT_CARD_SPEND,
            sender = IciciSmsFixtures.SENDER_ICICI_DLT_T
        )
        val impsMessage = incomingSms(
            body = IciciSmsFixtures.CREDIT_IMPS_DOT_REF,
            sender = IciciSmsFixtures.SENDER_ICICI_DLT_S
        )

        // When
        val cardDetection = detector.detect(cardMessage)
        val impsDetection = detector.detect(impsMessage)
        val cardParsed = parser.parse(cardMessage).shouldBeInstanceOf<BankParseResult.Parsed>().transaction
        val impsParsed = parser.parse(impsMessage).shouldBeInstanceOf<BankParseResult.Parsed>().transaction

        // Then
        cardDetection.bank shouldBe BankCode.ICICI
        cardDetection.confidence shouldBe DetectionConfidence.HIGH
        impsDetection.bank shouldBe BankCode.ICICI
        impsDetection.confidence shouldBe DetectionConfidence.HIGH

        cardParsed.amountMinor shouldBe 249_900L
        cardParsed.accountSuffix shouldBe "5678"
        cardParsed.counterparty shouldBe "AMAZON"
        cardParsed.paymentMethod shouldBe "CARD"
        cardParsed.transactionDate shouldBe LocalDate.of(2026, 8, 26)

        impsParsed.direction shouldBe TransactionDirection.CREDIT
        impsParsed.amountMinor shouldBe 1_000_000L
        impsParsed.accountSuffix shouldBe "123"
        impsParsed.counterparty shouldBe "JOHN DOE"
        impsParsed.paymentMethod shouldBe "IMPS"
        impsParsed.bankReference shouldBe "418212345678"
    }

    @Test
    fun `returns unrecognized for malformed icici message`() {
        // Given
        val message = incomingSms(IciciSmsFixtures.MALFORMED_ICICI)

        // When
        val result = parser.parse(message)

        // Then
        result.shouldBeInstanceOf<BankParseResult.Unrecognized>()
    }
}
