package day.abhi.securewallet.integration.message

import day.abhi.securewallet.base.time.TimeProvider
import day.abhi.securewallet.data.model.Account
import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.Expense
import day.abhi.securewallet.data.model.Income
import day.abhi.securewallet.data.model.Transaction
import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.model.primitive.ColorInt
import day.abhi.securewallet.data.model.primitive.NotBlankTrimmedString
import day.abhi.securewallet.data.repository.AccountRepository
import day.abhi.securewallet.data.repository.TransactionRepository
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class MessageIntegrationPipelineTest {

    private val accountRepository = mockk<AccountRepository>()
    private val transactionRepository = mockk<TransactionRepository>()
    private val doubleEntryLedgerBridge = mockk<DoubleEntryLedgerBridge>()
    private val timeProvider = mockk<TimeProvider>()

    private lateinit var store: InMemoryMessageIntegrationStore
    private lateinit var integration: MessageIntegration

    private val iciciAccount = Account(
        id = AccountId(UUID.fromString("11111111-1111-1111-1111-111111111111")),
        name = NotBlankTrimmedString.unsafe("ICICI xx123"),
        asset = AssetCode.unsafe("INR"),
        color = ColorInt(0),
        icon = null,
        includeInBalance = true,
        orderNum = 1.0
    )

    private val otherInrAccount = Account(
        id = AccountId(UUID.fromString("22222222-2222-2222-2222-222222222222")),
        name = NotBlankTrimmedString.unsafe("Cash INR"),
        asset = AssetCode.unsafe("INR"),
        color = ColorInt(0),
        icon = null,
        includeInBalance = true,
        orderNum = 0.0
    )

    private val usdAccount = Account(
        id = AccountId(UUID.fromString("33333333-3333-3333-3333-333333333333")),
        name = NotBlankTrimmedString.unsafe("USD Bank"),
        asset = AssetCode.USD,
        color = ColorInt(0),
        icon = null,
        includeInBalance = true,
        orderNum = 2.0
    )

    @Before
    fun setup() {
        store = InMemoryMessageIntegrationStore(initialEnabled = true, initialConsent = true)
        every { timeProvider.utcNow() } returns Instant.parse("2026-12-13T10:20:00Z")
        every { timeProvider.localDateNow() } returns LocalDate.of(2026, 12, 13)
        every { timeProvider.localNow() } returns LocalDateTime.of(2026, 12, 13, 10, 20, 0)

        coEvery { accountRepository.findAll() } returns listOf(otherInrAccount, iciciAccount, usdAccount)
        coEvery { transactionRepository.save(any()) } returns Unit
        coEvery { doubleEntryLedgerBridge.post(any(), any(), any(), any()) } returns "journal-entry-1"

        val deduplicator = DefaultTransactionDeduplicator(store)
        val normalizer = DefaultTransactionNormalizer()
        val gateway = RepositoryTransactionIngestionGateway(
            accountRepository = accountRepository,
            transactionRepository = transactionRepository,
            transactionDeduplicator = deduplicator,
            transactionNormalizer = normalizer,
            doubleEntryLedgerBridge = doubleEntryLedgerBridge
        )

        val parsers: Set<BankMessageParser> = buildSet {
            add(IciciBankSmsParser())
            addAll(BankProfiles.NON_ICICI.map(::ProfileBankSmsParser))
        }

        integration = MessageIntegration(
            bankDetector = DefaultBankDetector(),
            parserRegistry = ParserRegistry(parsers),
            fallbackInterpreter = NoOpFallbackMessageInterpreter(),
            validator = DefaultTransactionValidator(),
            deduplicator = deduplicator,
            ingestionGateway = gateway,
            store = store,
            timeProvider = timeProvider
        )
    }

    @Test
    fun `ingests icici debit into matching suffix account as expense`() = runTest {
        // Given
        val savedSlot = slot<Transaction>()
        coEvery { transactionRepository.save(capture(savedSlot)) } returns Unit
        val message = incomingSms(IciciSmsFixtures.DEBIT_UPI)

        // When
        val result = integration.process(message)

        // Then
        val ingested = result.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        ingested.account shouldBe iciciAccount.id
        val expense = savedSlot.captured.shouldBeInstanceOf<Expense>()
        expense.account shouldBe iciciAccount.id
        expense.value.amount.value shouldBe 905.87
        expense.value.asset shouldBe AssetCode.unsafe("INR")
        expense.category shouldBe null
        expense.settled shouldBe true
        expense.time shouldBe Instant.parse("2026-12-13T00:00:00Z")
        expense.title?.value shouldBe "VenFoo Inc."
        expense.description?.value.orEmpty() shouldContain "BANK_SMS"
        expense.description?.value.orEmpty() shouldContain "123657492324"
        expense.description?.value.orEmpty() shouldContain "ICICI_SMS_V1"
        coVerify(exactly = 1) {
            doubleEntryLedgerBridge.post(
                validated = match { v -> v.amountMinor == 90_587L && v.counterparty == "VenFoo Inc." },
                account = iciciAccount,
                transaction = expense,
                dedupeKey = any()
            )
        }
    }

    @Test
    fun `ingests icici credit into income`() = runTest {
        // Given
        val savedSlot = slot<Transaction>()
        coEvery { transactionRepository.save(capture(savedSlot)) } returns Unit
        val message = incomingSms(IciciSmsFixtures.CREDIT_UPI)

        // When
        val result = integration.process(message)

        // Then
        result.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        val income = savedSlot.captured.shouldBeInstanceOf<Income>()
        income.value.amount.value shouldBe 2500.0
        income.title?.value shouldBe "Acme Corp"
    }

    @Test
    fun `deduplicates identical message processed twice`() = runTest {
        // Given
        val message = incomingSms(IciciSmsFixtures.DEBIT_UPI)

        // When
        val first = integration.process(message)
        val second = integration.process(message)

        // Then
        val ingested = first.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        val duplicate = second.shouldBeInstanceOf<MessageProcessingResult.Duplicate>()
        duplicate.existingTransaction shouldBe ingested.transaction
        coVerify(exactly = 1) { transactionRepository.save(any()) }
    }

    @Test
    fun `does not merge two distinct transactions with identical amounts`() = runTest {
        // Given
        val firstWithRef = incomingSms(IciciSmsFixtures.DEBIT_UPI)
        val secondWithDifferentRef = incomingSms(IciciSmsFixtures.DISTINCT_SAME_AMOUNT_SECOND_REF)

        val firstNoRef = incomingSms(
            body = IciciSmsFixtures.MISSING_REFERENCE,
            receivedAt = Instant.parse("2026-12-13T09:00:00Z")
        )
        val secondNoRefLater = incomingSms(
            body = IciciSmsFixtures.MISSING_REFERENCE_SECOND_DISTINCT,
            receivedAt = Instant.parse("2026-12-13T17:30:00Z")
        )

        // When
        val r1 = integration.process(firstWithRef)
        val r2 = integration.process(secondWithDifferentRef)
        val r3 = integration.process(firstNoRef)
        val r4 = integration.process(secondNoRefLater)

        // Then
        r1.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        r2.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        r3.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        r4.shouldBeInstanceOf<MessageProcessingResult.Ingested>()
        coVerify(exactly = 4) { transactionRepository.save(any()) }
    }

    @Test
    fun `failed and pending transactions are not persisted to ledger`() = runTest {
        // When
        val failedResult = integration.process(incomingSms(IciciSmsFixtures.FAILED_TXN))
        val pendingResult = integration.process(incomingSms(IciciSmsFixtures.PENDING_TXN))

        // Then
        failedResult.shouldBeInstanceOf<MessageProcessingResult.NonCompleted>().status shouldBe
            BankTransactionStatus.FAILED
        pendingResult.shouldBeInstanceOf<MessageProcessingResult.NonCompleted>().status shouldBe
            BankTransactionStatus.PENDING
        coVerify(exactly = 0) { transactionRepository.save(any()) }
    }

    @Test
    fun `unknown transactional sender is routed to review instead of silently discarded`() = runTest {
        // Given
        val unknown = incomingSms(
            body = "Acme FinTech Acct xx999 debited for Rs. 750.00 on 13-dec-26 at FreshMart.",
            sender = IciciSmsFixtures.SENDER_UNKNOWN
        )

        // When
        val result = integration.process(unknown)

        // Then
        val review = result.shouldBeInstanceOf<MessageProcessingResult.NeedsReview>()
        review.reason shouldBe ReviewReason.UNKNOWN_SENDER
        review.fallbackAttempted shouldBe true
        store.currentState().pendingReviewCount shouldBe 1
        coVerify(exactly = 0) { transactionRepository.save(any()) }
    }

    @Test
    fun `otp and promotional messages are ignored without saving`() = runTest {
        // When
        val otp = integration.process(incomingSms(IciciSmsFixtures.OTP_MSG))
        val promo = integration.process(incomingSms(IciciSmsFixtures.PROMOTIONAL_MSG))

        // Then
        otp shouldBe MessageProcessingResult.Ignored(IgnoreReason.OTP)
        promo shouldBe MessageProcessingResult.Ignored(IgnoreReason.PROMOTIONAL)
        coVerify(exactly = 0) { transactionRepository.save(any()) }
    }

    @Test
    fun `missing date fails validation instead of inventing timestamp`() = runTest {
        // When
        val result = integration.process(incomingSms(IciciSmsFixtures.MISSING_DATE_TXN))

        // Then
        val failed = result.shouldBeInstanceOf<MessageProcessingResult.ValidationFailed>()
        failed.errors shouldBe listOf(ValidationError.MISSING_TRANSACTION_DATE)
        coVerify(exactly = 0) { transactionRepository.save(any()) }
    }

    @Test
    fun `requires explicit user consent and enabled state`() = runTest {
        // Given
        store.setConsentGranted(false)

        // When
        val noConsent = integration.process(incomingSms(IciciSmsFixtures.DEBIT_UPI))

        // Then
        noConsent shouldBe MessageProcessingResult.Ignored(IgnoreReason.CONSENT_NOT_GRANTED)

        // Given
        store.setConsentGranted(true)
        store.setEnabled(false)

        // When
        val disabled = integration.process(incomingSms(IciciSmsFixtures.DEBIT_UPI))

        // Then
        disabled shouldBe MessageProcessingResult.Ignored(IgnoreReason.INTEGRATION_DISABLED)
        coVerify(exactly = 0) { transactionRepository.save(any()) }
    }

    @Test
    fun `routes to review when no account exists in transaction currency`() = runTest {
        // Given
        coEvery { accountRepository.findAll() } returns listOf(usdAccount)

        // When
        val result = integration.process(incomingSms(IciciSmsFixtures.DEBIT_UPI))

        // Then
        val review = result.shouldBeInstanceOf<MessageProcessingResult.NeedsReview>()
        review.reason shouldBe ReviewReason.NO_MATCHING_CURRENCY_ACCOUNT
        coVerify(exactly = 0) { transactionRepository.save(any()) }
    }
}
