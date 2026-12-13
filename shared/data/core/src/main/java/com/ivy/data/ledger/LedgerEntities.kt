package com.ivy.data.ledger

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * General-ledger accounts. Existing Ivy cash/bank accounts should link to an ASSET
 * ledger account; income/expense categories should link to INCOME/EXPENSE accounts.
 */
@Entity(
    tableName = "ledger_accounts",
    indices = [
        Index(name = "index_ledger_accounts_code", value = ["code"], unique = true),
        Index(name = "index_ledger_accounts_legacy_account_id", value = ["legacy_account_id"], unique = true),
        Index(name = "index_ledger_accounts_legacy_category_currency", value = ["legacy_category_id", "currency_code"], unique = true),
    ],
)
data class LedgerAccountEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "name")
    val name: String,
    /** One of ASSET, LIABILITY, EQUITY, INCOME, EXPENSE. */
    @ColumnInfo(name = "account_type")
    val accountType: String,
    /** DEBIT for asset/expense accounts; CREDIT for liability/equity/income accounts. */
    @ColumnInfo(name = "normal_side")
    val normalSide: String,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    /** Number of decimal places represented by amount_minor (INR=2, BTC=8). */
    @ColumnInfo(name = "currency_scale")
    val currencyScale: Int,
    @ColumnInfo(name = "legacy_account_id")
    val legacyAccountId: String? = null,
    @ColumnInfo(name = "legacy_category_id")
    val legacyCategoryId: String? = null,
    @ColumnInfo(name = "is_system", defaultValue = "0")
    val isSystem: Boolean = false,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,
)


@Entity(
    tableName = "ledger_counterparties",
    indices = [Index(name = "index_ledger_counterparties_type", value = ["counterparty_type"])],
)
data class LedgerCounterpartyEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    /** PERSON, VENDOR, CUSTOMER, EMPLOYEE, GOVERNMENT, or OTHER. */
    @ColumnInfo(name = "counterparty_type")
    val counterpartyType: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,
)

@Entity(
    tableName = "ledger_journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = LedgerJournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["reversal_of_entry_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(name = "index_ledger_journal_entries_idempotency_key", value = ["idempotency_key"], unique = true),
        Index(name = "index_ledger_journal_entries_reversal_of_entry_id", value = ["reversal_of_entry_id"], unique = true),
        Index(name = "index_ledger_journal_entries_effective_at", value = ["effective_at"]),
        Index(name = "index_ledger_journal_entries_source", value = ["source_type", "source_id"]),
    ],
)
data class LedgerJournalEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "effective_at")
    val effectiveAt: Long,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "currency_code")
    val currencyCode: String,
    @ColumnInfo(name = "currency_scale")
    val currencyScale: Int,
    @ColumnInfo(name = "source_type")
    val sourceType: String,
    @ColumnInfo(name = "source_id")
    val sourceId: String?,
    @ColumnInfo(name = "idempotency_key")
    val idempotencyKey: String?,
    @ColumnInfo(name = "status", defaultValue = "'DRAFT'")
    val status: String = STATUS_DRAFT,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "posted_at")
    val postedAt: Long? = null,
    @ColumnInfo(name = "reversal_of_entry_id")
    val reversalOfEntryId: String? = null,
) {
    companion object {
        const val STATUS_DRAFT = "DRAFT"
        const val STATUS_POSTED = "POSTED"
    }
}

@Entity(
    tableName = "ledger_journal_lines",
    foreignKeys = [
        ForeignKey(
            entity = LedgerJournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journal_entry_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = LedgerAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = LedgerCounterpartyEntity::class,
            parentColumns = ["id"],
            childColumns = ["counterparty_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(name = "index_ledger_journal_lines_journal_entry_id", value = ["journal_entry_id"]),
        Index(name = "index_ledger_journal_lines_account_id", value = ["account_id"]),
        Index(name = "index_ledger_journal_lines_counterparty_id", value = ["counterparty_id"]),
    ],
)
data class LedgerJournalLineEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "journal_entry_id")
    val journalEntryId: String,
    @ColumnInfo(name = "account_id")
    val accountId: String,
    /** DEBIT or CREDIT. Kept as TEXT to avoid a Room type converter. */
    @ColumnInfo(name = "side")
    val side: String,
    /** Positive integer amount in the parent entry's currency scale. */
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    @ColumnInfo(name = "memo")
    val memo: String? = null,
    @ColumnInfo(name = "counterparty_id")
    val counterpartyId: String? = null,
    /** Snapshot label for display even if a contact is later renamed or removed. */
    @ColumnInfo(name = "counterparty_name")
    val counterpartyName: String? = null,
)
