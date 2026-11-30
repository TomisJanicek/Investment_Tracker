package cz.tomasjanicek.investment_tracker.ui.common

import cz.tomasjanicek.investment_tracker.domain.model.AssetCategory
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Jednotné formátování čísel v celé aplikaci (česká lokalizace).
 * Dříve měl každý screen vlastní privátní `formatCurrency` – nyní jediný zdroj pravdy.
 */
object Formatters {
    private val czech = Locale("cs", "CZ")
    private val symbols = DecimalFormatSymbols(czech)

    private fun pattern(p: String) = DecimalFormat(p, symbols).apply { roundingMode = RoundingMode.HALF_UP }

    /** 12 345,67 Kč / 1 234,50 € */
    fun money(value: BigDecimal, currency: Currency = Currency.BASE, decimals: Int = 2): String {
        val number = pattern(if (decimals == 0) "#,##0" else "#,##0." + "0".repeat(decimals)).format(value)
        return "$number ${currency.symbol}"
    }

    /** Kompaktní formát pro velké částky v grafech: 1,2 mil. Kč */
    fun moneyCompact(value: BigDecimal, currency: Currency = Currency.BASE): String {
        val abs = value.abs()
        return when {
            abs >= BigDecimal(1_000_000) -> pattern("#,##0.0").format(value.divide(BigDecimal(1_000_000))) + " mil. ${currency.symbol}"
            abs >= BigDecimal(10_000) -> pattern("#,##0").format(value.divide(BigDecimal(1_000))) + " tis. ${currency.symbol}"
            else -> money(value, currency, 0)
        }
    }

    /** Se znaménkem: +1 234,00 Kč / −56,10 € */
    fun signedMoney(value: BigDecimal, currency: Currency = Currency.BASE): String {
        val sign = when (value.signum()) { 1 -> "+"; -1 -> "−"; else -> "" }
        return sign + money(value.abs(), currency)
    }

    /** Se znaménkem: +4,25 % */
    fun signedPercent(value: Double): String {
        val sign = when { value > 0.0049 -> "+"; value < -0.0049 -> "−"; else -> "" }
        return sign + pattern("0.00").format(abs(value)) + " %"
    }

    /** Podíl 0.0–1.0 jako "12,4 %" */
    fun share(fraction: Double): String = pattern("0.0").format(fraction * 100) + " %"

    /** Počet kusů bez zbytečných nul: 1,972 / 18 */
    fun quantity(value: BigDecimal): String {
        val clean = value.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }
        return pattern("#,##0.########").format(clean)
    }

    fun price(value: BigDecimal, currency: Currency): String {
        // Drobné ceny (frakce, krypto) zobrazíme přesněji.
        val decimals = if (value.abs() < BigDecimal.ONE && value.signum() != 0) 4 else 2
        return money(value, currency, decimals)
    }

    private val dateFormat = DateTimeFormatter.ofPattern("d. M. yyyy", czech)
    private val dateTimeFormat = DateTimeFormatter.ofPattern("d. M. yyyy  HH:mm", czech)
    private val shortDate = DateTimeFormatter.ofPattern("d. M.", czech)

    fun date(value: LocalDateTime): String = value.format(dateFormat)
    fun dateTime(value: LocalDateTime): String = value.format(dateTimeFormat)
    fun shortDate(value: LocalDateTime): String = value.format(shortDate)

    /** Parsování uživatelského vstupu – akceptuje čárku, tečku i mezery. */
    fun parseInput(raw: String): BigDecimal? =
        raw.replace(Regex("[\\s ]"), "").replace(',', '.').toBigDecimalOrNull()
}

/** Lidsky čitelné názvy kategorií (prezentační záležitost, doména zůstává bez textů). */
val AssetCategory.label: String
    get() = when (this) {
        AssetCategory.STOCK -> "Akcie"
        AssetCategory.ETF -> "ETF"
        AssetCategory.CRYPTO -> "Krypto"
        AssetCategory.BOND -> "Dluhopisy"
        AssetCategory.COMMODITY -> "Komodity"
        AssetCategory.OTHER -> "Ostatní"
    }
