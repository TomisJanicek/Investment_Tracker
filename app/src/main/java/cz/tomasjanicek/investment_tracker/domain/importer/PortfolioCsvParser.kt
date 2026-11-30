package cz.tomasjanicek.investment_tracker.domain.importer

import cz.tomasjanicek.investment_tracker.domain.model.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Jedna pozice načtená z tabulky (CSV soubor nebo data zkopírovaná ze sheetu).
 */
data class ImportedPosition(
    val lineNumber: Int,
    val ticker: String,
    val name: String,
    val exchange: String?,
    val currency: Currency,
    val quantity: BigDecimal,
    val investedAmount: BigDecimal,
    val pricePerUnit: BigDecimal,
    /** `null`, pokud datum v tabulce chybí nebo není datum (např. "Více nákupů"). */
    val purchaseDate: LocalDate?,
    val note: String?
)

data class ImportIssue(val lineNumber: Int, val message: String)

data class PortfolioImportPreview(
    val positions: List<ImportedPosition>,
    val issues: List<ImportIssue>
) {
    val isEmpty: Boolean get() = positions.isEmpty()
}

/**
 * Čistý (pure Kotlin) parser tabulky portfolia.
 *
 * Podporuje:
 * - oddělovače `;`, `,` a tabulátor (kopírování buněk přímo ze sheetu),
 * - uvozovky dle RFC 4180,
 * - desetinnou čárku i tečku, mezery jako oddělovač tisíců,
 * - české i anglické názvy sloupců (hlavička se páruje bez diakritiky).
 *
 * Povinné sloupce: ticker + počet kusů + (investovaná částka NEBO průměrná nákupní cena).
 */
class PortfolioCsvParser {

    fun parse(raw: String): PortfolioImportPreview {
        val lines = raw.replace("﻿", "")
            .lines()
            .withIndex()
            .filter { it.value.isNotBlank() }
        if (lines.isEmpty()) {
            return PortfolioImportPreview(emptyList(), listOf(ImportIssue(0, "Vstup je prázdný.")))
        }

        val headerLine = lines.first()
        val delimiter = detectDelimiter(headerLine.value)
        val header = splitLine(headerLine.value, delimiter).map { normalize(it) }
        val columns = resolveColumns(header)

        val missing = buildList {
            if (columns[Column.TICKER] == null) add("Ticker")
            if (columns[Column.QUANTITY] == null) add("Počet kusů")
            if (columns[Column.INVESTED] == null && columns[Column.AVG_PRICE] == null) {
                add("Investovaná částka nebo Prům. nákupní cena")
            }
        }
        if (missing.isNotEmpty()) {
            return PortfolioImportPreview(
                emptyList(),
                listOf(ImportIssue(headerLine.index + 1, "Chybí sloupce: ${missing.joinToString()}"))
            )
        }

        val positions = mutableListOf<ImportedPosition>()
        val issues = mutableListOf<ImportIssue>()

        for ((index, line) in lines.drop(1)) {
            val lineNumber = index + 1
            val cells = splitLine(line, delimiter)
            fun cell(column: Column): String? =
                columns[column]?.let { cells.getOrNull(it) }?.trim()?.takeIf { it.isNotEmpty() }

            val ticker = cell(Column.TICKER)?.uppercase()
            if (ticker == null) {
                issues += ImportIssue(lineNumber, "Chybí ticker – řádek přeskočen.")
                continue
            }

            val quantity = parseNumber(cell(Column.QUANTITY))
            if (quantity == null || quantity <= BigDecimal.ZERO) {
                issues += ImportIssue(lineNumber, "$ticker: neplatný počet kusů.")
                continue
            }

            val invested = parseNumber(cell(Column.INVESTED))
            val avgPrice = parseNumber(cell(Column.AVG_PRICE))
            val pricePerUnit = when {
                invested != null && invested > BigDecimal.ZERO ->
                    invested.divide(quantity, MathContext.DECIMAL64)
                avgPrice != null && avgPrice > BigDecimal.ZERO -> avgPrice
                else -> null
            }
            if (pricePerUnit == null) {
                issues += ImportIssue(lineNumber, "$ticker: chybí investovaná částka i nákupní cena.")
                continue
            }
            val investedAmount = invested?.takeIf { it > BigDecimal.ZERO }
                ?: pricePerUnit.multiply(quantity, MathContext.DECIMAL64)

            val rawCurrency = cell(Column.CURRENCY)
            val currency = Currency.fromCodeOrNull(rawCurrency)
            if (rawCurrency != null && currency == null) {
                issues += ImportIssue(lineNumber, "$ticker: neznámá měna \"$rawCurrency\", použita CZK.")
            }

            val rawDate = cell(Column.DATE)
            val date = parseDate(rawDate)

            positions += ImportedPosition(
                lineNumber = lineNumber,
                ticker = ticker,
                name = cell(Column.NAME) ?: ticker,
                exchange = cell(Column.EXCHANGE),
                currency = currency ?: Currency.BASE,
                quantity = quantity,
                investedAmount = investedAmount,
                pricePerUnit = pricePerUnit,
                purchaseDate = date,
                note = cell(Column.NOTE)
            )
        }

        val duplicates = positions.groupBy { it.ticker }.filterValues { it.size > 1 }.keys
        duplicates.forEach { ticker ->
            issues += ImportIssue(0, "$ticker je v tabulce vícekrát – každý řádek se uloží jako samostatný nákup.")
        }

        return PortfolioImportPreview(positions, issues)
    }

