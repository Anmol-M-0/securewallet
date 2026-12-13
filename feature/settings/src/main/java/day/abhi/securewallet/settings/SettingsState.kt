package day.abhi.securewallet.settings

import day.abhi.securewallet.base.legacy.Theme

data class MessageIntegrationUiState(
    val enabled: Boolean,
    val consentGranted: Boolean,
    val manualImportAvailable: Boolean,
    val smsAutoReceiveStatus: String,
    val lastResultSummary: String?,
    val pendingReviewCount: Int
) {
    companion object {
        val DEFAULT = MessageIntegrationUiState(
            enabled = false,
            consentGranted = false,
            manualImportAvailable = true,
            smsAutoReceiveStatus = "Automatic SMS reading disabled (policy gated)",
            lastResultSummary = null,
            pendingReviewCount = 0
        )
    }
}

data class SettingsState(
    val currencyCode: String,
    val name: String,
    val currentTheme: Theme,
    val lockApp: Boolean,
    val showNotifications: Boolean,
    val hideCurrentBalance: Boolean,
    val hideIncome: Boolean,
    val treatTransfersAsIncomeExpense: Boolean,
    val startDateOfMonth: String,
    val progressState: Boolean,
    val languageOptionVisible: Boolean,
    val messageIntegration: MessageIntegrationUiState
)
