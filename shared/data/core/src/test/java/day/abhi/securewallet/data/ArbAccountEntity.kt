package day.abhi.securewallet.data

import day.abhi.securewallet.data.db.entity.AccountEntity
import day.abhi.securewallet.data.model.testing.colorInt
import day.abhi.securewallet.data.model.testing.iconAsset
import day.abhi.securewallet.data.model.testing.maybe
import day.abhi.securewallet.data.model.testing.notBlankTrimmedString
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.double
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.removeEdgecases
import io.kotest.property.arbitrary.string
import io.kotest.property.arbitrary.uuid

fun Arb.Companion.invalidAccountEntity(): Arb<AccountEntity> = arbitrary {
    val validEntity = validAccountEntity().bind()
    validEntity.copy(
        name = Arb.of("", " ", "  ").bind()
    )
}

fun Arb.Companion.validAccountEntity(): Arb<AccountEntity> = arbitrary {
    AccountEntity(
        name = Arb.notBlankTrimmedString().bind().value,
        currency = Arb.maybe(Arb.string()).bind(),
        color = Arb.colorInt().bind().value,
        icon = Arb.iconAsset().bind().id,
        orderNum = Arb.double().removeEdgecases().bind(),
        includeInBalance = Arb.boolean().bind(),
        isSynced = Arb.boolean().bind(),
        isDeleted = false,
        id = Arb.uuid().bind()
    )
}