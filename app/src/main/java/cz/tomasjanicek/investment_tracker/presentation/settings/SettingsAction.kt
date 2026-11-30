package cz.tomasjanicek.investment_tracker.presentation.settings

import cz.tomasjanicek.investment_tracker.domain.model.Currency

sealed interface SettingsAction {
    data class OnRateChanged(val currency: Currency, val value: String) : SettingsAction
    data object OnSaveClicked : SettingsAction
    data object OnBackClicked : SettingsAction
}
