package cz.tomasjanicek.investment_tracker.domain.usecase

import cz.tomasjanicek.investment_tracker.domain.importer.ImportedPosition
import cz.tomasjanicek.investment_tracker.domain.model.AssetCategory
import cz.tomasjanicek.investment_tracker.domain.model.AssetDefinitionDomainModel
import cz.tomasjanicek.investment_tracker.domain.repository.PortfolioRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Zapíše potvrzený náhled importu do portfolia.
 *
 * Každá řádka tabulky se uloží jako:
 * 1. definice aktiva (název, měna, burza, poznámka) – existující kategorie zůstává,
 * 2. jedna nákupní transakce za průměrnou nákupní cenu,
 * 3. cenový bod (aby dashboard nezačínal na nule, dokud uživatel nezadá aktuální cenu).
 */
class ImportPortfolioUseCase @Inject constructor(
    private val repository: PortfolioRepository
) {
    /**
     * @param replaceExisting Pokud `true`, nejprve smaže historii transakcí a cen
     * u importovaných tickerů – opakovaný import tak nezdvojí pozice.
     * @return Počet importovaných pozic.
     */
    suspend operator fun invoke(
        positions: List<ImportedPosition>,
        replaceExisting: Boolean,
        fallbackDate: LocalDate = LocalDate.now()
    ): Int {
        if (replaceExisting) {
            positions.map { it.ticker }.distinct().forEach { repository.clearAssetHistory(it) }
        }

        positions.forEach { position ->
            val existing = repository.getAssetDefinition(position.ticker)
            repository.upsertAssetDefinition(
                AssetDefinitionDomainModel(
                    ticker = position.ticker,
                    name = position.name,
                    currency = position.currency,
                    category = existing?.category ?: AssetCategory.STOCK,
                    exchange = position.exchange ?: existing?.exchange,
                    note = position.note ?: existing?.note
                )
            )

            val timestamp = LocalDateTime.of(position.purchaseDate ?: fallbackDate, LocalTime.NOON)
            repository.addTransaction(
                ticker = position.ticker,
                type = "BUY",
                quantity = position.quantity,
                price = position.pricePerUnit,
                timestamp = timestamp
            )
            repository.addAssetPrice(position.ticker, position.pricePerUnit, timestamp)
        }
        return positions.size
    }
}
