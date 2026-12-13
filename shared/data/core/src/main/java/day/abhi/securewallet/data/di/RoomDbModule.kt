package day.abhi.securewallet.data.di

import android.content.Context
import com.ivy.data.ledger.LedgerDao
import day.abhi.securewallet.data.db.SecureRoomDatabase
import day.abhi.securewallet.data.db.dao.read.AccountDao
import day.abhi.securewallet.data.db.dao.read.BudgetDao
import day.abhi.securewallet.data.db.dao.read.CategoryDao
import day.abhi.securewallet.data.db.dao.read.ExchangeRatesDao
import day.abhi.securewallet.data.db.dao.read.LoanDao
import day.abhi.securewallet.data.db.dao.read.LoanRecordDao
import day.abhi.securewallet.data.db.dao.read.PlannedPaymentRuleDao
import day.abhi.securewallet.data.db.dao.read.SettingsDao
import day.abhi.securewallet.data.db.dao.read.TagAssociationDao
import day.abhi.securewallet.data.db.dao.read.TagDao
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
import day.abhi.securewallet.data.db.dao.write.WriteTagAssociationDao
import day.abhi.securewallet.data.db.dao.write.WriteTagDao
import day.abhi.securewallet.data.db.dao.write.WriteTransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RoomDbModule {

    @Provides
    @Singleton
    fun provideSecureRoomDatabase(
        @ApplicationContext appContext: Context,
    ): SecureRoomDatabase {
        return SecureRoomDatabase.create(
            applicationContext = appContext,
        )
    }

    @Provides
    fun provideUserDao(db: SecureRoomDatabase): UserDao {
        return db.userDao
    }

    @Provides
    fun provideAccountDao(db: SecureRoomDatabase): AccountDao {
        return db.accountDao
    }

    @Provides
    fun provideTransactionDao(db: SecureRoomDatabase): TransactionDao {
        return db.transactionDao
    }

    @Provides
    fun provideCategoryDao(db: SecureRoomDatabase): CategoryDao {
        return db.categoryDao
    }

    @Provides
    fun provideBudgetDao(db: SecureRoomDatabase): BudgetDao {
        return db.budgetDao
    }

    @Provides
    fun provideSettingsDao(db: SecureRoomDatabase): SettingsDao {
        return db.settingsDao
    }

    @Provides
    fun provideLoanDao(db: SecureRoomDatabase): LoanDao {
        return db.loanDao
    }

    @Provides
    fun provideLoanRecordDao(db: SecureRoomDatabase): LoanRecordDao {
        return db.loanRecordDao
    }

    @Provides
    fun providePlannedPaymentRuleDao(db: SecureRoomDatabase): PlannedPaymentRuleDao {
        return db.plannedPaymentRuleDao
    }

    @Provides
    fun provideTagDao(db: SecureRoomDatabase): TagDao {
        return db.tagDao
    }

    @Provides
    fun provideTagAssociationDao(db: SecureRoomDatabase): TagAssociationDao {
        return db.tagAssociationDao
    }

    @Provides
    fun provideExchangeRatesDao(
        roomDatabase: SecureRoomDatabase
    ): ExchangeRatesDao {
        return roomDatabase.exchangeRatesDao
    }

    @Provides
    fun provideWriteAccountDao(db: SecureRoomDatabase): WriteAccountDao {
        return db.writeAccountDao
    }

    @Provides
    fun provideWriteTransactionDao(db: SecureRoomDatabase): WriteTransactionDao {
        return db.writeTransactionDao
    }

    @Provides
    fun provideWriteCategoryDao(db: SecureRoomDatabase): WriteCategoryDao {
        return db.writeCategoryDao
    }

    @Provides
    fun provideWriteBudgetDao(db: SecureRoomDatabase): WriteBudgetDao {
        return db.writeBudgetDao
    }

    @Provides
    fun provideWriteSettingsDao(db: SecureRoomDatabase): WriteSettingsDao {
        return db.writeSettingsDao
    }

    @Provides
    fun provideWriteLoanDao(db: SecureRoomDatabase): WriteLoanDao {
        return db.writeLoanDao
    }

    @Provides
    fun provideWriteLoanRecordDao(db: SecureRoomDatabase): WriteLoanRecordDao {
        return db.writeLoanRecordDao
    }

    @Provides
    fun provideWritePlannedPaymentRuleDao(db: SecureRoomDatabase): WritePlannedPaymentRuleDao {
        return db.writePlannedPaymentRuleDao
    }

    @Provides
    fun provideWriteExchangeRatesDao(db: SecureRoomDatabase): WriteExchangeRatesDao {
        return db.writeExchangeRatesDao
    }

    @Provides
    fun provideWriteTagDao(db: SecureRoomDatabase): WriteTagDao {
        return db.writeTagDao
    }

    @Provides
    fun provideWriteTagAssociationDao(db: SecureRoomDatabase): WriteTagAssociationDao {
        return db.writeTagAssociationDao
    }

    @Provides
    fun provideLedgerDao(db: SecureRoomDatabase): LedgerDao {
        return db.ledgerDao
    }
}
