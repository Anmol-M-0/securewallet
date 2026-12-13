package day.abhi.securewallet.accounts

sealed interface AccountsEvent {
    data class OnReorder(val reorderedList: List<day.abhi.securewallet.legacy.data.model.AccountData>) :
        AccountsEvent
    data class OnReorderModalVisible(val reorderVisible: Boolean) : AccountsEvent
}
