package cz.tomasjanicek.investment_tracker.presentation.import_portfolio

sealed interface ImportAction {
    data class OnTextChanged(val text: String) : ImportAction
    data class OnFileSelected(val uri: String) : ImportAction
    data object OnParseTextClicked : ImportAction
    data class OnReplaceExistingChanged(val replace: Boolean) : ImportAction
    data object OnConfirmImport : ImportAction
    data object OnClearPreview : ImportAction
    data object OnBackClicked : ImportAction
}
