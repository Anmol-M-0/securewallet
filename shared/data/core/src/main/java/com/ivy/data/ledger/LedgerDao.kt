package com.ivy.data.ledger

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read/write surface for the ledger tables. Posting must be wrapped in RoomDatabase.withTransaction. */
@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: LedgerAccountEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccounts(accounts: List<LedgerAccountEntity>)

    /** Stable system IDs make this safe to call during more than one startup/migration path. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSystemAccountsIfMissing(accounts: List<LedgerAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCounterparty(counterparty: LedgerCounterpartyEntity)

    @Query("SELECT * FROM ledger_counterparties WHERE id = :counterpartyId LIMIT 1")
    suspend fun getCounterparty(counterpartyId: String): LedgerCounterpartyEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournalEntry(entry: LedgerJournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournalLines(lines: List<LedgerJournalLineEntity>)

    @Query("UPDATE ledger_journal_entries SET status = 'POSTED', posted_at = :postedAt WHERE id = :entryId AND status = 'DRAFT'")
    suspend fun markPosted(entryId: String, postedAt: Long): Int

    @Query("SELECT * FROM ledger_journal_entries WHERE idempotency_key = :key LIMIT 1")
    suspend fun findJournalEntryByIdempotencyKey(key: String): LedgerJournalEntryEntity?

    @Query("SELECT * FROM ledger_accounts WHERE id IN (:accountIds)")
    suspend fun getAccountsByIds(accountIds: List<String>): List<LedgerAccountEntity>

    @Query("SELECT * FROM ledger_accounts WHERE id = :accountId LIMIT 1")
    suspend fun getAccount(accountId: String): LedgerAccountEntity?

    @Query("SELECT * FROM ledger_journal_entries WHERE id = :entryId LIMIT 1")
    suspend fun getJournalEntry(entryId: String): LedgerJournalEntryEntity?

    @Query("SELECT * FROM ledger_journal_lines WHERE journal_entry_id = :entryId ORDER BY id")
    suspend fun getJournalLines(entryId: String): List<LedgerJournalLineEntity>

    @Query(
        """
        SELECT
            a.id AS account_id,
            a.name AS account_name,
            a.currency_code AS currency_code,
            a.currency_scale AS currency_scale,
            COALESCE(
                SUM(CASE WHEN l.side = a.normal_side THEN l.amount_minor ELSE -l.amount_minor END),
                0
            ) AS balance_minor
        FROM ledger_accounts AS a
        LEFT JOIN ledger_journal_lines AS l
            ON l.account_id = a.id
            AND l.journal_entry_id IN (
                SELECT id FROM ledger_journal_entries WHERE status = 'POSTED'
            )
        GROUP BY a.id, a.name, a.currency_code, a.currency_scale
        ORDER BY a.code
        """,
    )
    fun observeAccountBalances(): Flow<List<LedgerAccountBalanceRow>>

    @Query(
        """
        SELECT
            a.id AS account_id,
            a.name AS account_name,
            a.currency_code AS currency_code,
            a.currency_scale AS currency_scale,
            COALESCE(
                SUM(CASE WHEN l.side = a.normal_side THEN l.amount_minor ELSE -l.amount_minor END),
                0
            ) AS balance_minor
        FROM ledger_accounts AS a
        LEFT JOIN ledger_journal_lines AS l
            ON l.account_id = a.id
            AND l.journal_entry_id IN (
                SELECT id FROM ledger_journal_entries WHERE status = 'POSTED'
            )
        WHERE a.id = :accountId
        GROUP BY a.id, a.name, a.currency_code, a.currency_scale
        """,
    )
    fun observeAccountBalance(accountId: String): Flow<LedgerAccountBalanceRow?>
}

data class LedgerAccountBalanceRow(
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "account_name") val accountName: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "currency_scale") val currencyScale: Int,
    @ColumnInfo(name = "balance_minor") val balanceMinor: Long,
)
