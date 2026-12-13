package day.abhi.securewallet.data.model

import day.abhi.securewallet.data.model.primitive.ColorInt
import day.abhi.securewallet.data.model.primitive.IconAsset
import day.abhi.securewallet.data.model.primitive.NotBlankTrimmedString
import day.abhi.securewallet.data.model.sync.Identifiable
import day.abhi.securewallet.data.model.sync.UniqueId
import java.util.UUID

@JvmInline
value class CategoryId(override val value: UUID) : UniqueId

data class Category(
    override val id: CategoryId,
    val name: NotBlankTrimmedString,
    val color: ColorInt,
    val icon: IconAsset?,
    override val orderNum: Double,
) : Identifiable<CategoryId>, Reorderable