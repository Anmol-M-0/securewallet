package day.abhi.securewallet.integration.message

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoField
import java.util.Locale

@Suppress("TooManyFunctions")
internal object BankSmsFieldExtractors {

    @Suppress("ReturnCount")
    fun extractMoney(body: String): Pair<String, Long>? {
        val firstMatch = CURRENCY_FIRST_REGEX.find(body)
        val secondMatch = if (firstMatch == null) CURRENCY_SECOND_REGEX.find(body) else null
        val noCurrencyMatch = if (firstMatch == null && secondMatch == null) {
            ACTION_AMOUNT_FALLBACK_REGEX.find(body)
        } else {
            null
        }

        val rawCurrency: String
        val rawAmount: String
        when {
            firstMatch != null -> {
                rawCurrency = firstMatch.groupValues[1]
                rawAmount = firstMatch.groupValues[2]
            }

            secondMatch != null -> {
                rawCurrency = secondMatch.groupValues[2]
                rawAmount = secondMatch.groupValues[1]
            }

            noCurrencyMatch != null -> {
                rawCurrency = "INR"
                rawAmount = noCurrencyMatch.groupValues[1]
            }

            else -> return null
        }

        val currency = normalizeCurrency(rawCurrency) ?: return null
        val amountMinor = parseAmountMinor(rawAmount) ?: return null
        return currency to amountMinor
    }

    private fun normalizeCurrency(rawCurrency: String): String? {
        val cleaned = rawCurrency.trim().uppercase(Locale.ENGLISH).removeSuffix(":").removeSuffix(".")
        return when (cleaned) {
            "RS", "INR", "₹" -> "INR"
            "USD", "$" -> "USD"
            "EUR", "€" -> "EUR"
            "GBP", "£" -> "GBP"
            else -> null
        }
    }

