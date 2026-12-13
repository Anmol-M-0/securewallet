package day.abhi.securewallet.releases

sealed interface ReleasesEvent {
    data object OnTryAgainClick : ReleasesEvent
}
