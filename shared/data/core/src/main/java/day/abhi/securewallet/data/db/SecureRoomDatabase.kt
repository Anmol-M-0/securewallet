package day.abhi.securewallet.data.db

import android.content.Context
import androidx.room.*
import androidx.room.migration.AutoMigrationSpec
import day.abhi.securewallet.data.db.dao.read.AccountDao
import day.abhi.securewallet.data.db.dao.read.BudgetDao
import day.abhi.securewallet.data.db.dao.read.CategoryDao
import day.abhi.securewallet.data.db.dao.read.ExchangeRatesDao
import day.abhi.securewallet.data.db.dao.read.LoanDao
import day.abhi.securewallet.data.db.dao.read.LoanRecordDao
import day.abhi.securewallet.data.db.dao.read.PlannedPaymentRuleDao
import day.abhi.securewallet.data.db.dao.read.SettingsDao
import day.abhi.securewallet.data.db.dao.read.TagDao
import day.abhi.securewallet.data.db.dao.read.TagAssociationDao
import day.abhi.securewallet.data.db.dao.read.TransactionDao
import day.abhi.securewallet.data.db.dao.read.UserDao
import day.abhi.securewallet.data.db.dao.write.WriteAccountDao
import day.abhi.securewallet.data.db.dao.write.WriteBudgetDao
import day.abhi.securewallet.data.db.dao.write.WriteCategoryDao
import day.abhi.securewallet.data.db.dao.write.WriteExchangeRatesDao
import day.abhi.securewallet.data.db.dao.write.WriteLoanDao
import day.abhi.securewallet.data.db.dao.write.WriteLoanRecordDao
import day.abhi.securewallet.data.db.dao.write.WritePlannedPaymentRuleDao
import day.abhi.securewallet.data.db.dao.write.WriteSettingsDao
import day.abhi.securewallet.data.db.dao.write.WriteTagDao
import day.abhi.securewallet.data.db.dao.write.WriteTagAssociationDao
import day.abhi.securewallet.data.db.dao.write.WriteTransactionDao
import day.abhi.securewallet.data.db.entity.AccountEntity
import day.abhi.securewallet.data.db.entity.BudgetEntity
import day.abhi.securewallet.data.db.entity.CategoryEntity
import day.abhi.securewallet.data.db.entity.ExchangeRateEntity
import day.abhi.securewallet.data.db.entity.LoanEntity
import day.abhi.securewallet.data.db.entity.LoanRecordEntity
import day.abhi.securewallet.data.db.entity.PlannedPaymentRuleEntity
import day.abhi.securewallet.data.db.entity.SettingsEntity
import day.abhi.securewallet.data.db.entity.TagEntity
import day.abhi.securewallet.data.db.entity.TagAssociationEntity
import day.abhi.securewallet.data.db.entity.TransactionEntity
import day.abhi.securewallet.data.db.entity.UserEntity
import day.abhi.securewallet.data.db.migration.Migration123to124_LoanIncludeDateTime
import day.abhi.securewallet.data.db.migration.Migration124to125_LoanEditDateTime
import day.abhi.securewallet.data.db.migration.Migration126to127_LoanRecordType
import day.abhi.securewallet.data.db.migration.Migration127to128_PaidForDateRecord
import day.abhi.securewallet.data.db.migration.Migration128to129_DeleteIsDeleted
import com.ivy.data.ledger.LedgerAccountEntity
import com.ivy.data.ledger.LedgerCounterpartyEntity
import com.ivy.data.ledger.LedgerDao
import com.ivy.data.ledger.LedgerJournalEntryEntity
import com.ivy.data.ledger.LedgerJournalLineEntity
import day.abhi.securewallet.data.db.migration.Migration129to130_LoanIncludeNote
import day.abhi.securewallet.data.db.migration.Migration130to131_DoubleEntryLedger
import day.abhi.securewallet.domain.db.RoomTypeConverters
import day.abhi.securewallet.domain.db.migration.Migration105to106_TrnRecurringRules
import day.abhi.securewallet.domain.db.migration.Migration106to107_Wishlist
import day.abhi.securewallet.domain.db.migration.Migration107to108_Sync
import day.abhi.securewallet.domain.db.migration.Migration108to109_Users
import day.abhi.securewallet.domain.db.migration.Migration109to110_PlannedPayments
import day.abhi.securewallet.domain.db.migration.Migration110to111_PlannedPaymentRule
import day.abhi.securewallet.domain.db.migration.Migration111to112_User_testUser
import day.abhi.securewallet.domain.db.migration.Migration112to113_ExchangeRates
import day.abhi.securewallet.domain.db.migration.Migration113to114_Multi_Currency
import day.abhi.securewallet.domain.db.migration.Migration114to115_Category_Account_Icons
import day.abhi.securewallet.domain.db.migration.Migration115to116_Account_Include_In_Balance
import day.abhi.securewallet.domain.db.migration.Migration116to117_SalteEdgeIntgration
import day.abhi.securewallet.domain.db.migration.Migration117to118_Budgets
import day.abhi.securewallet.domain.db.migration.Migration118to119_Loans
import day.abhi.securewallet.domain.db.migration.Migration119to120_LoanTransactions
import day.abhi.securewallet.domain.db.migration.Migration120to121_DropWishlistItem
import day.abhi.securewallet.domain.db.migration.Migration122to123_ExchangeRates
import day.abhi.securewallet.domain.db.migration.Migration125to126_Tags

