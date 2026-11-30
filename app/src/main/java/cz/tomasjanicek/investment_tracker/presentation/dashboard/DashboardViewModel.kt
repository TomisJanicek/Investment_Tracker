package cz.tomasjanicek.investment_tracker.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.tomasjanicek.investment_tracker.domain.model.AllocationSliceDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.AssetCategory
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.domain.model.PortfolioDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.PositionDomainModel
import cz.tomasjanicek.investment_tracker.domain.usecase.GetPortfolioUseCase
import cz.tomasjanicek.investment_tracker.domain.usecase.RefreshPricesUseCase
import cz.tomasjanicek.investment_tracker.ui.common.label
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

/**
 * ViewModel spravující stav a logiku obrazovky Dashboard.
 * Implementuje MVI pattern – transformuje byznys data z [GetPortfolioUseCase]
 * na [DashboardUiState] připravený pro vykreslení v UI.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getPortfolioUseCase: GetPortfolioUseCase,
    private val refreshPricesUseCase: RefreshPricesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))

    /**
     * Kombinovaný reaktivní stream dat.
     * Lokální stav (filtry, řazení, hledání) + doménový model portfolia.
     */
    val uiState: StateFlow<DashboardUiState> = combine(
        _uiState,
        getPortfolioUseCase()
    ) { localState, portfolio ->
        reduce(localState, portfolio)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )

    init {
        refreshPrices()
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.RefreshPrices -> refreshPrices()
            is DashboardAction.OnAllocationModeChanged -> _uiState.update { it.copy(allocationMode = action.mode) }
            is DashboardAction.OnCategorySelected -> _uiState.update { it.copy(selectedCategory = action.category) }
            is DashboardAction.OnSortOrderChanged -> _uiState.update { it.copy(sortOrder = action.order) }
            is DashboardAction.OnSearchQueryChanged -> _uiState.update { it.copy(searchQuery = action.query) }
            DashboardAction.OnToggleSearch -> _uiState.update {
                it.copy(isSearchVisible = !it.isSearchVisible, searchQuery = "")
            }
            else -> Unit // Navigační akce zpracovává NavHost
        }
    }

    private fun reduce(local: DashboardUiState, portfolio: PortfolioDomainModel): DashboardUiState {
        val allAssets = portfolio.positions.mapIndexed { index, position -> position.toUi(index) }
        val categories = allAssets.map { it.category }.distinct().sortedBy { it.ordinal }
        // Pokud vybraná kategorie zmizela (např. po smazání), filtr se zruší.
        val category = local.selectedCategory?.takeIf { it in categories }

        val query = local.searchQuery.trim()
        val visible = allAssets
            .filter { category == null || it.category == category }
            .filter {
                query.isEmpty() || it.name.contains(query, ignoreCase = true) ||
                    it.ticker.contains(query, ignoreCase = true) ||
                    it.exchange?.contains(query, ignoreCase = true) == true
            }
            .let { list ->
                when (local.sortOrder) {
                    SortOrder.VALUE -> list.sortedByDescending { it.totalValueBase }
                    SortOrder.PROFIT -> list.sortedByDescending { it.profitLossPercentage }
                    SortOrder.NAME -> list.sortedBy { it.name.lowercase() }
                }
            }

        val ranked = allAssets.filter { it.totalValueBase > BigDecimal.ZERO }
        return local.copy(
            isLoading = false,
            totalValue = portfolio.totalValue,
            totalInvested = portfolio.totalInvested,
            totalProfitLoss = portfolio.totalProfitLoss,
            totalRealizedProfit = portfolio.totalRealizedProfit,
            percentageChange = portfolio.percentageChange,
            assets = visible,
            positionCount = allAssets.size,
            bestPerformer = ranked.maxByOrNull { it.profitLossPercentage }.takeIf { ranked.size > 1 },
            worstPerformer = ranked.minByOrNull { it.profitLossPercentage }.takeIf { ranked.size > 1 },
            allocation = allocationFor(local.allocationMode, portfolio),
            foreignRates = portfolio.positions.map { it.asset.currency }.distinct()
                .filter { it != Currency.BASE }
                .sortedBy { it.ordinal }
                .map { it to portfolio.exchangeRates.rateOf(it) },
            availableCategories = categories,
            selectedCategory = category
        )
    }

    private fun allocationFor(mode: AllocationMode, portfolio: PortfolioDomainModel): List<AllocationUiModel> =
        when (mode) {
            AllocationMode.POSITIONS -> {
                // Top 6 pozic + zbytek sloučený do "Ostatní", aby graf zůstal čitelný.
                val top = portfolio.positions.take(MAX_SLICES)
                val rest = portfolio.positions.drop(MAX_SLICES)
                top.mapIndexed { i, p -> AllocationUiModel(p.asset.ticker, p.asset.name, p.valueBase, p.weight, colorIndex = i) } +
                    if (rest.isEmpty()) emptyList() else listOf(
                        AllocationUiModel(
                            key = OTHER_KEY,
                            label = "Ostatní (${rest.size})",
                            valueBase = rest.fold(BigDecimal.ZERO) { acc, p -> acc.add(p.valueBase) },
                            share = rest.sumOf { it.weight },
                            colorIndex = -1
                        )
                    )
            }
            AllocationMode.CURRENCY -> portfolio.allocationByCurrency.mapIndexed { i, slice ->
                slice.toUi(label = Currency.fromCode(slice.key).let { c -> "${c.code} (${c.symbol})" }, index = i)
            }
            AllocationMode.CATEGORY -> portfolio.allocationByCategory.mapIndexed { i, slice ->
                slice.toUi(label = AssetCategory.fromStorage(slice.key).label, index = i)
            }
        }

    private fun AllocationSliceDomainModel.toUi(label: String, index: Int) =
        AllocationUiModel(key = key, label = label, valueBase = valueBase, share = share, colorIndex = index)

    private fun PositionDomainModel.toUi(rank: Int) = AssetUiModel(
        ticker = asset.ticker,
        name = asset.name,
        currency = asset.currency,
        category = asset.category,
        exchange = asset.exchange,
        currentPrice = asset.currentPrice,
        totalQuantity = asset.totalQuantity,
        totalValue = asset.currentValue,
        totalValueBase = valueBase,
        profitLossBase = profitLossBase,
        profitLossPercentage = profitLossPercentage,
        weight = weight,
        colorIndex = rank
    )

    private fun refreshPrices() {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            try {
                refreshPricesUseCase()
            } catch (e: Exception) {
                // Propagace chyby do UI stavu pro zobrazení uživatelské notifikace
                _uiState.update {
                    it.copy(errorMessage = "Aktualizace cen selhala. Data mohou být neaktuální.")
                }
            }
        }
    }

    companion object {
        const val OTHER_KEY = "__other__"
        private const val MAX_SLICES = 6
    }
}
