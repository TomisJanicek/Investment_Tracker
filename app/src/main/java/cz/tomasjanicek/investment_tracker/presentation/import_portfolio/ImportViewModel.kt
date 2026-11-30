package cz.tomasjanicek.investment_tracker.presentation.import_portfolio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.tomasjanicek.investment_tracker.domain.importer.PortfolioImportPreview
import cz.tomasjanicek.investment_tracker.domain.usecase.ImportPortfolioUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.ParsePortfolioImportUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Import portfolia ze sheetu: soubor CSV nebo vložené buňky → náhled → potvrzení.
 */
@HiltViewModel
class ImportViewModel @Inject constructor(
    private val parsePortfolioImportUseCase: ParsePortfolioImportUseCase,
    private val importPortfolioUseCase: ImportPortfolioUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<ImportEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: ImportAction) {
        when (action) {
            is ImportAction.OnTextChanged -> _uiState.update { it.copy(inputText = action.text, errorMessage = null) }
            ImportAction.OnParseTextClicked -> applyPreview(parsePortfolioImportUseCase.fromText(_uiState.value.inputText))
            is ImportAction.OnFileSelected -> viewModelScope.launch {
                _uiState.update { it.copy(isWorking = true, errorMessage = null) }
                try {
                    applyPreview(parsePortfolioImportUseCase.fromDocument(action.uri))
                } catch (e: Exception) {
                    _uiState.update { it.copy(errorMessage = "Soubor se nepodařilo načíst: ${e.message}") }
                } finally {
                    _uiState.update { it.copy(isWorking = false) }
                }
            }
            is ImportAction.OnReplaceExistingChanged -> _uiState.update { it.copy(replaceExisting = action.replace) }
            ImportAction.OnClearPreview -> _uiState.update {
                it.copy(hasPreview = false, positions = emptyList(), issues = emptyList(), totalsByCurrency = emptyList())
            }
            ImportAction.OnConfirmImport -> confirmImport()
            ImportAction.OnBackClicked -> viewModelScope.launch { _events.send(ImportEvent.NavigateBack) }
        }
    }

    private fun applyPreview(preview: PortfolioImportPreview) {
        _uiState.update {
            it.copy(
                hasPreview = true,
                positions = preview.positions,
                issues = preview.issues,
                totalsByCurrency = preview.positions
                    .groupBy { p -> p.currency }
                    .map { (currency, list) -> currency to list.fold(BigDecimal.ZERO) { acc, p -> acc.add(p.investedAmount) } }
                    .sortedBy { (currency, _) -> currency.ordinal },
                errorMessage = if (preview.isEmpty) "V datech nebyla nalezena žádná pozice." else null
            )
        }
    }

    private fun confirmImport() {
        val state = _uiState.value
        if (!state.canImport) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, errorMessage = null) }
            try {
                val count = importPortfolioUseCase(state.positions, state.replaceExisting)
                _uiState.update { it.copy(isWorking = false, isSuccess = true, importedCount = count) }
                delay(2000) // Čas na animaci
                _events.send(ImportEvent.NavigateBack)
            } catch (e: Exception) {
                _uiState.update { it.copy(isWorking = false, errorMessage = "Import selhal: ${e.message}") }
            }
        }
    }

    sealed interface ImportEvent {
        data object NavigateBack : ImportEvent
    }
}
