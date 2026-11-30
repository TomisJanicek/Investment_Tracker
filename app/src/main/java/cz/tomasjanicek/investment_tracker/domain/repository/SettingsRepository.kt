package cz.tomasjanicek.investment_tracker.domain.repository

import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.domain.model.ExchangeRatesDomainModel
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

/**
 * Kontrakt pro uživatelská nastavení – aktuálně ručně zadávané směnné kurzy.
 * Připraveno pro budoucí napojení na kurzovní lístek ČNB.
 */
interface SettingsRepository {
    fun getExchangeRates(): Flow<ExchangeRatesDomainModel>
    suspend fun setExchangeRate(currency: Currency, rateToBase: BigDecimal)
}
