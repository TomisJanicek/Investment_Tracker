package cz.tomasjanicek.investment_tracker.domain.model

import java.math.BigDecimal

/**
 * Doménová reprezentace jedné otevřené pozice v portfoliu (např. AAPL, BTC).
 * Všechny peněžní hodnoty jsou v NATIVNÍ měně aktiva ([currency]).
 */
data class AssetDomainModel(
    val ticker: String,
    val name: String,
    val currentPrice: BigDecimal,
    val totalQuantity: BigDecimal,
    /**
     * Pořizovací hodnota (cost basis) aktuálně držených kusů.
     * Při prodeji se snižuje metodou průměrné nákupní ceny.
     */
    val totalInvested: BigDecimal,
    val currency: Currency = Currency.BASE,
    val category: AssetCategory = AssetCategory.STOCK,
    val exchange: String? = null,
    val note: String? = null,
    /** Již realizovaný zisk/ztráta z prodejů. */
    val realizedProfit: BigDecimal = BigDecimal.ZERO
) {
    val currentValue: BigDecimal get() = currentPrice.multiply(totalQuantity)
}
