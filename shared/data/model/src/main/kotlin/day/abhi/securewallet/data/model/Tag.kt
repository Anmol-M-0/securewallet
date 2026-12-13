package day.abhi.securewallet.data.model

import androidx.compose.runtime.Immutable
import day.abhi.securewallet.data.model.primitive.AssociationId
import day.abhi.securewallet.data.model.primitive.ColorInt
import day.abhi.securewallet.data.model.primitive.IconAsset
import day.abhi.securewallet.data.model.primitive.NotBlankTrimmedString
import day.abhi.securewallet.data.model.sync.Identifiable
import day.abhi.securewallet.data.model.sync.UniqueId
import java.time.Instant
import java.util.UUID

data class Tag(
    override val id: TagId,
    val name: NotBlankTrimmedString,
    val description: String?,
    val color: ColorInt,
    val icon: IconAsset?,
    override val orderNum: Double,
    val creationTimestamp: Instant,
) : Identifiable<TagId>, Reorderable

@Suppress("DataClassTypedIDs")
data class TagAssociation(
    override val id: TagId,
    val associatedId: AssociationId,
) : Identifiable<TagId>

@JvmInline
@Immutable
value class TagId(override val value: UUID) : UniqueId