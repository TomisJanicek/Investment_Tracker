package cz.tomasjanicek.investment_tracker.presentation.import_portfolio

import cz.tomasjanicek.investment_tracker.domain.importer.ImportIssue
import cz.tomasjanicek.investment_tracker.domain.importer.ImportedPosition
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import java.math.BigDecimal

data class ImportUiState(
    val inputText: String = "",
    val positions: List<ImportedPosition> = emptyList(),
    val issues: List<ImportIssue> = emptyList(),
    /** Součet investovaných částek po měnách (náhled). */
    val totalsByCurrency: List<Pair<Currency, BigDecimal>> = emptyList(),
    val hasPreview: Boolean = false,
    val replaceExisting: Boolean = true,
    val isWorking: Boolean = false,
    val isSuccess: Boolean = false,
    val importedCount: Int = 0,
    val errorMessage: String? = null
) {
    val canImport: Boolean get() = hasPreview && positions.isNotEmpty() && !isWorking && !isSuccess
}
