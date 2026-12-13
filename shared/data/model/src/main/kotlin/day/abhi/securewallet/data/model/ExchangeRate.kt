package day.abhi.securewallet.data.model

import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.model.primitive.PositiveDouble

data class ExchangeRate(
    val baseCurrency: AssetCode,
    val currency: AssetCode,
    val rate: PositiveDouble,
    val manualOverride: Boolean,
)
