package day.abhi.securewallet.integration.message

import javax.inject.Inject

interface BankMessageParser {
    val bank: BankCode
    val parserCode: String
    val version: Int

    fun supports(message: IncomingMessage, detection: BankDetectionResult): Boolean
    fun parse(message: IncomingMessage): BankParseResult
}

/**
 * Extension hook for a future local schema-constrained interpreter (e.g., Gemma 270M or MobileMoE-S)
 * when deterministic bank parsers cannot recognize a message format.
 * Any future implementation must run strictly on-device, enforce schema validation,
 * and route output to user review rather than silently committing transactions.
 */
interface FallbackMessageInterpreter {
    suspend fun interpret(message: IncomingMessage, bankHint: BankCode): BankParseResult?
}

class NoOpFallbackMessageInterpreter @Inject constructor() : FallbackMessageInterpreter {
    override suspend fun interpret(message: IncomingMessage, bankHint: BankCode): BankParseResult? {
        return null
    }
}

class ParserRegistry @Inject constructor(
    private val parsers: Set<@JvmSuppressWildcards BankMessageParser>
) {
    fun resolve(
        message: IncomingMessage,
        detection: BankDetectionResult
    ): List<BankMessageParser> {
        return parsers
            .filter { parser ->
                parser.bank == detection.bank && parser.supports(message, detection)
            }
            .sortedByDescending { parser -> parser.version }
    }
}
