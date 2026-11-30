package cz.tomasjanicek.investment_tracker.domain.calculation

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDateTime

/**
 * Čistá doménová logika pro výpočet stavu pozice z historie transakcí.
 *
 * Používá metodu **průměrné nákupní ceny** (average cost):
 * - nákup zvyšuje počet kusů i pořizovací hodnotu,
 * - prodej snižuje pořizovací hodnotu o průměrnou cenu × prodané kusy
 *   a rozdíl oproti prodejní ceně připisuje do realizovaného zisku.
 */
object PositionCalculator {

    data class Trade(
        val type: String,
        val quantity: BigDecimal,
        val price: BigDecimal,
        val timestamp: LocalDateTime
    )

    data class Result(
        val quantity: BigDecimal,
        val costBasis: BigDecimal,
        val realizedProfit: BigDecimal
    ) {
        val averagePrice: BigDecimal
            get() = if (quantity > BigDecimal.ZERO) {
                costBasis.divide(quantity, MathContext.DECIMAL64)
            } else BigDecimal.ZERO
    }

    fun calculate(trades: List<Trade>): Result {
        var quantity = BigDecimal.ZERO
        var cost = BigDecimal.ZERO
        var realized = BigDecimal.ZERO

        // Pořadí transakcí je pro average cost klíčové – vždy chronologicky.
        for (trade in trades.sortedBy { it.timestamp }) {
            when (trade.type) {
                BUY -> {
                    quantity = quantity.add(trade.quantity)
                    cost = cost.add(trade.quantity.multiply(trade.price))
                }
                SELL -> {
                    if (quantity <= BigDecimal.ZERO) continue
                    val sold = trade.quantity.min(quantity)
                    val avg = cost.divide(quantity, MathContext.DECIMAL64)
                    val soldCost = avg.multiply(sold)
                    realized = realized.add(trade.price.multiply(sold).subtract(soldCost))
                    cost = cost.subtract(soldCost).max(BigDecimal.ZERO)
                    quantity = quantity.subtract(sold)
                }
            }
        }
        if (quantity.signum() == 0) cost = BigDecimal.ZERO

        return Result(
            quantity = quantity.stripTrailingZerosSafe(),
            costBasis = cost.setScale(SCALE, RoundingMode.HALF_UP),
            realizedProfit = realized.setScale(SCALE, RoundingMode.HALF_UP)
        )
    }

    /** Bez zbytečných nul, ale nikdy se zápornou škálou (20 ne 2E+1). */
    private fun BigDecimal.stripTrailingZerosSafe(): BigDecimal =
        if (signum() == 0) BigDecimal.ZERO else stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }

    const val BUY = "BUY"
    const val SELL = "SELL"
    private const val SCALE = 6
}
