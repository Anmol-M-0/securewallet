package day.abhi.securewallet.domain.model

import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.model.primitive.NonNegativeInt
import day.abhi.securewallet.data.model.primitive.PositiveDouble

data class StatSummary(
    val trnCount: NonNegativeInt,
    val values: Map<AssetCode, PositiveDouble>,
) {
    companion object {
        val Zero = StatSummary(
            values = emptyMap(),
            trnCount = NonNegativeInt.Zero
        )
    }
}