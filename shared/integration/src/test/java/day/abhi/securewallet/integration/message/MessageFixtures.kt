package day.abhi.securewallet.integration.message

import day.abhi.securewallet.data.model.TransactionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant

object IciciSmsFixtures {
    const val SENDER_ICICI = "VM-ICICIB"
    const val SENDER_ICICI_DLT_T = "VM-ICICIB-T"
    const val SENDER_ICICI_DLT_S = "AD-ICICIB-S"
    const val SENDER_UNKNOWN = "VM-SOMEBK"

    const val DEBIT_UPI =
        "ICICI Bank Acct xx123 debited for Rs. 905.87 on 13-dec-26; VenFoo Inc. credited. UPI:123657492324."

    const val CREDIT_CARD_SPEND =
        "INR 2,499.00 spent using ICICI Bank Card XX5678 on 26-Aug-26 on AMAZON. " +
            "Avl Limit: INR 1,45,000.00. If not you, call 1800 2662."

    const val CREDIT_IMPS_DOT_REF =
        "Dear Customer, Acct XX123 is credited with Rs 10,000.00 on 26-Aug-26 from JOHN DOE. " +
            "IMPS Ref. no. 418212345678 - ICICI Bank."

    const val PRE_DEBIT_EMANDATE =
        "Alert: Your ICICI Bank Card 5678 will be debited for Rs.649.00 on 28/08/26 towards NETFLIX E-Mandate."

    const val CREDIT_CARD_STATEMENT =
        "Statement for ICICI Bank Credit Card XX5678 is generated. " +
            "Total Due: Rs.14,250.00, Min Due: Rs.715.00. Due Date: 15-09-26."

    const val CREDIT_UPI =
        "ICICI Bank Acct xx123 credited with INR 2,500.00 on 14-Dec-2026 from Acme Corp. UPI:998877665544."

    const val AMOUNT_INDIAN_COMMAS =
        "ICICI Bank Acct xx456 debited for Rs. 1,25,000.50 on 13 Dec 2026 at CloudNine Store. UPI Ref No 554433221100."

    const val AMOUNT_INTEGER_RUPEE_SYMBOL =
        "ICICI Bank Card xx789 spent ₹500 on 13/12/2026 at Metro Fuel."

    const val AMOUNT_TRAILING_CURRENCY =
        "ICICI Bank Acct xx123 debited for 1,050.25 INR on 2026-12-13; GreenMart credited. IMPS Ref 776655443322."

    const val MISSING_ACCOUNT_SUFFIX =
        "Your ICICI Bank account has been debited for Rs. 320.00 on 13-12-2026 at CoffeeDay. UPI:111222333444."

    const val MISSING_REFERENCE =
        "ICICI Bank Acct xx123 debited for Rs. 450.00 on 13-dec-26 at BookShop."

    const val MISSING_REFERENCE_SECOND_DISTINCT =
        "ICICI Bank Acct xx123 debited for Rs. 450.00 on 13-dec-26 at BookShop."

    const val DISTINCT_SAME_AMOUNT_SECOND_REF =
        "ICICI Bank Acct xx123 debited for Rs. 905.87 on 13-dec-26; VenFoo Inc. credited. UPI:999888777666."

    const val FAILED_TXN =
        "ICICI Bank transaction of Rs. 1,200.00 on 13-dec-26 at ElectroHub has failed. UPI:445566778899."

    const val PENDING_TXN =
        "ICICI Bank Acct xx123 payment of Rs. 800.00 on 13-dec-26 to StreamBox is pending. UPI:121212121212."

    const val REFUND_TXN =
        "ICICI Bank Acct xx123 credited for Rs. 640.00 on 15-dec-26 towards refund from QuickShop. UPI:343434343434."

    const val REVERSAL_TXN =
        "Rs. 299.00 reversed and credited to ICICI Bank Acct xx123 on 15-dec-26. Ref No 787878787878."

    const val OTP_MSG =
        "123456 is your OTP for ICICI Bank NetBanking login. Do not share with anyone."

    const val PROMOTIONAL_MSG =
        "Exclusive offer from ICICI Bank! Pre-approved personal loan up to Rs. 5,00,000. Apply now!"

    const val BALANCE_ALERT_MSG =
        "ICICI Bank Acct xx123 Available Balance is Rs. 42,150.75 as on 13-dec-26."

    const val UNKNOWN_BANK_TRANSACTIONAL =
        "HDFC Bank Acct xx999 debited for Rs. 750.00 on 13-dec-26 at FreshMart. UPI:556677889900."

    const val MALFORMED_ICICI =
        "ICICI Bank alert: please verify your recent activity."

    const val MISSING_DATE_TXN =
        "ICICI Bank Acct xx123 debited for Rs. 199.00 at FastFood. UPI:667788990011."
}

class InMemoryMessageIntegrationStore(
    initialEnabled: Boolean = true,
    initialConsent: Boolean = true
) : MessageIntegrationStore {

    private val state = MutableStateFlow(
        MessageIntegrationPreferencesState(
            enabled = initialEnabled,
            consentGranted = initialConsent,
            pendingReviewCount = 0,
            lastStatus = null
        )
    )
    private val dedupeMap = mutableMapOf<String, TransactionId>()

    override fun observeState(): Flow<MessageIntegrationPreferencesState> = state

    override suspend fun currentState(): MessageIntegrationPreferencesState = state.value

    override suspend fun setEnabled(enabled: Boolean) {
        state.value = state.value.copy(enabled = enabled)
    }

    override suspend fun setConsentGranted(granted: Boolean) {
        state.value = state.value.copy(
            consentGranted = granted,
            enabled = if (granted) state.value.enabled else false
        )
    }

    override suspend fun findIngestedTransactionId(dedupeKey: String): TransactionId? {
        return dedupeMap[dedupeKey]
    }

    override suspend fun recordIngestedTransaction(dedupeKey: String, transactionId: TransactionId) {
        dedupeMap[dedupeKey] = transactionId
    }

    override suspend fun recordLastStatus(
        status: LastProcessingStatus,
        incrementReviewCount: Boolean
    ) {
        state.value = state.value.copy(
            lastStatus = status,
            pendingReviewCount = if (incrementReviewCount) {
                state.value.pendingReviewCount + 1
            } else {
                state.value.pendingReviewCount
            }
        )
    }

    override suspend fun clearReviewCount() {
        state.value = state.value.copy(pendingReviewCount = 0)
    }
}

fun incomingSms(
    body: String,
    sender: String = IciciSmsFixtures.SENDER_ICICI,
    receivedAt: Instant = Instant.parse("2026-12-13T10:15:30Z"),
    platformKey: String? = null
): IncomingMessage {
    return IncomingMessage(
        sender = sender,
        body = body,
        receivedAt = receivedAt,
        sourceType = MessageSourceType.ANDROID_SMS,
        platformKey = platformKey?.let(::MessagePlatformKey)
    )
}
