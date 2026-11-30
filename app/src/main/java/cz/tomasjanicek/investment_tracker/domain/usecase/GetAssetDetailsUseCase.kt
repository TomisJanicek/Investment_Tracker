package cz.tomasjanicek.investment_tracker.domain.usecase

import cz.tomasjanicek.investment_tracker.domain.model.AssetDetailDomainModel
import cz.tomasjanicek.investment_tracker.domain.model.TransactionDomainModel
import cz.tomasjanicek.investment_tracker.domain.repository.PortfolioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use Case pro získání detailních informací o konkrétním investičním aktivu.
 * * Zajišťuje, že uživatelské rozhraní dostane vždy aktuální a správně seřazená data.
 */
class GetAssetDetailsUseCase @Inject constructor(
    private val repository: PortfolioRepository
) {
    /**
     * Vrací [Flow] s detaily aktiva, transakce seřazené od nejnovější
     * podle skutečného času obchodu (ne podle pořadí vložení).
     */
    operator fun invoke(ticker: String): Flow<AssetDetailDomainModel> {
        return repository.getAssetDetails(ticker).map { domainModel ->
            domainModel.copy(
                transactions = domainModel.transactions
                    .sortedWith(compareByDescending<TransactionDomainModel> { it.timestamp }.thenByDescending { it.id })
            )
        }
    }
}
