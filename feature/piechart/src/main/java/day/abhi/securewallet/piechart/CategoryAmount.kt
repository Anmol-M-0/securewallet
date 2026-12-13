package day.abhi.securewallet.piechart

import androidx.compose.runtime.Immutable
import day.abhi.securewallet.base.legacy.Transaction
import day.abhi.securewallet.data.model.Category

@Immutable
data class CategoryAmount(
    val category: Category?,
    val amount: Double,
    val associatedTransactions: List<Transaction> = emptyList(),
    val isCategoryUnspecified: Boolean = false
)
