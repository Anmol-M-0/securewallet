package day.abhi.securewallet.data.model.sync

interface Identifiable<ID : UniqueId> {
    val id: ID
}
