package cz.tomasjanicek.investment_tracker.domain.model

/**
 * Typ aktiva – slouží pro filtraci a výpočet alokace portfolia.
 */
enum class AssetCategory {
    STOCK, ETF, CRYPTO, BOND, COMMODITY, OTHER;

    companion object {
        /** Mapuje i legacy hodnotu "Stock" uloženou ve verzi DB 2. */
        fun fromStorage(raw: String?): AssetCategory =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STOCK
    }
}
