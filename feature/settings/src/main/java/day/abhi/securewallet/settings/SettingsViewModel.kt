package day.abhi.securewallet.settings

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import day.abhi.securewallet.base.Toaster
import day.abhi.securewallet.base.legacy.SharedPrefs
import day.abhi.securewallet.base.legacy.Theme
import day.abhi.securewallet.base.legacy.refreshWidget
import day.abhi.securewallet.data.backup.BackupDataUseCase
import day.abhi.securewallet.data.db.dao.read.SettingsDao
import day.abhi.securewallet.data.db.dao.write.WriteSettingsDao
import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.domain.RootScreen
import day.abhi.securewallet.domain.usecase.csv.ExportCsvUseCase
import day.abhi.securewallet.domain.usecase.exchange.SyncExchangeRatesUseCase
import day.abhi.securewallet.frp.monad.Res
import day.abhi.securewallet.integration.message.LastProcessingStatus
import day.abhi.securewallet.integration.message.ManualMessageImportSource
import day.abhi.securewallet.integration.message.MessageIntegrationPreferencesState
import day.abhi.securewallet.integration.message.MessageIntegrationStore
import day.abhi.securewallet.integration.message.MessageProcessingResult
import day.abhi.securewallet.integration.message.MessageSourceAvailability
import day.abhi.securewallet.integration.message.ProcessingOutcomeCode
import day.abhi.securewallet.integration.message.SmsReceiverPort
import day.abhi.securewallet.legacy.LogoutLogic
import day.abhi.securewallet.legacy.SecureWalletCtx
import day.abhi.securewallet.legacy.domain.action.settings.UpdateSettingsAct
import day.abhi.securewallet.legacy.utils.getISOFormattedDateTime
import day.abhi.securewallet.legacy.utils.ioThread
import day.abhi.securewallet.legacy.utils.timeNowUTC
import day.abhi.securewallet.legacy.utils.uiThread
import day.abhi.securewallet.ui.ComposeViewModel
import day.abhi.securewallet.wallet.domain.action.global.StartDayOfMonthAct
import day.abhi.securewallet.wallet.domain.action.global.UpdateStartDayOfMonthAct
import day.abhi.securewallet.wallet.domain.action.settings.SettingsAct
import day.abhi.securewallet.widget.balance.WalletBalanceWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@Stable
@SuppressLint("StaticFieldLeak")
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val ivyContext: SecureWalletCtx,
    private val logoutLogic: LogoutLogic,
    private val sharedPrefs: SharedPrefs,
    private val backupDataUseCase: BackupDataUseCase,
    private val startDayOfMonthAct: StartDayOfMonthAct,
    private val updateStartDayOfMonthAct: UpdateStartDayOfMonthAct,
    private val syncExchangeRatesUseCase: SyncExchangeRatesUseCase,
    private val settingsAct: SettingsAct,
    private val updateSettingsAct: UpdateSettingsAct,
    private val settingsWriter: WriteSettingsDao,
    private val exportCsvUseCase: ExportCsvUseCase,
    private val messageIntegrationStore: MessageIntegrationStore,
    private val manualMessageImportSource: ManualMessageImportSource,
    private val smsReceiverPort: SmsReceiverPort,
    private val toaster: Toaster,
    @ApplicationContext private val context: Context
) : ComposeViewModel<SettingsState, SettingsEvent>() {

    private val currencyCode = mutableStateOf("")
    private val name = mutableStateOf("")
    private val currentTheme = mutableStateOf<Theme>(Theme.AUTO)
    private val lockApp = mutableStateOf(false)
    private val showNotifications = mutableStateOf(true)
    private val hideCurrentBalance = mutableStateOf(false)
    private val hideIncome = mutableStateOf(false)
    private val treatTransfersAsIncomeExpense = mutableStateOf(false)
    private val startDateOfMonth = mutableIntStateOf(1)
    private val progressState = mutableStateOf(false)

    @Composable
    override fun uiState(): SettingsState {
        LaunchedEffect(Unit) {
            onStart()
        }

        return SettingsState(
            currencyCode = getCurrencyCode(),
            name = getName(),
            currentTheme = getCurrentTheme(),
            lockApp = getLockApp(),
            showNotifications = getShowNotifications(),
            hideCurrentBalance = getHideCurrentBalance(),
            treatTransfersAsIncomeExpense = getTreatTransfersAsIncomeExpense(),
            startDateOfMonth = getStartDateOfMonth(),
            progressState = getProgressState(),
            hideIncome = getHideIncome(),
            languageOptionVisible = isLanguageOptionVisible(),
            messageIntegration = getMessageIntegrationUiState()
        )
    }

    @Composable
    private fun getMessageIntegrationUiState(): MessageIntegrationUiState {
        val prefState = messageIntegrationStore.observeState()
            .collectAsState(
                initial = MessageIntegrationPreferencesState(
                    enabled = false,
                    consentGranted = false,
                    pendingReviewCount = 0,
                    lastStatus = null
                )
            )
            .value
        val smsStatus = when (val availability = smsReceiverPort.availability()) {
            MessageSourceAvailability.Available -> "Automatic SMS reading available"
            is MessageSourceAvailability.PolicyDeferred -> availability.reason
        }
        return MessageIntegrationUiState(
            enabled = prefState.enabled,
            consentGranted = prefState.consentGranted,
            manualImportAvailable =
            manualMessageImportSource.availability() is MessageSourceAvailability.Available,
            smsAutoReceiveStatus = smsStatus,
            lastResultSummary = prefState.lastStatus?.let(::formatLastStatus),
            pendingReviewCount = prefState.pendingReviewCount
        )
    }

    private fun formatLastStatus(status: LastProcessingStatus): String {
        val label = when (status.outcome) {
            ProcessingOutcomeCode.INGESTED -> "Imported (${status.bank.name})"
            ProcessingOutcomeCode.DUPLICATE -> "Duplicate skipped (${status.bank.name})"
            ProcessingOutcomeCode.NON_COMPLETED -> "Not settled: ${status.detailCode}"
            ProcessingOutcomeCode.NEEDS_REVIEW -> "Needs review: ${status.detailCode}"
            ProcessingOutcomeCode.IGNORED -> "Ignored: ${status.detailCode}"
            ProcessingOutcomeCode.VALIDATION_FAILED -> "Validation failed"
        }
        return label
    }

    private suspend fun onStart() {
        initializeCurrency()
        initializeName()
        initializeCurrentTheme()
        initializeLockApp()
        initializeShowNotifications()
        initializeHideCurrentBalance()
        initializeHideIncome()
        initializeTransfersAsIncomeExpense()
        initializeStartDateOfMonth()
    }

    private suspend fun initializeCurrency() {
        val settings = ioThread {
            settingsDao.findFirst()
        }

        currencyCode.value = settings.currency
    }

    private suspend fun initializeName() {
        val settings = ioThread {
            settingsDao.findFirst()
        }

        name.value = settings.name
    }

    private suspend fun initializeCurrentTheme() {
        currentTheme.value = settingsAct(Unit).theme
    }

    private fun initializeLockApp() {
        lockApp.value = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false)
    }

    private fun initializeShowNotifications() {
        showNotifications.value = sharedPrefs.getBoolean(
            SharedPrefs.SHOW_NOTIFICATIONS, true
        )
    }

    private fun initializeHideCurrentBalance() {
        hideCurrentBalance.value =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false)
    }

    private fun initializeHideIncome() {
        hideIncome.value =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_INCOME, false)
    }

    private fun initializeTransfersAsIncomeExpense() {
        treatTransfersAsIncomeExpense.value =
            sharedPrefs.getBoolean(SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE, false)
    }

    private suspend fun initializeStartDateOfMonth() {
        startDateOfMonth.intValue = startDayOfMonthAct(Unit)
    }

    @Composable
    private fun getCurrencyCode(): String {
        return currencyCode.value
    }

    @Composable
    private fun getName(): String {
        return name.value
    }

    @Composable
    private fun getCurrentTheme(): Theme {
        return currentTheme.value
    }

    @Composable
    private fun getLockApp(): Boolean {
        return lockApp.value
    }

    @Composable
    private fun getShowNotifications(): Boolean {
        return showNotifications.value
    }

    @Composable
    private fun getHideCurrentBalance(): Boolean {
        return hideCurrentBalance.value
    }

    @Composable
    private fun getHideIncome(): Boolean {
        return hideIncome.value
    }

    @Composable
    private fun getTreatTransfersAsIncomeExpense(): Boolean {
        return treatTransfersAsIncomeExpense.value
    }

    @Composable
    private fun getStartDateOfMonth(): String {
        return startDateOfMonth.intValue.toString()
    }

    @Composable
    private fun getProgressState(): Boolean {
        return progressState.value
    }

    private fun isLanguageOptionVisible(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetCurrency -> setCurrency(event.newCurrency)
            is SettingsEvent.SetName -> setName(event.newName)
            is SettingsEvent.ExportToCsv -> exportToCSV(event.rootScreen)
            is SettingsEvent.BackupData -> exportToZip(event.rootScreen)
            SettingsEvent.SwitchTheme -> switchTheme()
            is SettingsEvent.SetLockApp -> setLockApp(event.lockApp)
            is SettingsEvent.SetShowNotifications -> setShowNotifications(event.showNotifications)
            is SettingsEvent.SetHideCurrentBalance -> setHideCurrentBalance(
                event.hideCurrentBalance
            )

            is SettingsEvent.SetHideIncome -> setHideIncome(
                event.hideIncome
            )

            is SettingsEvent.SetTransfersAsIncomeExpense -> setTransfersAsIncomeExpense(
                event.treatTransfersAsIncomeExpense
            )

            is SettingsEvent.SetStartDateOfMonth -> setStartDateOfMonth(event.startDate)

            SettingsEvent.DeleteCloudUserData -> deleteCloudUserData()
            SettingsEvent.DeleteAllUserData -> deleteAllUserData()
            SettingsEvent.SwitchLanguage -> switchLanguage()
            is SettingsEvent.SetMessageIntegrationEnabled ->
                setMessageIntegrationEnabled(event.enabled)

            SettingsEvent.GrantMessageIntegrationConsentAndEnable ->
                grantMessageIntegrationConsentAndEnable()

            is SettingsEvent.ImportBankMessage ->
                importBankMessage(event.sender, event.body)
        }
    }

    private fun setCurrency(newCurrency: String) {
        currencyCode.value = newCurrency

        viewModelScope.launch {
            ioThread {
                settingsWriter.save(
                    settingsDao.findFirst().copy(
                        currency = newCurrency
                    )
                )
                AssetCode.from(newCurrency).onRight {
                    syncExchangeRatesUseCase.sync(it)
                }
            }
        }
    }

    private fun setName(newName: String) {
        name.value = newName

        viewModelScope.launch {
            ioThread {
                settingsWriter.save(
                    settingsDao.findFirst().copy(
                        name = newName
                    )
                )
            }
        }
    }

    private fun exportToCSV(rootScreen: RootScreen) {
        ivyContext.createNewFile(
            "SecureWalletExport_${
                timeNowUTC().getISOFormattedDateTime()
            }.csv"
        ) { fileUri ->
            viewModelScope.launch {
                exportCsvUseCase.exportToFile(
                    outputFile = fileUri
                )

                rootScreen.shareCSVFile(
                    fileUri = fileUri
                )
            }
        }
    }

    private fun exportToZip(rootScreen: RootScreen) {
        ivyContext.createNewFile(
            "SecureWalletBackup_${
                timeNowUTC().getISOFormattedDateTime()
            }.zip"
        ) { fileUri ->
            viewModelScope.launch(Dispatchers.IO) {
                progressState.value = true
                backupDataUseCase.exportToFile(zipFileUri = fileUri)
                progressState.value = false

                sharedPrefs.putBoolean(SharedPrefs.DATA_BACKUP_COMPLETED, true)
                ivyContext.dataBackupCompleted = true

                uiThread {
                    rootScreen.shareZipFile(
                        fileUri = fileUri
                    )
                }
            }
        }
    }

    private fun switchTheme() {
        viewModelScope.launch {
            settingsAct.getSettingsWithNextTheme().run {
                updateSettingsAct(this)
                ivyContext.switchTheme(this.theme)
                currentTheme.value = this.theme
            }
        }
    }

    private fun setLockApp(lock: Boolean) {
        lockApp.value = lock

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.APP_LOCK_ENABLED, lock)
            refreshWidget(WalletBalanceWidgetReceiver::class.java)
        }
    }

    private fun setShowNotifications(notificationsShow: Boolean) {
        showNotifications.value = notificationsShow

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.SHOW_NOTIFICATIONS, notificationsShow)
        }
    }

    private fun setHideCurrentBalance(hideBalance: Boolean) {
        hideCurrentBalance.value = hideBalance

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, hideBalance)
        }
    }

    private fun setHideIncome(isHideIncome: Boolean) {
        hideIncome.value = isHideIncome

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.HIDE_INCOME, isHideIncome)
        }
    }

    private fun setTransfersAsIncomeExpense(setTransfersAsIncomeExpense: Boolean) {
        treatTransfersAsIncomeExpense.value = setTransfersAsIncomeExpense

        viewModelScope.launch {
            sharedPrefs.putBoolean(
                SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE,
                treatTransfersAsIncomeExpense.value
            )
        }
    }

    private fun setStartDateOfMonth(startDate: Int) {
        viewModelScope.launch {
            when (val res = updateStartDayOfMonthAct(startDate)) {
                is Res.Err -> {}
                is Res.Ok -> {
                    startDateOfMonth.intValue = res.data
                }
            }
        }
    }

    private fun deleteCloudUserData() {
        viewModelScope.launch {
            cloudLogout()
        }
    }

    private fun cloudLogout() {
        viewModelScope.launch {
            logoutLogic.cloudLogout()
        }
    }

    private fun deleteAllUserData() {
        viewModelScope.launch {
            logout()
        }
    }

    private fun logout() {
        viewModelScope.launch {
            logoutLogic.logout()
        }
    }

    private fun switchLanguage() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.data = Uri.fromParts("package", context.packageName, null)
            context.applicationContext.startActivity(intent)
        }
    }

    private fun setMessageIntegrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            messageIntegrationStore.setEnabled(enabled)
        }
    }

    private fun grantMessageIntegrationConsentAndEnable() {
        viewModelScope.launch {
            messageIntegrationStore.setConsentGranted(true)
            messageIntegrationStore.setEnabled(true)
        }
    }

    private fun importBankMessage(sender: String, body: String) {
        viewModelScope.launch {
            val result = manualMessageImportSource.importMessage(sender = sender, body = body)
            val feedback = when (result) {
                is MessageProcessingResult.Ingested -> {
                    refreshWidget(WalletBalanceWidgetReceiver::class.java)
                    "Imported ${result.parsed.bank} transaction"
                }

                is MessageProcessingResult.Duplicate -> "Duplicate message skipped"
                is MessageProcessingResult.NonCompleted ->
                    "Skipped ${result.status.name.lowercase()} transaction"

                is MessageProcessingResult.NeedsReview ->
                    "Message flagged for review (${result.reason.name})"

                is MessageProcessingResult.Ignored ->
                    "Message ignored (${result.reason.name})"

                is MessageProcessingResult.ValidationFailed ->
                    "Message validation failed"
            }
            toaster.show(feedback)
        }
    }
}
