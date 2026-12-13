package day.abhi.securewallet.data.backup

import androidx.annotation.Keep
import day.abhi.securewallet.data.db.entity.AccountEntity
import day.abhi.securewallet.data.db.entity.BudgetEntity
import day.abhi.securewallet.data.db.entity.CategoryEntity
import day.abhi.securewallet.data.db.entity.LoanEntity
import day.abhi.securewallet.data.db.entity.LoanRecordEntity
import day.abhi.securewallet.data.db.entity.PlannedPaymentRuleEntity
import day.abhi.securewallet.data.db.entity.SettingsEntity
import day.abhi.securewallet.data.db.entity.TagAssociationEntity
import day.abhi.securewallet.data.db.entity.TagEntity
import day.abhi.securewallet.data.db.entity.TransactionEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Keep
@Serializable
@Suppress("DataClassDefaultValues")
data class SecureWalletCompleteData(
    @SerialName("accounts")
    val accounts: List<AccountEntity> = emptyList(),
    @SerialName("budgets")
    val budgets: List<BudgetEntity> = emptyList(),
    @SerialName("categories")
    val categories: List<CategoryEntity> = emptyList(),
    @SerialName("loanRecords")
    val loanRecords: List<LoanRecordEntity> = emptyList(),
    @SerialName("loans")
    val loans: List<LoanEntity> = emptyList(),
    @SerialName("plannedPaymentRules")
    val plannedPaymentRules: List<PlannedPaymentRuleEntity> = emptyList(),
    @SerialName("settings")
    val settings: List<SettingsEntity> = emptyList(),
    @SerialName("transactions")
    val transactions: List<TransactionEntity> = emptyList(),
    @SerialName("sharedPrefs")
    val sharedPrefs: HashMap<String, String> = HashMap(),
    @SerialName("tags")
    val tags: List<TagEntity> = emptyList(),
    @SerialName("tagAssociations")
    val tagAssociations: List<TagAssociationEntity> = emptyList()
)
