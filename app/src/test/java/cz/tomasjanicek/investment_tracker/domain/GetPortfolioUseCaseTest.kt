package cz.tomasjanicek.investment_tracker.domain

import cz.tomasjanicek.investment_tracker.domain.importer.PortfolioCsvParser
import cz.tomasjanicek.investment_tracker.domain.model.AssetDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.domain.model.ExchangeRatesDomainModel
import cz.tomasjanicek.investment_tracker.domain.repository.PortfolioRepository
import cz.tomasjanicek.investment_tracker.domain.repository.SettingsRepository
import cz.tomasjanicek.investment_tracker.domain.usecase.GetPortfolioUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.math.BigDecimal
import java.math.RoundingMode

class GetPortfolioUseCaseTest {

    // calculatePortfolio je pure function – repozitáře se nevolají.
    private val useCase = GetPortfolioUseCase(unused(), unused())

    private val rates = ExchangeRatesDomainModel(
        mapOf(Currency.CZK to BigDecimal.ONE, Currency.EUR to BigDecimal("24.30"), Currency.USD to BigDecimal("21"))
    )

    private fun BigDecimal.r() = setScale(2, RoundingMode.HALF_UP)

    /** Pozice ze sheetu tak, jak je vytvoří import (aktuální cena = průměrná nákupní). */
    private fun sheetAssets(): List<AssetDomainModel> =
        PortfolioCsvParser().parse(SheetFixtures.SHEET_TSV_CS).positions.map {
            AssetDomainModel(
                ticker = it.ticker,
                name = it.name,
                currentPrice = it.pricePerUnit,
                totalQuantity = it.quantity,
                totalInvested = it.investedAmount,
                currency = it.currency,
                exchange = it.exchange
            )
        }

    @Test
    fun `sheet portfolio is converted to CZK`() {
        val portfolio = useCase.calculatePortfolio(sheetAssets(), rates)

        // 23 020 Kč + 933,49 € × 24,30
        val expected = BigDecimal("23020").add(BigDecimal("933.49").multiply(BigDecimal("24.30")))
        assertEquals(expected.r(), portfolio.totalInvested.r())
        assertEquals(expected.r(), portfolio.totalValue.r())
        assertEquals(BigDecimal("0.00"), portfolio.totalProfitLoss.r())
        assertEquals(13, portfolio.positions.size)

        // Největší pozice je TABAK (17 160 Kč), následuje CSG (5 860 Kč), pak ERSTE (222,49 € ≈ 5 406 Kč)
        assertEquals(listOf("TABAK", "CSG", "AT0000652011"), portfolio.positions.take(3).map { it.asset.ticker })
        assertEquals(1.0, portfolio.positions.sumOf { it.weight }, 1e-9)
    }

    @Test
    fun `currency allocation of the sheet`() {
        val portfolio = useCase.calculatePortfolio(sheetAssets(), rates)
        val byCurrency = portfolio.allocationByCurrency.associate { it.key to it.share }

        val eurBase = 933.49 * 24.30
        assertEquals(eurBase / (23020 + eurBase), byCurrency.getValue("EUR"), 1e-6)
        assertEquals(23020 / (23020 + eurBase), byCurrency.getValue("CZK"), 1e-6)
    }

    @Test
    fun `profit is computed in base currency`() {
        // BMW vzroste o 10 % → zisk 18,954 € × 24,30 Kč
        val assets = sheetAssets().map {
            if (it.ticker == "DE0005190003") it.copy(currentPrice = it.currentPrice.multiply(BigDecimal("1.1"))) else it
        }
        val portfolio = useCase.calculatePortfolio(assets, rates)
        val bmw = portfolio.positions.first { it.asset.ticker == "DE0005190003" }

        assertEquals(10.0, bmw.profitLossPercentage, 0.001)
        assertEquals(BigDecimal("460.58"), bmw.profitLossBase.r())
        assertEquals(BigDecimal("460.58"), portfolio.totalProfitLoss.r())
        assertTrue(portfolio.percentageChange > 0)
    }

    @Test
    fun `empty portfolio`() {
        val portfolio = useCase.calculatePortfolio(emptyList(), rates)
        assertEquals(BigDecimal.ZERO, portfolio.totalValue)
        assertTrue(portfolio.positions.isEmpty())
    }

    private inline fun <reified T> unused(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Neočekávané volání ${method.name}")
        } as T

    @Suppress("unused")
    private val types = listOf(PortfolioRepository::class, SettingsRepository::class)
}
