package cz.tomasjanicek.investment_tracker.domain.model

/**
 * Měny, ve kterých mohou být aktiva vedena.
 * Základní (reportovací) měnou portfolia je vždy [CZK] – ostatní měny se na ni
 * přepočítávají pomocí [ExchangeRatesDomainModel].
 */
enum class Currency(val code: String, val symbol: String) {
    CZK("CZK", "Kč"),
    EUR("EUR", "€"),
    USD("USD", "$");

    companion object {
        val BASE = CZK

        /** Tolerantní převod z textu (kód, symbol, nebo legacy hodnota). */
        fun fromCodeOrNull(raw: String?): Currency? {
            val value = raw?.trim()?.uppercase() ?: return null
            return when (value) {
                "CZK", "KČ", "KC", "CZ" -> CZK
                "EUR", "€", "EURO" -> EUR
                "USD", "$", "US$" -> USD
                else -> null
            }
        }

        fun fromCode(raw: String?): Currency = fromCodeOrNull(raw) ?: BASE
    }
}
