package cz.tomasjanicek.investment_tracker.presentation.detail

/**
 * Definuje uživatelské akce pro obrazovku detailu aktiva.
 * MVI: Představuje vstupní bod pro veškerou interakci uživatele s tímto modulem.
 */
sealed interface DetailAction {
    data object OnBackClicked : DetailAction
    data object OnAddTransactionClicked : DetailAction

    /** Požadavek na smazání – zobrazí potvrzovací dialog. */
    data class OnDeleteTransaction(val id: Long) : DetailAction
    data object OnDeleteConfirmed : DetailAction
    data object OnDeleteDismissed : DetailAction

    // Rychlá aktualizace aktuální ceny
    data object OnShowPriceSheet : DetailAction
    data class OnPriceInputChanged(val price: String) : DetailAction
    data object OnPriceSaveClicked : DetailAction
    data object OnDismissPriceSheet : DetailAction
}
