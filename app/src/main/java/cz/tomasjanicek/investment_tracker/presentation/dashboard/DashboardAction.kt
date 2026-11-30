package cz.tomasjanicek.investment_tracker.presentation.dashboard

import cz.tomasjanicek.investment_tracker.domain.model.AssetCategory

sealed interface DashboardAction {
    /**
     * Definuje veškeré uživatelské záměry (intentions) na obrazovce Dashboard.
     * MVI pattern: UI pouze odesílá tyto akce a pasivně reaguje na stav.
     */
    data object RefreshPrices : DashboardAction
    data class OnAssetClicked(val ticker: String) : DashboardAction
    data object OnAddAssetClicked : DashboardAction
    data object OnManagePricesClicked : DashboardAction
    data object OnManageAssetsClicked : DashboardAction
    data object OnSettingsClicked : DashboardAction
    data object OnImportClicked : DashboardAction

    // Lokální ovládání přehledu
    data class OnAllocationModeChanged(val mode: AllocationMode) : DashboardAction
    data class OnCategorySelected(val category: AssetCategory?) : DashboardAction
    data class OnSortOrderChanged(val order: SortOrder) : DashboardAction
    data class OnSearchQueryChanged(val query: String) : DashboardAction
    data object OnToggleSearch : DashboardAction
}
