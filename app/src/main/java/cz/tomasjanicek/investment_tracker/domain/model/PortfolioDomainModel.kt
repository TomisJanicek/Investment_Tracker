package cz.tomasjanicek.investment_tracker.domain.model

import java.math.BigDecimal

/**
 * Hlavní agregační kořen (Aggregate Root) pro přehled portfolia na Dashboardu.
 * Všechny souhrnné hodnoty jsou přepočteny do základní měny (CZK).
 * * Všechny peněžní hodnoty využívají [BigDecimal], aby se zabránilo nepřesnostem
 * v zaokrouhlování, které jsou typické pro typy Float a Double.
 */
data class PortfolioDomainModel(
    val totalValue: BigDecimal = BigDecimal.ZERO,
    val totalInvested: BigDecimal = BigDecimal.ZERO,
    val totalProfitLoss: BigDecimal = BigDecimal.ZERO,
    val totalRealizedProfit: BigDecimal = BigDecimal.ZERO,
    val percentageChange: Double = 0.0,
    /** Pozice seřazené podle tržní hodnoty v CZK (největší nahoře). */
    val positions: List<PositionDomainModel> = emptyList(),
    val allocationByCurrency: List<AllocationSliceDomainModel> = emptyList(),
    val allocationByCategory: List<AllocationSliceDomainModel> = emptyList(),
    val exchangeRates: ExchangeRatesDomainModel = ExchangeRatesDomainModel()
) {
    val assets: List<AssetDomainModel> get() = positions.map { it.asset }
}

/**
 * Pozice obohacená o hodnoty přepočtené do základní měny a o váhu v portfoliu.
 */
data class PositionDomainModel(
    val asset: AssetDomainModel,
    val valueBase: BigDecimal,
    val investedBase: BigDecimal,
    val profitLossBase: BigDecimal,
    val profitLossPercentage: Double,
    /** Podíl na celkové hodnotě portfolia v rozsahu 0.0–1.0. */
    val weight: Double
)

/**
 * Jeden dílek alokace (např. "EUR – 62 %").
 */
data class AllocationSliceDomainModel(
    val key: String,
    val valueBase: BigDecimal,
    val share: Double
)
