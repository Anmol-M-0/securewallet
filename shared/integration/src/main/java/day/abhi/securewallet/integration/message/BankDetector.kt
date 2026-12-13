package day.abhi.securewallet.integration.message

import javax.inject.Inject

interface BankDetector {
    fun detect(message: IncomingMessage): BankDetectionResult
}

class DefaultBankDetector @Inject constructor() : BankDetector {

    override fun detect(message: IncomingMessage): BankDetectionResult {
        val normalizedSender = extractDltSenderCode(message.sender)
        val body = message.body.trim()
        val transactional = looksTransactional(body)

        val senderProfile = BankProfiles.ALL.firstOrNull { profile ->
            normalizedSender in profile.senderCodes
        }

        if (senderProfile != null) {
            val bodyMatches = senderProfile.bodyPatterns.any { regex -> regex.containsMatchIn(body) }
            val confidence = if (bodyMatches) DetectionConfidence.HIGH else DetectionConfidence.LOW
            return BankDetectionResult(
                bank = senderProfile.bank,
                confidence = confidence,
                looksTransactional = transactional
            )
        }

        val bodyProfile = BankProfiles.ALL.firstOrNull { profile ->
            profile.bodyPatterns.any { regex -> regex.containsMatchIn(body) }
        }

        return if (bodyProfile != null) {
            BankDetectionResult(
                bank = bodyProfile.bank,
                confidence = DetectionConfidence.LOW,
                looksTransactional = transactional
            )
        } else {
            BankDetectionResult(
                bank = BankCode.UNKNOWN,
                confidence = DetectionConfidence.NONE,
                looksTransactional = transactional
            )
        }
    }

    private fun extractDltSenderCode(rawSender: String): String {
        val upper = rawSender.trim().uppercase()
        val withoutServiceSuffix = DLT_SUFFIX_REGEX.replace(upper, "")
        return DLT_PREFIX_REGEX.replace(withoutServiceSuffix, "")
    }

    private fun looksTransactional(body: String): Boolean {
        val nonTransactionalCue = NON_TRANSACTIONAL_CUE_REGEX.containsMatchIn(body) &&
            !TRANSACTION_ACTION_REGEX.containsMatchIn(body)
        val blockedByNonTransactional =
            NON_SPEND_ALERT_REGEX.containsMatchIn(body) || nonTransactionalCue
        return body.isNotBlank() &&
            !blockedByNonTransactional &&
            TRANSACTION_ACTION_REGEX.containsMatchIn(body) &&
            AMOUNT_CUE_REGEX.containsMatchIn(body)
    }

    private companion object {
        val DLT_PREFIX_REGEX = Regex("""^[A-Z0-9]{2}[-_]""")
        val DLT_SUFFIX_REGEX = Regex("""-[TS]$""")
        val TRANSACTION_ACTION_REGEX = Regex(
            pattern = "\\b(debited|credited|dr\\.|spent|paid|withdrawn|deducted|" +
                "charged|sent|received|deposited|refund|refunded|reversed|reversal|failed|declined)\\b",
            option = RegexOption.IGNORE_CASE
        )
        val AMOUNT_CUE_REGEX = Regex(
            """(?:Rs\.?:?|INR:?|₹|USD|\$|EUR|€|GBP|£)\s*[0-9]""",
            RegexOption.IGNORE_CASE
        )
        val NON_SPEND_ALERT_REGEX = Regex(
            pattern = "\\b(will be debited|e-mandate|statement\\b.*\\bis generated|" +
                "min due|converted into a .* emi|returned unpaid)\\b",
            option = RegexOption.IGNORE_CASE
        )
        val NON_TRANSACTIONAL_CUE_REGEX = Regex(
            """\b(otp|one time password|verification code|pre-approved|apply now|exclusive offer)\b""",
            RegexOption.IGNORE_CASE
        )
    }
}
