package day.abhi.securewallet.loans.loandetails

import day.abhi.securewallet.legacy.datamodel.Account
import day.abhi.securewallet.legacy.datamodel.Loan
import day.abhi.securewallet.loans.loan.data.DisplayLoanRecord
import day.abhi.securewallet.wallet.ui.theme.modal.LoanModalData
import day.abhi.securewallet.wallet.ui.theme.modal.LoanRecordModalData
import kotlinx.collections.immutable.ImmutableList
import java.time.Instant

data class LoanDetailsScreenState(
    val baseCurrency: String,
    val loan: Loan?,
    val displayLoanRecords: ImmutableList<DisplayLoanRecord>,
    val loanTotalAmount: Double,
    val amountPaid: Double,
    val loanAmountPaid: Double,
    val accounts: ImmutableList<Account>,
    val selectedLoanAccount: Account?,
    val createLoanTransaction: Boolean,
    val loanModalData: LoanModalData?,
    val loanRecordModalData: LoanRecordModalData?,
    val waitModalVisible: Boolean,
    val isDeleteModalVisible: Boolean,
    val dateTime: Instant
)