    @Suppress("ReturnCount")
    private fun parseAmountMinor(rawAmount: String): Long? {
        val normalized = rawAmount.replace(",", "").trim()
        return try {
            val decimal = BigDecimal(normalized)
            if (decimal <= BigDecimal.ZERO) {
                null
            } else {
                decimal
                    .multiply(BigDecimal(MINOR_UNIT_FACTOR))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact()
            }
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun extractAccountSuffix(body: String): String? {
        return ACCOUNT_SUFFIX_REGEX.find(body)
            ?.groupValues
            ?.getOrNull(1)
            ?.takeIf { suffix -> suffix.isNotBlank() }
    }

    fun extractDate(body: String): LocalDate? {
        for (pattern in DATE_PATTERNS) {
            val match = pattern.regex.find(body) ?: continue
            val parsed = tryParseDate(match.groupValues[1].trim(), pattern.formatter)
            if (parsed != null) {
                return parsed
            }
        }
        return null
    }

    private fun tryParseDate(text: String, formatter: DateTimeFormatter): LocalDate? {
        return try {
            LocalDate.parse(text, formatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    @Suppress("ReturnCount")
    fun extractMethodAndReference(body: String): Pair<String?, String?> {
        SLASH_RAIL_REF_REGEX.find(body)?.let { match ->
            val rail = match.groupValues[1].uppercase(Locale.ENGLISH)
            val reference = match.groupValues[2]
            return rail to reference
        }

        ACH_RAIL_REF_REGEX.find(body)?.let { match ->
            return "ACH" to match.groupValues[1]
        }

        UPI_REF_REGEX.find(body)?.let { match ->
            return "UPI" to match.groupValues[1]
        }

        TRANSFER_REF_REGEX.find(body)?.let { match ->
            return match.groupValues[1].uppercase(Locale.ENGLISH) to match.groupValues[2]
        }

        UTR_REF_REGEX.find(body)?.let { match ->
            val method = TRANSFER_KEYWORD_REGEX.find(body)?.groupValues?.getOrNull(1)
                ?.uppercase(Locale.ENGLISH)
            return method to match.groupValues[1]
        }

        val genericRef = GENERIC_REF_REGEX.find(body)?.groupValues?.getOrNull(1)
        val method = detectPaymentMethodKeyword(body)
        return method to genericRef
    }

    private fun detectPaymentMethodKeyword(body: String): String? {
        return when {
            UPI_KEYWORD_REGEX.containsMatchIn(body) -> "UPI"
            TRANSFER_KEYWORD_REGEX.containsMatchIn(body) ->
                TRANSFER_KEYWORD_REGEX.find(body)?.groupValues?.getOrNull(1)?.uppercase(Locale.ENGLISH)
            ATM_KEYWORD_REGEX.containsMatchIn(body) -> "ATM"
            CARD_KEYWORD_REGEX.containsMatchIn(body) -> "CARD"
            else -> null
        }
    }

    fun extractCounterparty(body: String): String? {
        val candidates = sequence {
            yield(SEMICOLON_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(SLASH_PATH_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(ACH_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(CR_TO_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(TRF_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(VPA_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(ON_MERCHANT_AFTER_DATE_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(ORDER_ID_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(USED_AT_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
            yield(PREPOSITION_COUNTERPARTY_REGEX.find(body)?.groupValues?.getOrNull(1))
        }
        return candidates
            .mapNotNull { raw -> raw?.let(::cleanCounterparty) }
            .firstOrNull()
    }

    private fun cleanCounterparty(raw: String): String? {
        val trimmed = raw.trim().trimEnd(',', ';', ':')
        val cleaned = if (trimmed.endsWith(".") && !ABBREVIATION_SUFFIX_REGEX.containsMatchIn(trimmed)) {
            trimmed.dropLast(1).trimEnd()
        } else {
            trimmed
        }
        val lower = cleaned.lowercase(Locale.ENGLISH)
        val isGeneric = cleaned.isEmpty() ||
            lower.startsWith("your ") ||
            lower.startsWith("acct") ||
            lower.startsWith("a/c") ||
            lower.startsWith("upi/") ||
            lower.startsWith("imps/") ||
            lower.startsWith("neft/") ||
            lower.startsWith("ach/") ||
            lower == "atm" ||
            lower == "pos" ||
            lower.startsWith("atm id") ||
            lower.startsWith("a/c linked")
        return if (isGeneric) null else cleaned
    }

    private data class DatePattern(
        val regex: Regex,
        val formatter: DateTimeFormatter
    )

    private const val MINOR_UNIT_FACTOR = 100
    private const val TWO_DIGIT_YEAR_BASE = 2000

    private val CURRENCY_FIRST_REGEX = Regex(
        """(Rs\.?:?|INR:?|₹|USD|\$|EUR|€|GBP|£)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_SECOND_REGEX = Regex(
        """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(INR|Rs\.?)""",
        RegexOption.IGNORE_CASE
    )
    private val ACTION_AMOUNT_FALLBACK_REGEX = Regex(
        """\b(?:debited|credited|spent|paid)\s+(?:by|for|with)\s+([0-9][0-9,]*(?:\.[0-9]{1,2})?)\b""",
        RegexOption.IGNORE_CASE
    )

    private val ACCOUNT_SUFFIX_REGEX = Regex(
        pattern = "(?:Acct|A/c|AC|Account|OneCard|Card)(?:\\s+No\\.?)?" +
            "(?:\\s+ending)?\\s*(?:xx|x+|\\*+)?([0-9]{3,6})\\b",
        option = RegexOption.IGNORE_CASE
    )

    private val SLASH_RAIL_REF_REGEX = Regex(
        """\b(UPI|IMPS|NEFT|RTGS)/(?:P2[MA]/)?([A-Za-z0-9]{6,24})(?:/|\b)""",
        RegexOption.IGNORE_CASE
    )
    private val ACH_RAIL_REF_REGEX = Regex(
        """\bACH/[^/\n.]+/([A-Za-z0-9]{6,24})\b""",
        RegexOption.IGNORE_CASE
    )
    private val UPI_REF_REGEX = Regex(
        """\bUPI(?:\s*[:/-]|\s+Ref(?:\s*No\.?)?[:\s-]+)\s*([A-Za-z0-9]{6,24})\b""",
        RegexOption.IGNORE_CASE
    )
    private val TRANSFER_REF_REGEX = Regex(
        """\b(IMPS|NEFT|RTGS)\b[^\n]*?(?:Ref\.?(?:\s*No\.?)?[:\s-]+|[:/-]\s*)([A-Za-z0-9]{6,24})\b""",
        RegexOption.IGNORE_CASE
    )
    private val TRANSFER_KEYWORD_REGEX = Regex(
        """\b(IMPS|NEFT|RTGS|ACH)\b""",
        RegexOption.IGNORE_CASE
    )
    private val UTR_REF_REGEX = Regex(
        """\bUTR(?:\s*No\.?)?[:\s-]+([A-Za-z0-9]{6,24})\b""",
        RegexOption.IGNORE_CASE
    )
    private val GENERIC_REF_REGEX = Regex(
        """\bRef(?:\s*No\.?|\s*no\.?|\s*no|no)?[:\s-]+([A-Za-z0-9]{6,24})\b""",
        RegexOption.IGNORE_CASE
    )
    private val UPI_KEYWORD_REGEX = Regex("""\bUPI\b""", RegexOption.IGNORE_CASE)
    private val CARD_KEYWORD_REGEX = Regex("""\b(?:Debit|Credit)?\s*(?:Card|OneCard)\b""", RegexOption.IGNORE_CASE)
    private val ATM_KEYWORD_REGEX = Regex("""\bATM\b""", RegexOption.IGNORE_CASE)

    private val SEMICOLON_COUNTERPARTY_REGEX = Regex(
        """;\s*([^;\n]+?)\s+(?:credited|debited)\b""",
        RegexOption.IGNORE_CASE
    )
    private val SLASH_PATH_COUNTERPARTY_REGEX = Regex(
        pattern = "\\b(?:UPI(?:/P2[MA])?|IMPS|NEFT|RTGS)/[A-Za-z0-9]{6,24}/" +
            "([^.\\n;]+?)(?=\\s*(?:\\.|$|;|\\bAvl\\b|\\bBal\\b|\\bTotal\\b|\\bNew\\b|\\bClear\\b|\\bNot\\b))",
        option = RegexOption.IGNORE_CASE
    )
    private val ACH_COUNTERPARTY_REGEX = Regex(
        """\bACH/([^/\n.]+)(?:/[A-Za-z0-9]+)?""",
        RegexOption.IGNORE_CASE
    )
    private val CR_TO_COUNTERPARTY_REGEX = Regex(
        """\bCr\.\s+to\s+([A-Za-z0-9@._&' -]{2,50}?)(?=\s*(?:\(|\bon\b|[.;,]|$))""",
        RegexOption.IGNORE_CASE
    )
    private val TRF_COUNTERPARTY_REGEX = Regex(
        """\b(?:trf\s+to|transfer\s+from)\s+([A-Za-z0-9@._&' -]{2,50}?)(?=\s*(?:\bRef|\bAvl|\bBal|[.;,]|$))""",
        RegexOption.IGNORE_CASE
    )
    private val VPA_COUNTERPARTY_REGEX = Regex(
        """\bVPA\s+([A-Za-z0-9._-]+@[A-Za-z0-9]+)\b""",
        RegexOption.IGNORE_CASE
    )
    private val ON_MERCHANT_AFTER_DATE_REGEX = Regex(
        pattern = "\\bon\\s+[0-9]{1,2}[-/ ]?[A-Za-z0-9]{2,3}[-/ ]?[0-9]{2,4}\\s+on\\s+" +
            "([A-Za-z0-9@&._' -]{2,50}?)(?=\\s*(?:\\bAvl\\b|\\bBal\\b|\\bIf\\b|\\bCall\\b|[.;,]|$))",
        option = RegexOption.IGNORE_CASE
    )
    private val ORDER_ID_COUNTERPARTY_REGEX = Regex(
        """\bfor\s+(order\s+#[A-Za-z0-9-]+)\b""",
        RegexOption.IGNORE_CASE
    )
    private val USED_AT_COUNTERPARTY_REGEX = Regex(
        """\bhas been used at\s+([A-Za-z0-9@&._' -]{2,50}?)\s+for\b""",
        RegexOption.IGNORE_CASE
    )
    private val PREPOSITION_COUNTERPARTY_REGEX = Regex(
        pattern = "\\b(?:at|to|from|towards)\\s+([A-Za-z0-9@&._' -]{2,50}?)" +
            "(?=\\s*(?:\\(|\\bon\\b|\\bvia\\b|\\busing\\b|\\bfrom\\b|\\bby\\b|\\bUPI\\b|" +
            "\\bIMPS\\b|\\bNEFT\\b|\\bRefno\\b|\\bRef\\b|\\bAvl\\b|\\bBal\\b|" +
            "\\bNot\\b|\\bIf\\b|\\bTrxn\\b|\\bUpdated\\b|\\bCall\\b|[.;,]|$))",
        option = RegexOption.IGNORE_CASE
    )
    private val ABBREVIATION_SUFFIX_REGEX = Regex(
        """\b(?:Inc|Ltd|Pvt|Co|Corp)\.$""",
        RegexOption.IGNORE_CASE
    )

    private val FORMATTER_DD_MMM_YYYY: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("d-MMM-yyyy")
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_MMM_YY: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("d-MMM-")
        .appendValueReduced(ChronoField.YEAR, 2, 2, TWO_DIGIT_YEAR_BASE)
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_COMPACT_MMM_YYYY: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("dMMMyyyy")
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_COMPACT_MMM_YY: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("dMMM")
        .appendValueReduced(ChronoField.YEAR, 2, 2, TWO_DIGIT_YEAR_BASE)
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_SPACE_MMM_YYYY: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("d MMM yyyy")
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_SLASH_YYYY: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendPattern("d/M/yyyy")
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_SLASH_YY: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendPattern("d/M/")
        .appendValueReduced(ChronoField.YEAR, 2, 2, TWO_DIGIT_YEAR_BASE)
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_DASH_YYYY: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendPattern("d-M-yyyy")
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_DD_DASH_YY: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendPattern("d-M-")
        .appendValueReduced(ChronoField.YEAR, 2, 2, TWO_DIGIT_YEAR_BASE)
        .toFormatter(Locale.ENGLISH)

    private val FORMATTER_ISO: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val DATE_PATTERNS = listOf(
        DatePattern(Regex("""\b([0-9]{1,2}-[A-Za-z]{3}-[0-9]{4})\b"""), FORMATTER_DD_MMM_YYYY),
        DatePattern(Regex("""\b([0-9]{1,2}-[A-Za-z]{3}-[0-9]{2})\b"""), FORMATTER_DD_MMM_YY),
        DatePattern(Regex("""\b([0-9]{1,2}[A-Za-z]{3}[0-9]{4})\b"""), FORMATTER_DD_COMPACT_MMM_YYYY),
        DatePattern(Regex("""\b([0-9]{1,2}[A-Za-z]{3}[0-9]{2})\b"""), FORMATTER_DD_COMPACT_MMM_YY),
        DatePattern(Regex("""\b([0-9]{1,2}\s+[A-Za-z]{3}\s+[0-9]{4})\b"""), FORMATTER_DD_SPACE_MMM_YYYY),
        DatePattern(Regex("""\b([0-9]{4}-[0-9]{2}-[0-9]{2})(?=[:\s]|$|[^0-9-])"""), FORMATTER_ISO),
        DatePattern(Regex("""\b([0-9]{1,2}/[0-9]{1,2}/[0-9]{4})\b"""), FORMATTER_DD_SLASH_YYYY),
        DatePattern(Regex("""\b([0-9]{1,2}/[0-9]{1,2}/[0-9]{2})\b"""), FORMATTER_DD_SLASH_YY),
        DatePattern(Regex("""\b([0-9]{1,2}-[0-9]{1,2}-[0-9]{4})\b"""), FORMATTER_DD_DASH_YYYY),
        DatePattern(Regex("""\b([0-9]{1,2}-[0-9]{1,2}-[0-9]{2})\b"""), FORMATTER_DD_DASH_YY)
    )
}
