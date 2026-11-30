package cz.tomasjanicek.investment_tracker.domain.model

/**
 * Definice (číselník) aktiva – ticker/ISIN a jeho metadata.
 */
data class AssetDefinitionDomainModel(
    val ticker: String,
    val name: String,
    val currency: Currency = Currency.BASE,
    val category: AssetCategory = AssetCategory.STOCK,
    /** Burza nebo broker, přes kterého je aktivum drženo (např. "BCPP", "ERSTE SMART FRAKCE"). */
    val exchange: String? = null,
    val note: String? = null
)
