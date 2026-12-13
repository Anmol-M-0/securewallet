package day.abhi.securewallet.search

sealed interface SearchEvent {
    data class Search(val query: String) : SearchEvent
}
