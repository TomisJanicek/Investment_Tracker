package cz.tomasjanicek.investment_tracker.presentation.settings

import cz.tomasjanicek.investment_tracker.domain.model.Currency
import java.math.BigDecimal

data class SettingsUiState(
    val rates: List<RateUiModel> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val hasChanges: Boolean get() = rates.any { it.isChanged }
    val isValid: Boolean get() = rates.none { it.isInvalid }
}

data class RateUiModel(
    val currency: Currency,
    val input: String,
    val saved: BigDecimal,
    val parsed: BigDecimal?
) {
    val isInvalid: Boolean get() = parsed == null || parsed <= BigDecimal.ZERO
    val isChanged: Boolean get() = parsed != null && parsed.compareTo(saved) != 0
}
