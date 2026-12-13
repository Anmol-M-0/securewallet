package day.abhi.securewallet.onboarding

import androidx.compose.runtime.Immutable
import day.abhi.securewallet.data.model.Category
import day.abhi.securewallet.legacy.data.model.AccountBalance
import day.abhi.securewallet.wallet.domain.data.IvyCurrency
import day.abhi.securewallet.wallet.domain.deprecated.logic.model.CreateAccountData
import day.abhi.securewallet.wallet.domain.deprecated.logic.model.CreateCategoryData
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class OnboardingDetailState(
    val currency: IvyCurrency,
    val accounts: ImmutableList<AccountBalance>,
    val accountSuggestions: ImmutableList<CreateAccountData>,
    val categories: ImmutableList<Category>,
    val categorySuggestions: ImmutableList<CreateCategoryData>
)
