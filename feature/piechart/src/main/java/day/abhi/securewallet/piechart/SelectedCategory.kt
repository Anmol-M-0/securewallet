package day.abhi.securewallet.piechart

import androidx.compose.runtime.Immutable
import day.abhi.securewallet.data.model.Category

@Immutable
data class SelectedCategory(
    val category: Category // null - Unspecified
)