@Database(
    entities = [
        AccountEntity::class, TransactionEntity::class, CategoryEntity::class,
        SettingsEntity::class, PlannedPaymentRuleEntity::class,
        UserEntity::class, ExchangeRateEntity::class, BudgetEntity::class,
        LoanEntity::class, LoanRecordEntity::class, TagEntity::class, TagAssociationEntity::class,
        LedgerAccountEntity::class, LedgerCounterpartyEntity::class,
        LedgerJournalEntryEntity::class, LedgerJournalLineEntity::class
    ],
    autoMigrations = [
        AutoMigration(
            from = 121,
            to = 122,
            spec = SecureRoomDatabase.DeleteSEMigration::class
        )
    ],
    version = 131,
    exportSchema = true
)
@TypeConverters(RoomTypeConverters::class)
abstract class SecureRoomDatabase : RoomDatabase() {
    abstract val accountDao: AccountDao
    abstract val transactionDao: TransactionDao
    abstract val categoryDao: CategoryDao
    abstract val budgetDao: BudgetDao
    abstract val plannedPaymentRuleDao: PlannedPaymentRuleDao
    abstract val settingsDao: SettingsDao
    abstract val userDao: UserDao
    abstract val exchangeRatesDao: ExchangeRatesDao
    abstract val loanDao: LoanDao
    abstract val loanRecordDao: LoanRecordDao
    abstract val tagDao: TagDao
    abstract val tagAssociationDao: TagAssociationDao
    abstract val ledgerDao: LedgerDao

    abstract val writeAccountDao: WriteAccountDao
    abstract val writeTransactionDao: WriteTransactionDao
    abstract val writeCategoryDao: WriteCategoryDao
    abstract val writeBudgetDao: WriteBudgetDao
    abstract val writePlannedPaymentRuleDao: WritePlannedPaymentRuleDao
    abstract val writeSettingsDao: WriteSettingsDao
    abstract val writeExchangeRatesDao: WriteExchangeRatesDao
    abstract val writeLoanDao: WriteLoanDao
    abstract val writeLoanRecordDao: WriteLoanRecordDao
    abstract val writeTagDao: WriteTagDao
    abstract val writeTagAssociationDao: WriteTagAssociationDao

    companion object {
        const val DB_NAME = "ivywallet.db"

        fun migrations() = arrayOf(
            Migration105to106_TrnRecurringRules(),
            Migration106to107_Wishlist(),
            Migration107to108_Sync(),
            Migration108to109_Users(),
            Migration109to110_PlannedPayments(),
            Migration110to111_PlannedPaymentRule(),
            Migration111to112_User_testUser(),
            Migration112to113_ExchangeRates(),
            Migration113to114_Multi_Currency(),
            Migration114to115_Category_Account_Icons(),
            Migration115to116_Account_Include_In_Balance(),
            Migration116to117_SalteEdgeIntgration(),
            Migration117to118_Budgets(),
            Migration118to119_Loans(),
            Migration119to120_LoanTransactions(),
            Migration120to121_DropWishlistItem(),
            Migration122to123_ExchangeRates(),
            Migration123to124_LoanIncludeDateTime(),
            Migration124to125_LoanEditDateTime(),
            Migration125to126_Tags(),
            Migration126to127_LoanRecordType(),
            Migration127to128_PaidForDateRecord(),
            Migration128to129_DeleteIsDeleted(),
            Migration129to130_LoanIncludeNote(),
            Migration130to131_DoubleEntryLedger()
        )

        @Suppress("SpreadOperator")
        fun create(applicationContext: Context): SecureRoomDatabase {
            return Room
                .databaseBuilder(
                    applicationContext,
                    SecureRoomDatabase::class.java,
                    DB_NAME
                )
                .addMigrations(*migrations())
                .build()
        }
    }

    @DeleteColumn(tableName = "accounts", columnName = "seAccountId")
    @DeleteColumn(tableName = "transactions", columnName = "seTransactionId")
    @DeleteColumn(tableName = "transactions", columnName = "seAutoCategoryId")
    @DeleteColumn(tableName = "categories", columnName = "seCategoryName")
    class DeleteSEMigration : AutoMigrationSpec
}