    // --- Hlavička ---

    private enum class Column { TICKER, NAME, EXCHANGE, CURRENCY, QUANTITY, INVESTED, AVG_PRICE, DATE, NOTE }

    private val aliases: Map<Column, List<String>> = mapOf(
        Column.TICKER to listOf("ticker", "isin", "symbol"),
        Column.NAME to listOf("nazev firmy", "nazev", "firma", "name", "company"),
        Column.EXCHANGE to listOf("burza", "broker", "exchange", "trh"),
        Column.CURRENCY to listOf("mena", "currency"),
        Column.QUANTITY to listOf("pocet kusu", "pocet", "kusy", "ks", "quantity", "shares"),
        Column.INVESTED to listOf("investovana castka", "investovano", "investice", "invested", "cost"),
        Column.AVG_PRICE to listOf(
            "prum. nakupni cena", "prum nakupni cena", "prumerna nakupni cena",
            "nakupni cena", "avg price", "average price", "price"
        ),
        Column.DATE to listOf("datum nakupu", "datum", "date"),
        Column.NOTE to listOf("poznamka", "note", "notes")
    )

    private fun resolveColumns(header: List<String>): Map<Column, Int> {
        val result = mutableMapOf<Column, Int>()
        for ((column, names) in aliases) {
            // Přesná shoda má přednost před "začíná na" (např. "datum" vs "datum nakupu").
            val exact = header.indexOfFirst { it in names }
            val index = if (exact >= 0) exact else header.indexOfFirst { h -> names.any { h.startsWith(it) } }
            if (index >= 0 && index !in result.values) result[column] = index
        }
        return result
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.trim().trim('"'), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .replace(Regex("\\s+"), " ")

    // --- Řádky ---

    private fun detectDelimiter(header: String): Char = listOf('\t', ';', ',')
        .maxBy { d -> header.count { it == d } }

    private fun splitLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && line.getOrNull(i + 1) == '"' -> { current.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == delimiter && !inQuotes -> { cells += current.toString(); current.clear() }
                else -> current.append(c)
            }
            i++
        }
        cells += current.toString()
        return cells
    }

    // --- Hodnoty ---

    internal fun parseNumber(raw: String?): BigDecimal? {
        if (raw.isNullOrBlank()) return null
        var value = raw.replace(Regex("[\\s  ]"), "")
            .replace(Regex("[^0-9,.\\-]"), "")
        if (value.isEmpty() || value == "-") return null

        val lastComma = value.lastIndexOf(',')
        val lastDot = value.lastIndexOf('.')
        value = when {
            lastComma >= 0 && lastDot >= 0 -> {
                // Pozdější oddělovač je desetinný, druhý je oddělovač tisíců.
                if (lastComma > lastDot) value.replace(".", "").replace(',', '.')
                else value.replace(",", "")
            }
            value.count { it == ',' } > 1 -> value.replace(",", "")
            value.count { it == '.' } > 1 -> value.replace(".", "")
            else -> value.replace(',', '.')
        }
        return value.toBigDecimalOrNull()
    }

    private val dateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("d. M. yyyy"),
        DateTimeFormatter.ofPattern("M/d/yyyy")
    )

    internal fun parseDate(raw: String?): LocalDate? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        for (format in dateFormats) {
            try {
                return LocalDate.parse(value, format)
            } catch (_: DateTimeParseException) {
                // zkusíme další formát
            }
        }
        return null
    }
}
