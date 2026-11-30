package cz.tomasjanicek.investment_tracker.presentation.dashboard

import cz.tomasjanicek.investment_tracker.domain.model.AssetCategory
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import java.math.BigDecimal

/**
 * Reprezentuje neměnný (immutable) stav obrazovky Dashboard.
 * UI vrstva používá tento model jako jediný zdroj pravdy pro vykreslení komponent.
 * Souhrnné částky jsou v základní měně (CZK).
 */
data class DashboardUiState(
    val isLoading: Boolean = false,
    val totalValue: BigDecimal = BigDecimal.ZERO,
    val totalInvested: BigDecimal = BigDecimal.ZERO,
    val totalProfitLoss: BigDecimal = BigDecimal.ZERO,
    val totalRealizedProfit: BigDecimal = BigDecimal.ZERO,
    val percentageChange: Double = 0.0,
    /** Pozice po aplikaci filtru, hledání a řazení. */
    val assets: List<AssetUiModel> = emptyList(),
    val positionCount: Int = 0,
    val bestPerformer: AssetUiModel? = null,
    val worstPerformer: AssetUiModel? = null,
    val allocation: List<AllocationUiModel> = emptyList(),
    val foreignRates: List<Pair<Currency, BigDecimal>> = emptyList(),
    val availableCategories: List<AssetCategory> = emptyList(),

    // Lokální ovládací prvky
    val allocationMode: AllocationMode = AllocationMode.POSITIONS,
    val selectedCategory: AssetCategory? = null,
    val sortOrder: SortOrder = SortOrder.VALUE,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val errorMessage: String? = null
) {
    val isEmpty: Boolean get() = !isLoading && positionCount == 0
}

/**
 * UI model pro jedno aktivum, upravený pro potřeby zobrazení v seznamu.
 */
data class AssetUiModel(
    val ticker: String,
    val name: String,
    val currency: Currency,
    val category: AssetCategory,
    val exchange: String?,
    val currentPrice: BigDecimal,
    val totalQuantity: BigDecimal,
    /** Hodnota v nativní měně aktiva. */
    val totalValue: BigDecimal,
    /** Hodnota přepočtená na CZK. */
    val totalValueBase: BigDecimal,
    val profitLossBase: BigDecimal,
    val profitLossPercentage: Double,
    /** Podíl na portfoliu 0.0–1.0. */
    val weight: Double,
    /** Pořadí podle hodnoty – určuje barvu v grafu, avataru i liště váhy. */
    val colorIndex: Int = 0,
    val isProfit: Boolean = profitLossPercentage >= 0.0
)

data class AllocationUiModel(
    val key: String,
    val label: String,
    val valueBase: BigDecimal,
    val share: Double,
    /** -1 = souhrnná položka "Ostatní" (neutrální barva). */
    val colorIndex: Int = 0
)

enum class AllocationMode(val label: String) {
    POSITIONS("Pozice"), CURRENCY("Měny"), CATEGORY("Typ")
}

enum class SortOrder(val label: String) {
    VALUE("Hodnota"), PROFIT("Výkonnost"), NAME("Název")
}
