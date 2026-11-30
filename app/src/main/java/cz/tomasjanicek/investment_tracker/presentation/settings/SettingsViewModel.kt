package cz.tomasjanicek.investment_tracker.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.domain.usecase.GetExchangeRatesUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.UpdateExchangeRateUseCase
import cz.tomasjanicek.investment_tracker.ui.common.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Nastavení směnných kurzů pro přepočet cizoměnových pozic do CZK.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getExchangeRatesUseCase: GetExchangeRatesUseCase,
    private val updateExchangeRateUseCase: UpdateExchangeRateUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<SettingsEvent>()
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            getExchangeRatesUseCase().collect { rates ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        rates = Currency.entries.filter { it != Currency.BASE }.map { currency ->
                            val saved = rates.rateOf(currency)
                            // Rozepsaný (neuložený) vstup uživatele nepřepisujeme.
                            val existing = state.rates.firstOrNull { it.currency == currency }
                            if (existing != null && existing.isChanged) existing.copy(saved = saved)
                            else RateUiModel(
                                currency = currency,
                                input = saved.stripTrailingZeros().toPlainString().replace('.', ','),
                                saved = saved,
                                parsed = saved
                            )
                        }
                    )
                }
            }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnRateChanged -> _uiState.update { state ->
                state.copy(
                    errorMessage = null,
                    rates = state.rates.map {
                        if (it.currency == action.currency) {
                            it.copy(input = action.value, parsed = Formatters.parseInput(action.value))
                        } else it
                    }
                )
            }
            SettingsAction.OnSaveClicked -> save()
            SettingsAction.OnBackClicked -> viewModelScope.launch { _events.send(SettingsEvent.NavigateBack) }
        }
    }

    private fun save() {
        val state = _uiState.value
        if (!state.isValid) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                state.rates.filter { it.isChanged }.forEach { rate ->
                    updateExchangeRateUseCase(rate.currency, requireNotNull(rate.parsed))
                }
                _uiState.update { it.copy(isSaving = false) }
                _events.send(SettingsEvent.Saved)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, errorMessage = e.message) }
            }
        }
    }

    sealed interface SettingsEvent {
        data object NavigateBack : SettingsEvent
        data object Saved : SettingsEvent
    }
}
