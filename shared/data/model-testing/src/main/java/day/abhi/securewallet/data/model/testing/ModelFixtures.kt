package day.abhi.securewallet.data.model.testing

import day.abhi.securewallet.data.model.AccountId
import day.abhi.securewallet.data.model.CategoryId
import day.abhi.securewallet.data.model.TransactionId
import java.util.UUID

object ModelFixtures {
    val AccountId = AccountId(UUID.randomUUID())
    val CategoryId = CategoryId(UUID.randomUUID())
    val TransactionId = TransactionId(UUID.randomUUID())
}
