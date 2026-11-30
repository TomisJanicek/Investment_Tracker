package cz.tomasjanicek.investment_tracker.domain

import cz.tomasjanicek.investment_tracker.domain.importer.PortfolioCsvParser
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

class PortfolioCsvParserTest {

    private val parser = PortfolioCsvParser()

    private fun BigDecimal.r(scale: Int = 2) = setScale(scale, RoundingMode.HALF_UP)

    @Test
    fun `sheet copied as TSV with czech formatting is fully parsed`() {
        val preview = parser.parse(SheetFixtures.SHEET_TSV_CS)

        assertEquals(SheetFixtures.POSITIONS, preview.positions.size)
        assertTrue("Neočekávaná upozornění: ${preview.issues}", preview.issues.isEmpty())
        assertSheetTotals(preview.positions)
    }

    @Test
    fun `sheet exported as CSV with raw values gives the same result`() {
        val tsv = parser.parse(SheetFixtures.SHEET_TSV_CS).positions
        val csv = parser.parse(SheetFixtures.SHEET_CSV_EN).positions

        assertEquals(tsv.size, csv.size)
        tsv.zip(csv).forEach { (a, b) ->
            assertEquals(a.ticker, b.ticker)
            assertEquals(a.currency, b.currency)
            assertEquals(0, a.quantity.compareTo(b.quantity))
            assertEquals(0, a.investedAmount.compareTo(b.investedAmount))
        }
        assertSheetTotals(csv)
    }

    @Test
    fun `row details from the sheet are mapped correctly`() {
        val positions = parser.parse(SheetFixtures.SHEET_TSV_CS).positions.associateBy { it.ticker }

        val tabak = positions.getValue("TABAK")
        assertEquals("Philip Morris CR as", tabak.name)
        assertEquals("BCPP", tabak.exchange)
        assertEquals(Currency.CZK, tabak.currency)
        assertEquals(LocalDate.of(2026, 11, 19), tabak.purchaseDate)
        assertEquals(BigDecimal("17160.00"), tabak.pricePerUnit.r())

        // Frakce – cena za kus se dopočítává z investované částky (stejně jako vzorec F/E ve sheetu)
        val erste = positions.getValue("AT0000652011")
        assertEquals(Currency.EUR, erste.currency)
        assertEquals(BigDecimal("1.972"), erste.quantity)
        assertEquals(BigDecimal("112.8245"), erste.pricePerUnit.r(4))
        assertNull("'Více nákupů' není datum", erste.purchaseDate)

        val allianz = positions.getValue("DE0008404005")
        assertEquals(BigDecimal("443.8710"), allianz.pricePerUnit.r(4))

        assertEquals("Jeden obchod čeká na vypořádání", positions.getValue("DE000ENAG999").note)
        assertEquals("ERSTE SMART FRAKCE", positions.getValue("DE0005190003").exchange)
    }

    @Test
    fun `missing required column is reported`() {
        val preview = parser.parse("Ticker;Název\nAAPL;Apple")
        assertTrue(preview.isEmpty)
        assertTrue(preview.issues.single().message.contains("Počet kusů"))
    }

    @Test
    fun `invalid rows are skipped with an issue, valid ones kept`() {
        val preview = parser.parse(
            """
            Ticker;Počet kusů;Investovaná částka;Měna
            AAPL;2;300;USD
            ;1;100;CZK
            BAD;0;100;CZK
            XYZ;1;100;GBP
            """.trimIndent()
        )
        assertEquals(listOf("AAPL", "XYZ"), preview.positions.map { it.ticker })
        assertEquals(Currency.USD, preview.positions.first().currency)
        assertEquals(3, preview.issues.size)
    }

    @Test
    fun `numbers in various formats`() {
        fun assertNumber(expected: String, raw: String) =
            assertEquals(raw, 0, BigDecimal(expected).compareTo(parser.parseNumber(raw)))
        assertNumber("17160", "17 160")
        assertNumber("1234.5", "1.234,50 Kč")
        assertNumber("1234.5", "1,234.50")
        assertNumber("0.062", "0,062")
        assertNumber("1234567", "1,234,567")
        assertNull(parser.parseNumber("Více nákupů"))
    }

    private fun assertSheetTotals(positions: List<cz.tomasjanicek.investment_tracker.domain.importer.ImportedPosition>) {
        val byCurrency = positions.groupBy { it.currency }
            .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, p -> acc.add(p.investedAmount) } }
        assertEquals(BigDecimal(SheetFixtures.INVESTED_CZK).r(), byCurrency.getValue(Currency.CZK).r())
        assertEquals(BigDecimal(SheetFixtures.INVESTED_EUR).r(), byCurrency.getValue(Currency.EUR).r())
        assertEquals(2, positions.count { it.currency == Currency.CZK })
        assertEquals(11, positions.count { it.currency == Currency.EUR })
    }
}
