package day.abhi.securewallet.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Migration130to131_DoubleEntryLedger : Migration(130, 131) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ledger_accounts (
                id TEXT NOT NULL PRIMARY KEY,
                code TEXT NOT NULL,
                name TEXT NOT NULL,
                account_type TEXT NOT NULL CHECK (account_type IN ('ASSET', 'LIABILITY', 'EQUITY', 'INCOME', 'EXPENSE')),
                normal_side TEXT NOT NULL CHECK (normal_side IN ('DEBIT', 'CREDIT')),
                currency_code TEXT NOT NULL,
                currency_scale INTEGER NOT NULL CHECK (currency_scale BETWEEN 0 AND 8),
                legacy_account_id TEXT,
                legacy_category_id TEXT,
                is_system INTEGER NOT NULL DEFAULT 0,
                is_active INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS index_ledger_accounts_code
                ON ledger_accounts(code)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS index_ledger_accounts_legacy_account_id
                ON ledger_accounts(legacy_account_id)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS index_ledger_accounts_legacy_category_currency
                ON ledger_accounts(legacy_category_id, currency_code)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ledger_counterparties (
                id TEXT NOT NULL PRIMARY KEY,
                display_name TEXT NOT NULL,
                counterparty_type TEXT NOT NULL CHECK (counterparty_type IN ('PERSON', 'VENDOR', 'CUSTOMER', 'EMPLOYEE', 'GOVERNMENT', 'OTHER')),
                created_at INTEGER NOT NULL,
                is_active INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_ledger_counterparties_type
                ON ledger_counterparties(counterparty_type)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ledger_journal_entries (
                id TEXT NOT NULL PRIMARY KEY,
                effective_at INTEGER NOT NULL,
                description TEXT,
                currency_code TEXT NOT NULL,
                currency_scale INTEGER NOT NULL CHECK (currency_scale BETWEEN 0 AND 8),
                source_type TEXT NOT NULL,
                source_id TEXT,
                idempotency_key TEXT,
                status TEXT NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'POSTED')),
                created_at INTEGER NOT NULL,
                posted_at INTEGER,
                reversal_of_entry_id TEXT,
                FOREIGN KEY(reversal_of_entry_id) REFERENCES ledger_journal_entries(id)
                    ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS index_ledger_journal_entries_idempotency_key
                ON ledger_journal_entries(idempotency_key)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS index_ledger_journal_entries_reversal_of_entry_id
                ON ledger_journal_entries(reversal_of_entry_id)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_ledger_journal_entries_effective_at
                ON ledger_journal_entries(effective_at)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_ledger_journal_entries_source
                ON ledger_journal_entries(source_type, source_id)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ledger_journal_lines (
                id TEXT NOT NULL PRIMARY KEY,
                journal_entry_id TEXT NOT NULL,
                account_id TEXT NOT NULL,
                side TEXT NOT NULL CHECK (side IN ('DEBIT', 'CREDIT')),
                amount_minor INTEGER NOT NULL CHECK (amount_minor > 0),
                memo TEXT,
                counterparty_id TEXT,
                counterparty_name TEXT,
                FOREIGN KEY(journal_entry_id) REFERENCES ledger_journal_entries(id)
                    ON UPDATE NO ACTION ON DELETE RESTRICT,
                FOREIGN KEY(account_id) REFERENCES ledger_accounts(id)
                    ON UPDATE NO ACTION ON DELETE RESTRICT,
                FOREIGN KEY(counterparty_id) REFERENCES ledger_counterparties(id)
                    ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_ledger_journal_lines_journal_entry_id
                ON ledger_journal_lines(journal_entry_id)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_ledger_journal_lines_account_id
                ON ledger_journal_lines(account_id)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_ledger_journal_lines_counterparty_id
                ON ledger_journal_lines(counterparty_id)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_account_semantics_immutable_after_posting
            BEFORE UPDATE OF account_type, normal_side, currency_code, currency_scale ON ledger_accounts
            WHEN EXISTS (
                SELECT 1
                FROM ledger_journal_lines AS l
                JOIN ledger_journal_entries AS e ON e.id = l.journal_entry_id
                WHERE l.account_id = OLD.id AND e.status = 'POSTED'
            )
            AND (
                NEW.account_type <> OLD.account_type
                OR NEW.normal_side <> OLD.normal_side
                OR NEW.currency_code <> OLD.currency_code
                OR NEW.currency_scale <> OLD.currency_scale
            )
            BEGIN
                SELECT RAISE(ABORT, 'account type, normal side, and currency are immutable after posting');
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_line_insert_only_while_draft
            BEFORE INSERT ON ledger_journal_lines
            BEGIN
                SELECT CASE
                    WHEN COALESCE((SELECT status FROM ledger_journal_entries WHERE id = NEW.journal_entry_id), '') <> 'DRAFT'
                    THEN RAISE(ABORT, 'ledger lines may only be inserted into a draft entry')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            SELECT CASE
                    WHEN NOT EXISTS (
                        SELECT 1
                        FROM ledger_accounts AS a
                        JOIN ledger_journal_entries AS e ON e.id = NEW.journal_entry_id
                        WHERE a.id = NEW.account_id
                          AND a.currency_code = e.currency_code
                          AND a.currency_scale = e.currency_scale
                          AND a.is_active = 1
                    )
                    THEN RAISE(ABORT, 'ledger line account must be active and match entry currency/scale')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_line_update_only_while_draft
            BEFORE UPDATE ON ledger_journal_lines
            BEGIN
                SELECT CASE
                    WHEN COALESCE((SELECT status FROM ledger_journal_entries WHERE id = OLD.journal_entry_id), '') <> 'DRAFT'
                      OR COALESCE((SELECT status FROM ledger_journal_entries WHERE id = NEW.journal_entry_id), '') <> 'DRAFT'
                    THEN RAISE(ABORT, 'ledger lines may only be changed while both entries are drafts')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            SELECT CASE
                    WHEN NOT EXISTS (
                        SELECT 1
                        FROM ledger_accounts AS a
                        JOIN ledger_journal_entries AS e ON e.id = NEW.journal_entry_id
                        WHERE a.id = NEW.account_id
                          AND a.currency_code = e.currency_code
                          AND a.currency_scale = e.currency_scale
                          AND a.is_active = 1
                    )
                    THEN RAISE(ABORT, 'ledger line account must be active and match entry currency/scale')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_line_delete_only_while_draft
            BEFORE DELETE ON ledger_journal_lines
            WHEN COALESCE((SELECT status FROM ledger_journal_entries WHERE id = OLD.journal_entry_id), '') <> 'DRAFT'
            BEGIN
                SELECT RAISE(ABORT, 'posted ledger lines cannot be deleted');
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_reversal_requires_posted_original
            BEFORE INSERT ON ledger_journal_entries
            WHEN NEW.reversal_of_entry_id IS NOT NULL
            BEGIN
                SELECT CASE
                    WHEN COALESCE((SELECT status FROM ledger_journal_entries WHERE id = NEW.reversal_of_entry_id), '') <> 'POSTED'
                    THEN RAISE(ABORT, 'reversal must reference a posted journal entry')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            SELECT CASE
                    WHEN NOT EXISTS (
                        SELECT 1 FROM ledger_journal_entries AS original
                        WHERE original.id = NEW.reversal_of_entry_id
                          AND original.currency_code = NEW.currency_code
                          AND original.currency_scale = NEW.currency_scale
                    )
                    THEN RAISE(ABORT, 'reversal currency and scale must match the original entry')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_entry_must_balance_before_post
            BEFORE UPDATE OF status ON ledger_journal_entries
            WHEN OLD.status = 'DRAFT' AND NEW.status = 'POSTED'
            BEGIN
                SELECT CASE
                    WHEN NEW.posted_at IS NULL
                    THEN RAISE(ABORT, 'posted journal entry must have posted_at')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            SELECT CASE
                    WHEN (SELECT COUNT(*) FROM ledger_journal_lines WHERE journal_entry_id = NEW.id) < 2
                    THEN RAISE(ABORT, 'a posted journal entry requires at least two lines')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            SELECT CASE
                    WHEN COALESCE((
                        SELECT SUM(CASE WHEN side = 'DEBIT' THEN amount_minor ELSE -amount_minor END)
                        FROM ledger_journal_lines
                        WHERE journal_entry_id = NEW.id
                    ), 0) <> 0
                    THEN RAISE(ABORT, 'journal entry debits must equal credits')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            SELECT CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM ledger_journal_lines AS l
                        JOIN ledger_accounts AS a ON a.id = l.account_id
                        WHERE l.journal_entry_id = NEW.id
                          AND (a.currency_code <> NEW.currency_code
                               OR a.currency_scale <> NEW.currency_scale
                               OR a.is_active <> 1)
                    )
                    THEN RAISE(ABORT, 'journal entry contains an inactive or mismatched account')
                END
            """.trimIndent()
        )
        db.execSQL(
            """
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_posted_entry_no_update
            BEFORE UPDATE ON ledger_journal_entries
            WHEN OLD.status = 'POSTED'
            BEGIN
                SELECT RAISE(ABORT, 'posted journal entries are immutable');
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS trg_ledger_posted_entry_no_delete
            BEFORE DELETE ON ledger_journal_entries
            WHEN OLD.status = 'POSTED'
            BEGIN
                SELECT RAISE(ABORT, 'posted journal entries cannot be deleted');
            END
            """.trimIndent()
        )
    }
}
