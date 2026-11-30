package cz.tomasjanicek.investment_tracker.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.domain.model.ExchangeRatesDomainModel
import cz.tomasjanicek.investment_tracker.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Perzistence nastavení přes Preferences DataStore.
 * Kurzy se ukládají jako text, aby se zachovala přesnost [BigDecimal].
 */
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override fun getExchangeRates(): Flow<ExchangeRatesDomainModel> =
        dataStore.data.map { prefs ->
            val rates = Currency.entries.associateWith { currency ->
                prefs[rateKey(currency)]?.toBigDecimalOrNull()
                    ?: ExchangeRatesDomainModel.DEFAULT_RATES.getValue(currency)
            }
            ExchangeRatesDomainModel(rates)
        }.distinctUntilChanged()

    override suspend fun setExchangeRate(currency: Currency, rateToBase: BigDecimal) {
        dataStore.edit { it[rateKey(currency)] = rateToBase.toPlainString() }
    }

    private fun rateKey(currency: Currency) = stringPreferencesKey("rate_${currency.code}")
}
