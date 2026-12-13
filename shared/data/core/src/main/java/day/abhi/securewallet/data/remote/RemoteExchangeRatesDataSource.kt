package day.abhi.securewallet.data.remote

import arrow.core.Either
import day.abhi.securewallet.data.remote.responses.ExchangeRatesResponse

interface RemoteExchangeRatesDataSource {
    suspend fun fetchEurExchangeRates(): Either<String, ExchangeRatesResponse>
}
