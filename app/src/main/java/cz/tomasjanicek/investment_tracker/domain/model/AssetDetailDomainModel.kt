package cz.tomasjanicek.investment_tracker.domain.model

import java.math.BigDecimal

/**
 * Komplexní doménový model pro detail jednoho konkrétního aktiva.
 * Kromě aktuálního stavu pozice obsahuje i kompletní auditní stopu transakcí.
 * Peněžní hodnoty jsou v nativní měně aktiva.
 */
data class AssetDetailDomainModel(
    val ticker: String,
    val name: String,
    val currentPrice: BigDecimal,
    val totalQuantity: BigDecimal,
    val transactions: List<TransactionDomainModel>,
    val totalInvested: BigDecimal = BigDecimal.ZERO,
    val averageBuyPrice: BigDecimal = BigDecimal.ZERO,
    val realizedProfit: BigDecimal = BigDecimal.ZERO,
    val currency: Currency = Currency.BASE,
    val category: AssetCategory = AssetCategory.STOCK,
    val exchange: String? = null,
    val note: String? = null
)
