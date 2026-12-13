package day.abhi.securewallet.data.model.primitive

import day.abhi.securewallet.data.model.sync.UniqueId
import java.util.UUID

@JvmInline
value class AssociationId(override val value: UUID) : UniqueId