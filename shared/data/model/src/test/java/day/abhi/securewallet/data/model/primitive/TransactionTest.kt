package day.abhi.securewallet.data.model.primitive

import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.Expense
import day.abhi.securewallet.data.model.Income
import day.abhi.securewallet.data.model.PositiveValue
import day.abhi.securewallet.data.model.TransactionId
import day.abhi.securewallet.data.model.TransactionMetadata
import day.abhi.securewallet.data.model.Transfer
import day.abhi.securewallet.data.model.getFromAccount
import day.abhi.securewallet.data.model.getFromValue
import day.abhi.securewallet.data.model.getToAccount
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant
import java.util.UUID

class TransactionTest {
    @Test
    fun `getFromAccount - income`() {
        // given
        val trn = Income

        // when
        val accountId = trn.getFromAccount()

        // then
        accountId shouldBe AccountId
    }

    @Test
    fun `getFromAccount - expense`() {
        // given
        val trn = Expense

        // when
        val accountId = trn.getFromAccount()

        // then
        accountId.shouldNotBeNull() shouldBe AccountId
    }

    @Test
    fun `getFromAccount - transfer`() {
        // given
        val trn = Transfer

        // when
        val accountId = trn.getFromAccount()

        // then
        accountId shouldBe AccountId
    }

    @Test
    fun `getToAccount - income`() {
        // given
        val trn = Income

        // when
        val accountId = trn.getToAccount()

        // then
        accountId shouldBe null
    }

    @Test
    fun `getToAccount - expense`() {
        // given
        val trn = Expense

        // when
        val accountId = trn.getToAccount()

        // then
        accountId shouldBe null
    }

    @Test
    fun `getToAccount - transfer`() {
        // given
        val trn = Transfer

        // when
        val accountId = trn.getToAccount()

        // then
        accountId shouldBe ToAccountId
    }

    @Test
    fun `getFromValue - income`() {
        // given
        val trn = Income

        // when
        val value = trn.getFromValue()

        // then
        value shouldBe Income.value
    }

    @Test
    fun `getFromValue - expense`() {
        // given
        val trn = Expense

        // when
        val value = trn.getFromValue()

        // then
        value shouldBe Expense.value
    }

    @Test
    fun `getFromValue - transfer`() {
        // given
        val trn = Transfer

        // when
        val value = trn.getFromValue()

        // then
        value shouldBe Transfer.fromValue
    }

    companion object {
        val AccountId = AccountId(UUID.randomUUID())
        val ToAccountId = AccountId(UUID.randomUUID())

        val Expense = Expense(
            id = TransactionId(UUID.randomUUID()),
            title = null,
            description = null,
            category = null,
            time = Instant.EPOCH,
            settled = false,
            metadata = TransactionMetadata(
                recurringRuleId = null,
                loanId = null,
                paidForDateTime = null,
                loanRecordId = null
            ),
            tags = listOf(),
            value = PositiveValue(
                amount = PositiveDouble.unsafe(1.0),
                asset = AssetCode.EUR
            ),
            account = AccountId,
        )

        val Income = Income(
            id = TransactionId(UUID.randomUUID()),
            title = null,
            description = null,
            category = null,
            time = Instant.EPOCH,
            settled = false,
            metadata = TransactionMetadata(
                recurringRuleId = null,
                loanId = null,
                paidForDateTime = null,
                loanRecordId = null
            ),
            tags = listOf(),
            value = PositiveValue(
                amount = PositiveDouble.unsafe(1.0),
                asset = AssetCode.EUR
            ),
            account = AccountId,
        )

        val Transfer = Transfer(
            id = TransactionId(UUID.randomUUID()),
            title = null,
            description = null,
            category = null,
            time = Instant.EPOCH,
            settled = false,
            metadata = TransactionMetadata(
                recurringRuleId = null,
                loanId = null,
                paidForDateTime = null,
                loanRecordId = null
            ),
            tags = listOf(),
            fromAccount = AccountId,
            fromValue = PositiveValue(
                amount = PositiveDouble.unsafe(1.0),
                asset = AssetCode.EUR
            ),
            toValue = PositiveValue(
                amount = PositiveDouble.unsafe(1.0),
                asset = AssetCode.EUR
            ),
            toAccount = ToAccountId,
        )
    }
}