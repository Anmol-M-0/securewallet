package day.abhi.securewallet.loans.loan.data

import day.abhi.securewallet.legacy.datamodel.Account
import day.abhi.securewallet.legacy.datamodel.LoanRecord

data class DisplayLoanRecord(
    val loanRecord: LoanRecord,
    val account: Account? = null,
    val loanRecordCurrencyCode: String = "",
    val loanCurrencyCode: String = "",
    val loanRecordTransaction: Boolean = false,
)
