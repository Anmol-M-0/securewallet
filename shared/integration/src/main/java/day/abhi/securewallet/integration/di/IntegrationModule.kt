package day.abhi.securewallet.integration.di

import com.ivy.data.ledger.LedgerDao
import com.ivy.domain.ledger.LedgerPostingService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoSet
import day.abhi.securewallet.data.db.SecureRoomDatabase
import day.abhi.securewallet.integration.TransactionIngestionGateway
import day.abhi.securewallet.integration.message.BankDetector
import day.abhi.securewallet.integration.message.BankMessageParser
import day.abhi.securewallet.integration.message.BankProfiles
import day.abhi.securewallet.integration.message.DataStoreMessageIntegrationStore
import day.abhi.securewallet.integration.message.DefaultBankDetector
import day.abhi.securewallet.integration.message.DefaultTransactionDeduplicator
import day.abhi.securewallet.integration.message.DefaultTransactionNormalizer
import day.abhi.securewallet.integration.message.DefaultTransactionValidator
import day.abhi.securewallet.integration.message.DoubleEntryLedgerBridge
import day.abhi.securewallet.integration.message.FallbackMessageInterpreter
import day.abhi.securewallet.integration.message.IciciBankSmsParser
import day.abhi.securewallet.integration.message.MessageIntegrationStore
import day.abhi.securewallet.integration.message.NoOpFallbackMessageInterpreter
import day.abhi.securewallet.integration.message.PolicyDeferredSmsReceiverPort
import day.abhi.securewallet.integration.message.ProfileBankSmsParser
import day.abhi.securewallet.integration.message.RepositoryTransactionIngestionGateway
import day.abhi.securewallet.integration.message.RoomDoubleEntryLedgerBridge
import day.abhi.securewallet.integration.message.SmsReceiverPort
import day.abhi.securewallet.integration.message.TransactionDeduplicator
import day.abhi.securewallet.integration.message.TransactionNormalizer
import day.abhi.securewallet.integration.message.TransactionValidator

@Module
@InstallIn(SingletonComponent::class)
interface IntegrationModule {

    @Binds
    fun bindBankDetector(impl: DefaultBankDetector): BankDetector

    @Binds
    @IntoSet
    fun bindIciciBankSmsParser(impl: IciciBankSmsParser): BankMessageParser

    @Binds
    fun bindFallbackMessageInterpreter(
        impl: NoOpFallbackMessageInterpreter
    ): FallbackMessageInterpreter

    @Binds
    fun bindTransactionValidator(impl: DefaultTransactionValidator): TransactionValidator

    @Binds
    fun bindTransactionDeduplicator(
        impl: DefaultTransactionDeduplicator
    ): TransactionDeduplicator

    @Binds
    fun bindTransactionNormalizer(impl: DefaultTransactionNormalizer): TransactionNormalizer

    @Binds
    fun bindTransactionIngestionGateway(
        impl: RepositoryTransactionIngestionGateway
    ): TransactionIngestionGateway

    @Binds
    fun bindMessageIntegrationStore(
        impl: DataStoreMessageIntegrationStore
    ): MessageIntegrationStore

    @Binds
    fun bindSmsReceiverPort(impl: PolicyDeferredSmsReceiverPort): SmsReceiverPort

    @Binds
    fun bindDoubleEntryLedgerBridge(
        impl: RoomDoubleEntryLedgerBridge
    ): DoubleEntryLedgerBridge

    companion object {
        @Provides
        fun provideLedgerPostingService(
            database: SecureRoomDatabase,
            ledgerDao: LedgerDao
        ): LedgerPostingService {
            return LedgerPostingService(
                database = database,
                ledgerDao = ledgerDao
            )
        }

        @Provides
        @ElementsIntoSet
        fun provideBankProfileParsers(): Set<BankMessageParser> {
            return BankProfiles.NON_ICICI
                .map(::ProfileBankSmsParser)
                .toSet()
        }
    }
}
