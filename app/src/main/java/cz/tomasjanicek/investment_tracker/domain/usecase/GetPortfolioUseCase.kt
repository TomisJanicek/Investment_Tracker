package cz.tomasjanicek.investment_tracker.domain.usecase

import cz.tomasjanicek.investment_tracker.domain.model.AllocationSliceDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.AssetDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.ExchangeRatesDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.PortfolioDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.PositionDomainModel
import cz.tomasjanicek.investment_tracker.domain.repository.PortfolioRepository
import cz.tomasjanicek.investment_tracker.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import javax.inject.Inject

/**
 * Use Case pro agregaci portfolia a výpočet jeho klíčových metrik.
 * * Kombinuje pozice (v nativních měnách) se směnnými kurzy a vše přepočítává
 * do základní měny (CZK), aby bylo možné sčítat aktiva v různých měnách.
 */
class GetPortfolioUseCase @Inject constructor(
    private val repository: PortfolioRepository,
    private val settingsRepository: SettingsRepository
) {
    /**
     * Poskytuje reaktivní stream ([Flow]) vypočítaného stavu portfolia.
     * * Jakákoliv změna v datech (aktualizace kurzů, nová transakce, změna směnného kurzu)
     * iniciuje přepočet v [calculatePortfolio].
     */
    operator fun invoke(): Flow<PortfolioDomainModel> {
        return combine(repository.getAllAssets(), settingsRepository.getExchangeRates()) { assets, rates ->
            calculatePortfolio(assets, rates)
        }
    }

    /**
     * Čistá byznys logika pro výpočet finančních ukazatelů portfolia (pure function).
     */
    fun calculatePortfolio(
        assets: List<AssetDomainModel>,
        rates: ExchangeRatesDomainModel = ExchangeRatesDomainModel()
    ): PortfolioDomainModel {
        if (assets.isEmpty()) {
            return PortfolioDomainModel(exchangeRates = rates)
        }

        val converted = assets.map { asset ->
            Triple(
                asset,
                rates.toBase(asset.currentValue, asset.currency),
                rates.toBase(asset.totalInvested, asset.currency)
            )
        }

        val totalValue = converted.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.second) }
        val totalInvested = converted.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.third) }
        val totalRealized = assets.fold(BigDecimal.ZERO) { acc, it ->
            acc.add(rates.toBase(it.realizedProfit, it.currency))
        }
        val totalProfitLoss = totalValue.subtract(totalInvested)

        // Aktiva řazena dle tržní hodnoty v CZK – nejdůležitější složky portfolia nahoře.
        val positions = converted.map { (asset, value, invested) ->
            PositionDomainModel(
                asset = asset,
                valueBase = value,
                investedBase = invested,
                profitLossBase = value.subtract(invested),
                profitLossPercentage = percentage(value.subtract(invested), invested),
                weight = share(value, totalValue)
            )
        }.sortedByDescending { it.valueBase }

        return PortfolioDomainModel(
            totalValue = totalValue,
            totalInvested = totalInvested,
            totalProfitLoss = totalProfitLoss,
            totalRealizedProfit = totalRealized,
            percentageChange = percentage(totalProfitLoss, totalInvested),
            positions = positions,
            allocationByCurrency = allocation(positions, totalValue) { it.asset.currency.code },
            allocationByCategory = allocation(positions, totalValue) { it.asset.category.name },
            exchangeRates = rates
        )
    }

    private fun allocation(
        positions: List<PositionDomainModel>,
        total: BigDecimal,
        keySelector: (PositionDomainModel) -> String
    ): List<AllocationSliceDomainModel> = positions
        .groupBy(keySelector)
        .map { (key, group) ->
            val value = group.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.valueBase) }
            AllocationSliceDomainModel(key = key, valueBase = value, share = share(value, total))
        }
        .sortedByDescending { it.valueBase }

    /** Procentuální změna s přesností na 4 desetinná místa poměru (finanční validita). */
    private fun percentage(diff: BigDecimal, base: BigDecimal): Double =
        if (base > BigDecimal.ZERO) {
            diff.divide(base, 4, RoundingMode.HALF_UP).multiply(BigDecimal(100)).toDouble()
        } else 0.0

    private fun share(part: BigDecimal, total: BigDecimal): Double =
        if (total > BigDecimal.ZERO) part.divide(total, MathContext.DECIMAL64).toDouble() else 0.0
}
