package day.abhi.securewallet.search

import day.abhi.securewallet.base.legacy.TransactionHistoryItem
import day.abhi.securewallet.data.model.Category
import day.abhi.securewallet.legacy.datamodel.Account
import kotlinx.collections.immutable.ImmutableList

data class SearchState(
    val searchQuery: String,
    val transactions: ImmutableList<TransactionHistoryItem>,
    val baseCurrency: String,
    val accounts: ImmutableList<Account>,
    val categories: ImmutableList<Category>,
    val shouldShowAccountSpecificColorInTransactions: Boolean
)
