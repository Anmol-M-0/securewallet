package com.ivy.domain.ledger

import com.ivy.data.ledger.LedgerAccountEntity
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Minimal system accounts created once per currency. Their IDs are deterministic,
 * so seeding can safely run more than once with INSERT OR IGNORE/ABORT handling.
 */
object LedgerSystemAccounts {
    private data class Template(
        val code: String,
        val name: String,
        val accountType: String,
        val normalSide: String,
    )

    private val templates = listOf(
        Template("1100", "Receivables", "ASSET", "DEBIT"),
        Template("2000", "Accounts Payable", "LIABILITY", "CREDIT"),
        Template("3000", "Opening Balances Equity", "EQUITY", "CREDIT"),
        Template("4990", "Uncategorized Income", "INCOME", "CREDIT"),
        Template("5990", "Uncategorized Expense", "EXPENSE", "DEBIT"),
    )

    fun forCurrency(currencyCode: String, currencyScale: Int): List<LedgerAccountEntity> {
        require(currencyCode.length in 3..12) { "Currency code must contain 3 to 12 characters." }
        require(currencyScale in 0..8) { "Currency scale must be between 0 and 8." }
        val normalizedCurrency = currencyCode.uppercase()

        return templates.map { template ->
            val code = "${template.code}-$normalizedCurrency"
            val stableSeed = "ivy-ledger-system:$code"
            LedgerAccountEntity(
                id = UUID.nameUUIDFromBytes(stableSeed.toByteArray(StandardCharsets.UTF_8)).toString(),
                code = code,
                name = "${template.name} ($normalizedCurrency)",
                accountType = template.accountType,
                normalSide = template.normalSide,
                currencyCode = normalizedCurrency,
                currencyScale = currencyScale,
                isSystem = true,
                isActive = true,
            )
        }
    }
}
