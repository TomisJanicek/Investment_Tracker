package cz.tomasjanicek.investment_tracker.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.tomasjanicek.investment_tracker.domain.usecase.DeleteTransactionUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.GetAssetDetailsUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.GetExchangeRatesUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.GetPriceHistoryUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.UpdateAssetPriceUseCase
import cz.tomasjanicek.investment_tracker.ui.common.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

/**
 * ViewModel spravující logiku a stav detailu aktiva.
 * * Využívá [SavedStateHandle] pro injekci navigačních argumentů.
 * * Reaktivně propojuje detail pozice, cenovou historii a směnné kurzy s lokálním UI stavem.
 */
@HiltViewModel
class DetailViewModel @Inject constructor(
    getAssetDetailsUseCase: GetAssetDetailsUseCase,
    getPriceHistoryUseCase: GetPriceHistoryUseCase,
    getExchangeRatesUseCase: GetExchangeRatesUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val updateAssetPriceUseCase: UpdateAssetPriceUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Identifikátor aktiva je předán z navigace
    private val ticker: String = checkNotNull(savedStateHandle["ticker"]) {
        "Ticker nebyl předán do detailu!"
    }

    private val _uiState = MutableStateFlow(DetailUiState(ticker = ticker))

    /**
     * Sjednocený proud dat pro UI.
     * [combine] zajišťuje, že jakákoliv změna v databázi (přidaná transakce, nová cena,
     * změna kurzu) způsobí automatickou aktualizaci všech vypočítaných polí.
     */
    val uiState: StateFlow<DetailUiState> = combine(
        _uiState,
        getAssetDetailsUseCase(ticker),
        getPriceHistoryUseCase(ticker),
        getExchangeRatesUseCase()
    ) { localState, details, history, rates ->
        val value = details.currentPrice.multiply(details.totalQuantity)
        val profit = value.subtract(details.totalInvested)
        localState.copy(
            name = details.name,
            currency = details.currency,
            category = details.category,
            exchange = details.exchange,
            note = details.note,
            currentPrice = details.currentPrice,
            totalQuantity = details.totalQuantity,
            totalValue = value,
            totalValueBase = rates.toBase(value, details.currency),
            totalInvested = details.totalInvested,
            averageBuyPrice = details.averageBuyPrice,
            profitLoss = profit,
            profitLossPercentage = if (details.totalInvested > BigDecimal.ZERO) {
                profit.divide(details.totalInvested, 4, RoundingMode.HALF_UP).multiply(BigDecimal(100)).toDouble()
            } else 0.0,
            realizedProfit = details.realizedProfit,
            // Pro graf chronologicky (repozitář vrací od nejnovějšího)
            priceHistory = history.sortedBy { it.timestamp }.map { PricePointUiModel(it.price, it.timestamp) },
            transactions = details.transactions.map { tx ->
                TransactionUiModel(
                    id = tx.id,
                    type = tx.type,
                    quantity = tx.quantity,
                    pricePerShare = tx.pricePerShare,
                    totalPrice = tx.total,
                    dateFormatted = Formatters.dateTime(tx.timestamp)
                )
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DetailUiState(ticker = ticker, name = "Načítání...")
    )

    fun onAction(action: DetailAction) {
        when (action) {
            is DetailAction.OnDeleteTransaction -> _uiState.update {
                it.copy(pendingDelete = uiState.value.transactions.firstOrNull { tx -> tx.id == action.id })
            }
            DetailAction.OnDeleteDismissed -> _uiState.update { it.copy(pendingDelete = null) }
            DetailAction.OnDeleteConfirmed -> {
                val id = _uiState.value.pendingDelete?.id ?: return
                _uiState.update { it.copy(pendingDelete = null) }
                executeDeleteTransaction(id)
            }
            DetailAction.OnShowPriceSheet -> _uiState.update {
                it.copy(
                    isPriceSheetVisible = true,
                    priceError = null,
                    priceInput = uiState.value.currentPrice.takeIf { p -> p > BigDecimal.ZERO }
                        ?.stripTrailingZeros()?.toPlainString()?.replace('.', ',') ?: ""
                )
            }
            is DetailAction.OnPriceInputChanged -> _uiState.update { it.copy(priceInput = action.price, priceError = null) }
            DetailAction.OnDismissPriceSheet -> _uiState.update { it.copy(isPriceSheetVisible = false) }
            DetailAction.OnPriceSaveClicked -> savePrice()
            else -> Unit
        }
    }

    private fun savePrice() {
        val price = Formatters.parseInput(_uiState.value.priceInput)
        if (price == null || price <= BigDecimal.ZERO) {
            _uiState.update { it.copy(priceError = "Zadej kladnou cenu.") }
            return
        }
        viewModelScope.launch {
            try {
                updateAssetPriceUseCase(ticker, price)
                _uiState.update { it.copy(isPriceSheetVisible = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(priceError = e.message) }
            }
        }
    }

    private fun executeDeleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            deleteTransactionUseCase(transactionId)
        }
    }
}
