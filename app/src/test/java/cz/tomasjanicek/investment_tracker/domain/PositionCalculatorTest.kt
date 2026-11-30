package cz.tomasjanicek.investment_tracker.domain

import cz.tomasjanicek.investment_tracker.domain.calculation.PositionCalculator
import cz.tomasjanicek.investment_tracker.domain.calculation.PositionCalculator.Trade
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime

class PositionCalculatorTest {

    private val t0 = LocalDateTime.of(2026, 1, 1, 10, 0)
    private fun buy(q: String, p: String, day: Long) = Trade("BUY", BigDecimal(q), BigDecimal(p), t0.plusDays(day))
    private fun sell(q: String, p: String, day: Long) = Trade("SELL", BigDecimal(q), BigDecimal(p), t0.plusDays(day))
    private fun BigDecimal.r() = setScale(2, RoundingMode.HALF_UP)

    @Test
    fun `average cost after multiple buys`() {
        val r = PositionCalculator.calculate(listOf(buy("10", "100", 0), buy("10", "200", 1)))
        assertEquals(BigDecimal("20"), r.quantity)
        assertEquals(BigDecimal("3000.00"), r.costBasis.r())
        assertEquals(BigDecimal("150.00"), r.averagePrice.r())
    }

    @Test
    fun `sell reduces cost basis by average price, not by sell price`() {
        // Původní implementace odečítala prodejní cenu → zkreslený nákupní základ.
        val r = PositionCalculator.calculate(
            listOf(buy("10", "100", 0), buy("10", "200", 1), sell("5", "300", 2))
        )
        assertEquals(BigDecimal("15"), r.quantity)
        assertEquals(BigDecimal("2250.00"), r.costBasis.r()) // 15 × 150
        assertEquals(BigDecimal("150.00"), r.averagePrice.r())
        assertEquals(BigDecimal("750.00"), r.realizedProfit.r()) // 5 × (300 − 150)
    }

    @Test
    fun `order is chronological regardless of input order`() {
        val r = PositionCalculator.calculate(listOf(sell("1", "50", 5), buy("2", "40", 0)))
        assertEquals(BigDecimal("1"), r.quantity)
        assertEquals(BigDecimal("10.00"), r.realizedProfit.r())
    }

    @Test
    fun `fractional shares from the sheet`() {
        // ERSTE: 1,972 ks za 222,49 €
        val r = PositionCalculator.calculate(listOf(buy("1.972", "112.82454361054768", 0)))
        assertEquals(BigDecimal("222.49"), r.costBasis.r())
    }

    @Test
    fun `selling everything resets cost basis`() {
        val r = PositionCalculator.calculate(listOf(buy("3", "10", 0), sell("3", "12", 1)))
        assertEquals(0, r.quantity.signum())
        assertEquals(0, r.costBasis.signum())
        assertEquals(BigDecimal("6.00"), r.realizedProfit.r())
    }
}
