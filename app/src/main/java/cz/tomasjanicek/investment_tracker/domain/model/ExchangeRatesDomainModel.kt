package cz.tomasjanicek.investment_tracker.domain.model

import java.math.BigDecimal
import java.math.MathContext

/**
 * Kurzy cizích měn vůči základní měně portfolia (kolik CZK stojí 1 jednotka měny).
 */
data class ExchangeRatesDomainModel(
    val rates: Map<Currency, BigDecimal> = DEFAULT_RATES
) {
    fun rateOf(currency: Currency): BigDecimal =
        if (currency == Currency.BASE) BigDecimal.ONE else rates[currency] ?: DEFAULT_RATES.getValue(currency)

    /** Přepočet částky z [from] do základní měny (CZK). */
    fun toBase(amount: BigDecimal, from: Currency): BigDecimal =
        amount.multiply(rateOf(from), MathContext.DECIMAL64)

    companion object {
        /** Výchozí orientační kurzy – uživatel je upravuje v Nastavení. */
        val DEFAULT_RATES: Map<Currency, BigDecimal> = mapOf(
            Currency.CZK to BigDecimal.ONE,
            Currency.EUR to BigDecimal("24.30"),
            Currency.USD to BigDecimal("21.00")
        )
    }
}
