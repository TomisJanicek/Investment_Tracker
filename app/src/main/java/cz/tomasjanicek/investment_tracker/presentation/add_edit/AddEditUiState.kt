package cz.tomasjanicek.investment_tracker.presentation.add_edit

import cz.tomasjanicek.investment_tracker.domain.model.AssetDefinitionDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.ui.common.Formatters
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.time.LocalTime

/**
 * Způsob zadání ceny – za kus, nebo celkovou částkou (typické u frakčních nákupů,
 * kdy broker strhne např. "50 €" a dopočítá zlomek akcie).
 */
enum class PriceInputMode(val label: String) {
    PER_UNIT("Cena za kus"), TOTAL("Celková částka")
}

/**
 * Reprezentuje stav obrazovky pro přidání nebo editaci aktiva/transakce.
 */
data class AddEditUiState(
    val ticker: String = "",
    val type: String = "BUY",
    val quantity: String = "",
    val price: String = "",
    val priceMode: PriceInputMode = PriceInputMode.PER_UNIT,
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now(),
    val isSaving: Boolean = false,
    val isTickerEnabled: Boolean = true,
    val errorMessage: String? = null,

    // Dropdowny
    val definedAssets: List<AssetDefinitionDomainModel> = emptyList(),
    val isDropdownExpanded: Boolean = false,
    val isTypeDropdownExpanded: Boolean = false,
    val isSuccess: Boolean = false
) {
    val canSave: Boolean = ticker.isNotBlank() && quantity.isNotBlank() && price.isNotBlank() && !isSaving && !isSuccess

    /** Definice vybraného aktiva (pokud existuje) – určuje měnu formuláře. */
    val selectedAsset: AssetDefinitionDomainModel?
        get() = definedAssets.firstOrNull { it.ticker.equals(ticker.trim(), ignoreCase = true) }

    val currency: Currency get() = selectedAsset?.currency ?: Currency.BASE

    private val parsedQuantity: BigDecimal? get() = Formatters.parseInput(quantity)?.takeIf { it > BigDecimal.ZERO }
    private val parsedPrice: BigDecimal? get() = Formatters.parseInput(price)?.takeIf { it > BigDecimal.ZERO }

    /** Cena za kus, kterou uložíme (dopočtená v režimu celkové částky). */
    val unitPrice: BigDecimal?
        get() {
            val p = parsedPrice ?: return null
            return when (priceMode) {
                PriceInputMode.PER_UNIT -> p
                PriceInputMode.TOTAL -> parsedQuantity?.let { p.divide(it, MathContext.DECIMAL64) }
            }
        }

    /** Celková hodnota obchodu pro živý náhled. */
    val totalAmount: BigDecimal?
        get() = when (priceMode) {
            PriceInputMode.PER_UNIT -> parsedQuantity?.let { q -> parsedPrice?.multiply(q) }
            PriceInputMode.TOTAL -> parsedPrice
        }
}
