package day.abhi.securewallet.integration.message

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import day.abhi.securewallet.data.datastore.dataStore
import day.abhi.securewallet.data.model.TransactionId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class ProcessingOutcomeCode {
    INGESTED,
    DUPLICATE,
    NON_COMPLETED,
    NEEDS_REVIEW,
    IGNORED,
    VALIDATION_FAILED
}

data class LastProcessingStatus(
    val outcome: ProcessingOutcomeCode,
    val bank: BankCode,
    val timestamp: Instant,
    val detailCode: String
)

data class MessageIntegrationPreferencesState(
    val enabled: Boolean,
    val consentGranted: Boolean,
    val pendingReviewCount: Int,
    val lastStatus: LastProcessingStatus?
)

interface MessageIntegrationStore {
    fun observeState(): Flow<MessageIntegrationPreferencesState>
    suspend fun currentState(): MessageIntegrationPreferencesState
    suspend fun setEnabled(enabled: Boolean)
    suspend fun setConsentGranted(granted: Boolean)
    suspend fun findIngestedTransactionId(dedupeKey: String): TransactionId?
    suspend fun recordIngestedTransaction(dedupeKey: String, transactionId: TransactionId)
    suspend fun recordLastStatus(status: LastProcessingStatus, incrementReviewCount: Boolean)
    suspend fun clearReviewCount()
}

@Singleton
class DataStoreMessageIntegrationStore @Inject constructor(
    @ApplicationContext private val context: Context
) : MessageIntegrationStore {

    override fun observeState(): Flow<MessageIntegrationPreferencesState> {
        return context.dataStore.data.map { prefs -> prefs.toIntegrationState() }
    }

    override suspend fun currentState(): MessageIntegrationPreferencesState {
        return observeState().first()
    }

    override suspend fun setEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLED] = enabled
        }
    }

    override suspend fun setConsentGranted(granted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CONSENT_GRANTED] = granted
            if (!granted) {
                prefs[KEY_ENABLED] = false
            }
        }
    }

    override suspend fun findIngestedTransactionId(dedupeKey: String): TransactionId? {
        val entries = context.dataStore.data.first()[KEY_DEDUPE_RECORDS].orEmpty()
        val prefix = "$dedupeKey$RECORD_SEPARATOR"
        val match = entries.firstOrNull { entry -> entry.startsWith(prefix) } ?: return null
        val uuidString = match.removePrefix(prefix)
        return runCatching { TransactionId(UUID.fromString(uuidString)) }.getOrNull()
    }

    override suspend fun recordIngestedTransaction(dedupeKey: String, transactionId: TransactionId) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_DEDUPE_RECORDS].orEmpty()
            val prefix = "$dedupeKey$RECORD_SEPARATOR"
            val updated = current
                .filterNot { entry -> entry.startsWith(prefix) }
                .plus("$prefix${transactionId.value}")
                .takeLast(MAX_STORED_DEDUPE_KEYS)
                .toSet()
            prefs[KEY_DEDUPE_RECORDS] = updated
        }
    }

    override suspend fun recordLastStatus(
        status: LastProcessingStatus,
        incrementReviewCount: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_OUTCOME] = status.outcome.name
            prefs[KEY_LAST_BANK] = status.bank.name
            prefs[KEY_LAST_TIMESTAMP_MS] = status.timestamp.toEpochMilli()
            prefs[KEY_LAST_DETAIL] = status.detailCode
            if (incrementReviewCount) {
                val currentCount = prefs[KEY_REVIEW_COUNT] ?: 0
                prefs[KEY_REVIEW_COUNT] = currentCount + 1
            }
        }
    }

    override suspend fun clearReviewCount() {
        context.dataStore.edit { prefs ->
            prefs[KEY_REVIEW_COUNT] = 0
        }
    }

    private fun Preferences.toIntegrationState(): MessageIntegrationPreferencesState {
        val outcomeName = this[KEY_LAST_OUTCOME]
        val outcome = outcomeName?.let { name ->
            runCatching { ProcessingOutcomeCode.valueOf(name) }.getOrNull()
        }
        val bank = this[KEY_LAST_BANK]?.let { name ->
            runCatching { BankCode.valueOf(name) }.getOrNull()
        } ?: BankCode.UNKNOWN
        val timestampMs = this[KEY_LAST_TIMESTAMP_MS]
        val lastStatus = if (outcome != null && timestampMs != null) {
            LastProcessingStatus(
                outcome = outcome,
                bank = bank,
                timestamp = Instant.ofEpochMilli(timestampMs),
                detailCode = this[KEY_LAST_DETAIL].orEmpty()
            )
        } else {
            null
        }
        return MessageIntegrationPreferencesState(
            enabled = this[KEY_ENABLED] ?: false,
            consentGranted = this[KEY_CONSENT_GRANTED] ?: false,
            pendingReviewCount = this[KEY_REVIEW_COUNT] ?: 0,
            lastStatus = lastStatus
        )
    }

    private companion object {
        const val RECORD_SEPARATOR = ":"
        const val MAX_STORED_DEDUPE_KEYS = 500

        val KEY_ENABLED = booleanPreferencesKey("msg_integration_enabled")
        val KEY_CONSENT_GRANTED = booleanPreferencesKey("msg_integration_consent_granted")
        val KEY_REVIEW_COUNT = intPreferencesKey("msg_integration_review_count")
        val KEY_LAST_OUTCOME = stringPreferencesKey("msg_integration_last_outcome")
        val KEY_LAST_BANK = stringPreferencesKey("msg_integration_last_bank")
        val KEY_LAST_TIMESTAMP_MS = longPreferencesKey("msg_integration_last_ts_ms")
        val KEY_LAST_DETAIL = stringPreferencesKey("msg_integration_last_detail")
        val KEY_DEDUPE_RECORDS = stringSetPreferencesKey("msg_integration_dedupe_records")
    }
}
