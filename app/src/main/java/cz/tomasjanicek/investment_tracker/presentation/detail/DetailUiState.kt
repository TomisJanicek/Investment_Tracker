package cz.tomasjanicek.investment_tracker.presentation.detail

import cz.tomasjanicek.investment_tracker.domain.model.AssetCategory
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Reprezentuje aktuální stav obrazovky detailu aktiva.
 * Model obsahuje jak data z doménové vrstvy, tak UI-specifický stav (dialogy, sheet).
 * Peněžní hodnoty jsou v nativní měně aktiva, `*Base` hodnoty v CZK.
 */
data class DetailUiState(
    val ticker: String = "",
    val name: String = "",
    val currency: Currency = Currency.BASE,
    val category: AssetCategory = AssetCategory.STOCK,
    val exchange: String? = null,
    val note: String? = null,
    val currentPrice: BigDecimal = BigDecimal.ZERO,
    val totalQuantity: BigDecimal = BigDecimal.ZERO,
    val totalValue: BigDecimal = BigDecimal.ZERO,
    val totalValueBase: BigDecimal = BigDecimal.ZERO,
    val totalInvested: BigDecimal = BigDecimal.ZERO,
    val averageBuyPrice: BigDecimal = BigDecimal.ZERO,
    val profitLoss: BigDecimal = BigDecimal.ZERO,
    val profitLossPercentage: Double = 0.0,
    val realizedProfit: BigDecimal = BigDecimal.ZERO,
    val priceHistory: List<PricePointUiModel> = emptyList(),
    val transactions: List<TransactionUiModel> = emptyList(),

    // Dialogy a sheety
    val pendingDelete: TransactionUiModel? = null,
    val isPriceSheetVisible: Boolean = false,
    val priceInput: String = "",
    val priceError: String? = null
) {
    val hasPosition: Boolean get() = totalQuantity > BigDecimal.ZERO
}

/**
 * UI model jedné transakce, připravený k okamžitému zobrazení v seznamu.
 */
data class TransactionUiModel(
    val id: Long,
    val type: String,
    val quantity: BigDecimal,
    val pricePerShare: BigDecimal,
    val totalPrice: BigDecimal,
    val dateFormatted: String
)

data class PricePointUiModel(
    val price: BigDecimal,
    val timestamp: LocalDateTime
)
