package cz.tomasjanicek.investment_tracker.domain.model

import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Neměnná (immutable) reprezentace jedné historické transakce (nákup nebo prodej).
 */
data class TransactionDomainModel(
    val id: Long,
    /**
     * Typ operace na trhu. Možné hodnoty jsou "BUY" (nákup) nebo "SELL" (prodej).
     */
    val type: String,
    val quantity: BigDecimal,
    val pricePerShare: BigDecimal,
    /** Čas provedení – formátování je zodpovědností prezentační vrstvy. */
    val timestamp: LocalDateTime
) {
    val total: BigDecimal get() = quantity.multiply(pricePerShare)
}
