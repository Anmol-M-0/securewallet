package day.abhi.securewallet

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import day.abhi.securewallet.attributions.AttributionsScreenImpl
import day.abhi.securewallet.balance.BalanceScreen
import day.abhi.securewallet.budgets.BudgetScreen
import day.abhi.securewallet.categories.CategoriesScreen
import day.abhi.securewallet.contributors.ContributorsScreenImpl
import day.abhi.securewallet.disclaimer.DisclaimerScreenImpl
import day.abhi.securewallet.exchangerates.ExchangeRatesScreen
import day.abhi.securewallet.features.FeaturesScreenImpl
import day.abhi.securewallet.importdata.csv.CSVScreen
import day.abhi.securewallet.importdata.csvimport.ImportCSVScreen
import day.abhi.securewallet.loans.loan.LoansScreen
import day.abhi.securewallet.loans.loandetails.LoanDetailsScreen
import day.abhi.securewallet.main.MainScreen
import day.abhi.securewallet.navigation.AttributionsScreen
import day.abhi.securewallet.navigation.BalanceScreen
import day.abhi.securewallet.navigation.BudgetScreen
import day.abhi.securewallet.navigation.CSVScreen
import day.abhi.securewallet.navigation.CategoriesScreen
import day.abhi.securewallet.navigation.ContributorsScreen
import day.abhi.securewallet.navigation.DisclaimerScreen
import day.abhi.securewallet.navigation.EditPlannedScreen
import day.abhi.securewallet.navigation.EditTransactionScreen
import day.abhi.securewallet.navigation.ExchangeRatesScreen
import day.abhi.securewallet.navigation.FeaturesScreen
import day.abhi.securewallet.navigation.ImportScreen
import day.abhi.securewallet.navigation.LoanDetailsScreen
import day.abhi.securewallet.navigation.LoansScreen
import day.abhi.securewallet.navigation.MainScreen
import day.abhi.securewallet.navigation.OnboardingScreen
import day.abhi.securewallet.navigation.PieChartStatisticScreen
import day.abhi.securewallet.navigation.PlannedPaymentsScreen
import day.abhi.securewallet.navigation.PollScreen
import day.abhi.securewallet.navigation.ReleasesScreen
import day.abhi.securewallet.navigation.ReportScreen
import day.abhi.securewallet.navigation.Screen
import day.abhi.securewallet.navigation.SearchScreen
import day.abhi.securewallet.navigation.SettingsScreen
import day.abhi.securewallet.navigation.TransactionsScreen
import day.abhi.securewallet.onboarding.OnboardingScreen
import day.abhi.securewallet.piechart.PieChartStatisticScreen
import day.abhi.securewallet.planned.edit.EditPlannedScreen
import day.abhi.securewallet.planned.list.PlannedPaymentsScreen
import day.abhi.securewallet.poll.impl.ui.PollScreen
import day.abhi.securewallet.releases.ReleasesScreenImpl
import day.abhi.securewallet.reports.ReportScreen
import day.abhi.securewallet.search.SearchScreen
import day.abhi.securewallet.settings.SettingsScreen
import day.abhi.securewallet.transaction.EditTransactionScreen
import day.abhi.securewallet.transactions.TransactionsScreen

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
@Suppress("CyclomaticComplexMethod", "FunctionNaming")
fun BoxWithConstraintsScope.IvyNavGraph(screen: Screen?) {
    when (screen) {
        null -> {
            // show nothing
        }

        is MainScreen -> MainScreen(screen = screen)
        is OnboardingScreen -> OnboardingScreen(screen = screen)
        is ExchangeRatesScreen -> ExchangeRatesScreen()
        is EditTransactionScreen -> EditTransactionScreen(screen = screen)
        is TransactionsScreen -> TransactionsScreen(screen = screen)
        is PieChartStatisticScreen -> PieChartStatisticScreen(screen = screen)
        is CategoriesScreen -> CategoriesScreen(screen = screen)
        is SettingsScreen -> SettingsScreen()
        is PlannedPaymentsScreen -> PlannedPaymentsScreen(screen = screen)
        is EditPlannedScreen -> EditPlannedScreen(screen = screen)
        is BalanceScreen -> BalanceScreen(screen = screen)
        is ImportScreen -> ImportCSVScreen(screen = screen)
        is ReportScreen -> ReportScreen(screen = screen)
        is BudgetScreen -> BudgetScreen(screen = screen)
        is LoansScreen -> LoansScreen(screen = screen)
        is LoanDetailsScreen -> LoanDetailsScreen(screen = screen)
        is SearchScreen -> SearchScreen(screen = screen)
        is CSVScreen -> CSVScreen(screen = screen)
        FeaturesScreen -> FeaturesScreenImpl()
        AttributionsScreen -> AttributionsScreenImpl()
        ContributorsScreen -> ContributorsScreenImpl()
        ReleasesScreen -> ReleasesScreenImpl()
        DisclaimerScreen -> DisclaimerScreenImpl()
        PollScreen -> PollScreen()
    }
}
