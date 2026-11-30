package cz.tomasjanicek.investment_tracker.domain.usecase

import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.domain.repository.SettingsRepository
import java.math.BigDecimal
import javax.inject.Inject

class UpdateExchangeRateUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(currency: Currency, rateToBase: BigDecimal) {
        require(currency != Currency.BASE) { "Kurz základní měny nelze měnit." }
        require(rateToBase > BigDecimal.ZERO) { "Kurz musí být větší než 0." }
        settingsRepository.setExchangeRate(currency, rateToBase)
    }
}
