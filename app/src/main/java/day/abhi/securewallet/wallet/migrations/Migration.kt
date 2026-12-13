package day.abhi.securewallet.wallet.migrations

interface Migration {
    val key: String

    suspend fun migrate()
}
