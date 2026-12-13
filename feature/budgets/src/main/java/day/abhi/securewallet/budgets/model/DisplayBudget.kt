package day.abhi.securewallet.budgets.model

import androidx.compose.runtime.Immutable
import day.abhi.securewallet.legacy.datamodel.Budget
import day.abhi.securewallet.wallet.domain.data.Reorderable

@Immutable
data class DisplayBudget(
    val budget: Budget,
    val spentAmount: Double
) : Reorderable {
    override fun getItemOrderNum(): Double {
        return budget.orderId
    }

    override fun withNewOrderNum(newOrderNum: Double): Reorderable {
        return this.copy(
            budget = budget.copy(
                orderId = newOrderNum
            )
        )
    }
}
