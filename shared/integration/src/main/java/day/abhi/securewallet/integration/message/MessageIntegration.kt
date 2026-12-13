package day.abhi.securewallet.integration.message

import day.abhi.securewallet.base.time.TimeProvider
import day.abhi.securewallet.integration.IngestionCandidate
import day.abhi.securewallet.integration.IngestionOutcome
import day.abhi.securewallet.integration.IntegrationSource
import day.abhi.securewallet.integration.IntegrationSourceType
import day.abhi.securewallet.integration.TransactionIngestionGateway
import timber.log.Timber
import javax.inject.Inject

class MessageIntegration @Inject constructor(
    private val bankDetector: BankDetector,
    private val parserRegistry: ParserRegistry,
    private val fallbackInterpreter: FallbackMessageInterpreter,
    private val validator: TransactionValidator,
    private val deduplicator: TransactionDeduplicator,
    private val ingestionGateway: TransactionIngestionGateway,
    private val store: MessageIntegrationStore,
    private val timeProvider: TimeProvider
) : IntegrationSource {

    override val sourceKey: String = INTEGRATION_KEY
    override val sourceType: IntegrationSourceType = IntegrationSourceType.BANK_SMS

    @Suppress("ReturnCount")
    suspend fun process(message: IncomingMessage): MessageProcessingResult {
        val state = store.currentState()
        if (!state.consentGranted) {
            return recordIgnored(IgnoreReason.CONSENT_NOT_GRANTED, BankCode.UNKNOWN)
        }
        if (!state.enabled) {
            return recordIgnored(IgnoreReason.INTEGRATION_DISABLED, BankCode.UNKNOWN)
        }

        val detection = bankDetector.detect(message)
        val parsers = parserRegistry.resolve(message, detection)

        if (parsers.isEmpty()) {
            return handleNoDeterministicParser(message, detection)
        }

        return runParsers(message, detection, parsers)
    }

    @Suppress("ReturnCount")
    private suspend fun runParsers(
        message: IncomingMessage,
        detection: BankDetectionResult,
        parsers: List<BankMessageParser>
    ): MessageProcessingResult {
        var lastUnrecognized: BankParseResult.Unrecognized? = null

        for (parser in parsers) {
            when (val parseResult = parser.parse(message)) {
                is BankParseResult.Parsed -> {
                    return handleParsedTransaction(message, detection, parseResult.transaction)
                }

                is BankParseResult.Ignored -> {
                    return recordIgnored(parseResult.reason, detection.bank)
                }

                is BankParseResult.Unrecognized -> {
                    lastUnrecognized = parseResult
                }
            }
        }

        val fallbackResult = fallbackInterpreter.interpret(message, detection.bank)
        if (fallbackResult is BankParseResult.Parsed) {
            return handleParsedTransaction(message, detection, fallbackResult.transaction)
        }

        val shouldReview = lastUnrecognized?.looksTransactional == true || detection.looksTransactional
        return if (shouldReview) {
            recordNeedsReview(
                reason = ReviewReason.UNSUPPORTED_FORMAT,
                bankHint = detection.bank,
                fallbackAttempted = true
            )
        } else {
            recordIgnored(IgnoreReason.NON_TRANSACTIONAL, detection.bank)
        }
    }

    @Suppress("ReturnCount")
    private suspend fun handleNoDeterministicParser(
        message: IncomingMessage,
        detection: BankDetectionResult
    ): MessageProcessingResult {
        if (!detection.looksTransactional) {
            return recordIgnored(IgnoreReason.NON_TRANSACTIONAL, detection.bank)
        }

        val fallbackResult = fallbackInterpreter.interpret(message, detection.bank)
        if (fallbackResult is BankParseResult.Parsed) {
            return handleParsedTransaction(message, detection, fallbackResult.transaction)
        }

        val reviewReason = if (detection.bank == BankCode.UNKNOWN) {
            ReviewReason.UNKNOWN_SENDER
        } else {
            ReviewReason.UNSUPPORTED_FORMAT
        }
        return recordNeedsReview(
            reason = reviewReason,
            bankHint = detection.bank,
            fallbackAttempted = true
        )
    }

    @Suppress("ReturnCount")
    private suspend fun handleParsedTransaction(
        message: IncomingMessage,
        detection: BankDetectionResult,
        parsed: ParsedBankTransaction
    ): MessageProcessingResult {
        if (parsed.status == BankTransactionStatus.FAILED ||
            parsed.status == BankTransactionStatus.PENDING
        ) {
            store.recordLastStatus(
                status = LastProcessingStatus(
                    outcome = ProcessingOutcomeCode.NON_COMPLETED,
                    bank = detection.bank,
                    timestamp = timeProvider.utcNow(),
                    detailCode = parsed.status.name
                ),
                incrementReviewCount = parsed.status == BankTransactionStatus.PENDING
            )
            Timber.d("MessageIntegration non-completed status=%s bank=%s", parsed.status.name, detection.bank.name)
            return MessageProcessingResult.NonCompleted(
                status = parsed.status,
                parsed = parsed
            )
        }

        val validated = validator.validate(parsed).fold(
            ifLeft = { errors ->
                store.recordLastStatus(
                    status = LastProcessingStatus(
                        outcome = ProcessingOutcomeCode.VALIDATION_FAILED,
                        bank = detection.bank,
                        timestamp = timeProvider.utcNow(),
                        detailCode = errors.joinToString(",") { err -> err.name }
                    ),
                    incrementReviewCount = false
                )
                Timber.w("MessageIntegration validation failed bank=%s", detection.bank.name)
                return MessageProcessingResult.ValidationFailed(errors)
            },
            ifRight = { valid -> valid }
        )

        val dedupeKey = deduplicator.dedupeKey(message, parsed)
        val sourceType = when (message.sourceType) {
            MessageSourceType.ANDROID_SMS -> IntegrationSourceType.BANK_SMS
            MessageSourceType.USER_IMPORT -> IntegrationSourceType.MANUAL_MESSAGE_IMPORT
        }

        val candidate = IngestionCandidate(
            sourceType = sourceType,
            dedupeKey = dedupeKey,
            parsed = parsed,
            validated = validated,
            preferredAccount = null
        )

        return when (val outcome = ingestionGateway.ingest(candidate)) {
            is IngestionOutcome.Ingested -> {
                store.recordLastStatus(
                    status = LastProcessingStatus(
                        outcome = ProcessingOutcomeCode.INGESTED,
                        bank = detection.bank,
                        timestamp = timeProvider.utcNow(),
                        detailCode = parsed.parser
                    ),
                    incrementReviewCount = false
                )
                Timber.d("MessageIntegration ingested bank=%s parser=%s", detection.bank.name, parsed.parser)
                MessageProcessingResult.Ingested(
                    transaction = outcome.transaction,
                    account = outcome.account,
                    parsed = parsed
                )
            }

            is IngestionOutcome.Duplicate -> {
                store.recordLastStatus(
                    status = LastProcessingStatus(
                        outcome = ProcessingOutcomeCode.DUPLICATE,
                        bank = detection.bank,
                        timestamp = timeProvider.utcNow(),
                        detailCode = parsed.parser
                    ),
                    incrementReviewCount = false
                )
                Timber.d("MessageIntegration duplicate bank=%s", detection.bank.name)
                MessageProcessingResult.Duplicate(
                    dedupeKey = outcome.dedupeKey,
                    existingTransaction = outcome.existingTransaction
                )
            }

            is IngestionOutcome.NoMatchingAccount -> {
                recordNeedsReview(
                    reason = ReviewReason.NO_MATCHING_CURRENCY_ACCOUNT,
                    bankHint = detection.bank,
                    fallbackAttempted = false
                )
            }

            is IngestionOutcome.Failed -> {
                recordNeedsReview(
                    reason = ReviewReason.UNSUPPORTED_FORMAT,
                    bankHint = detection.bank,
                    fallbackAttempted = false
                )
            }
        }
    }

    private suspend fun recordIgnored(
        reason: IgnoreReason,
        bank: BankCode
    ): MessageProcessingResult.Ignored {
        store.recordLastStatus(
            status = LastProcessingStatus(
                outcome = ProcessingOutcomeCode.IGNORED,
                bank = bank,
                timestamp = timeProvider.utcNow(),
                detailCode = reason.name
            ),
            incrementReviewCount = false
        )
        Timber.d("MessageIntegration ignored reason=%s", reason.name)
        return MessageProcessingResult.Ignored(reason)
    }

    private suspend fun recordNeedsReview(
        reason: ReviewReason,
        bankHint: BankCode,
        fallbackAttempted: Boolean
    ): MessageProcessingResult.NeedsReview {
        store.recordLastStatus(
            status = LastProcessingStatus(
                outcome = ProcessingOutcomeCode.NEEDS_REVIEW,
                bank = bankHint,
                timestamp = timeProvider.utcNow(),
                detailCode = reason.name
            ),
            incrementReviewCount = true
        )
        Timber.d("MessageIntegration needs_review reason=%s bank=%s", reason.name, bankHint.name)
        return MessageProcessingResult.NeedsReview(
            reason = reason,
            bankHint = bankHint,
            fallbackAttempted = fallbackAttempted
        )
    }

    private companion object {
        const val INTEGRATION_KEY = "message_integration"
    }
}
