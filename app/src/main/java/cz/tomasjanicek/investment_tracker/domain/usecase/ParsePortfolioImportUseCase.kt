package cz.tomasjanicek.investment_tracker.domain.usecase

import cz.tomasjanicek.investment_tracker.domain.importer.PortfolioCsvParser
import cz.tomasjanicek.investment_tracker.domain.importer.PortfolioImportPreview
import cz.tomasjanicek.investment_tracker.domain.repository.DocumentRepository
import javax.inject.Inject

/**
 * Načte a rozparsuje tabulku portfolia – buď ze souboru (CSV), nebo z vloženého textu
 * (buňky zkopírované přímo ze sheetu jsou oddělené tabulátorem).
 * Nic neukládá – vrací náhled, který uživatel potvrdí.
 */
class ParsePortfolioImportUseCase @Inject constructor(
    private val documentRepository: DocumentRepository
) {
    private val parser = PortfolioCsvParser()

    fun fromText(text: String): PortfolioImportPreview = parser.parse(text)

    suspend fun fromDocument(uri: String): PortfolioImportPreview =
        parser.parse(documentRepository.readText(uri))
}
