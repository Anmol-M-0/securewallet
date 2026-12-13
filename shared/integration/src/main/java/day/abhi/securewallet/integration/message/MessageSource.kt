package day.abhi.securewallet.integration.message

import day.abhi.securewallet.base.time.TimeProvider
import javax.inject.Inject

sealed interface MessageSourceAvailability {
    data object Available : MessageSourceAvailability
    data class PolicyDeferred(val reason: String) : MessageSourceAvailability
}

interface MessageSource {
    val sourceType: MessageSourceType
    fun availability(): MessageSourceAvailability
}

/**
 * Contract for a future Android Telephony SMS receiving adapter (BroadcastReceiver + WorkManager).
 * Deliberately not backed by READ_SMS / RECEIVE_SMS permissions until Google Play policy
 * eligibility and declaration approval are explicitly established.
 */
interface SmsReceiverPort : MessageSource {
    override val sourceType: MessageSourceType
        get() = MessageSourceType.ANDROID_SMS
}

class PolicyDeferredSmsReceiverPort @Inject constructor() : SmsReceiverPort {
    override fun availability(): MessageSourceAvailability {
        return MessageSourceAvailability.PolicyDeferred(
            reason = "Automatic SMS receiving is deferred pending Google Play SMS policy approval"
        )
    }
}

class ManualMessageImportSource @Inject constructor(
    private val messageIntegration: MessageIntegration,
    private val timeProvider: TimeProvider
) : MessageSource {

    override val sourceType: MessageSourceType = MessageSourceType.USER_IMPORT

    override fun availability(): MessageSourceAvailability {
        return MessageSourceAvailability.Available
    }

    suspend fun importMessage(
        sender: String,
        body: String
    ): MessageProcessingResult {
        val message = IncomingMessage(
            sender = sender.trim().ifEmpty { DEFAULT_MANUAL_SENDER },
            body = body,
            receivedAt = timeProvider.utcNow(),
            sourceType = MessageSourceType.USER_IMPORT,
            platformKey = null
        )
        return messageIntegration.process(message)
    }

    private companion object {
        const val DEFAULT_MANUAL_SENDER = "MANUAL_IMPORT"
    }
}
