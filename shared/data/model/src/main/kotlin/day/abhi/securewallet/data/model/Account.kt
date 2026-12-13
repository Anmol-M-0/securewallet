package day.abhi.securewallet.data.model

import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.model.primitive.ColorInt
import day.abhi.securewallet.data.model.primitive.IconAsset
import day.abhi.securewallet.data.model.primitive.NotBlankTrimmedString
import day.abhi.securewallet.data.model.sync.Identifiable
import day.abhi.securewallet.data.model.sync.UniqueId
import java.util.UUID

@JvmInline
value class AccountId(override val value: UUID) : UniqueId

data class Account(
    override val id: AccountId,
    val name: NotBlankTrimmedString,
    val asset: AssetCode,
    val color: ColorInt,
    val icon: IconAsset?,
    val includeInBalance: Boolean,
    override val orderNum: Double,
) : Identifiable<AccountId>, Reorderable
