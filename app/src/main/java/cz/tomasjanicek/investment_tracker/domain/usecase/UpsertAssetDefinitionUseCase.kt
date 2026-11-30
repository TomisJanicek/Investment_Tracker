package cz.tomasjanicek.investment_tracker.domain.usecase

import cz.tomasjanicek.investment_tracker.domain.model.AssetDefinitionDomainModel
import cz.tomasjanicek.investment_tracker.domain.repository.PortfolioRepository
import javax.inject.Inject

class UpsertAssetDefinitionUseCase @Inject constructor(
    private val repository: PortfolioRepository
) {
    suspend operator fun invoke(definition: AssetDefinitionDomainModel) {
        require(definition.ticker.isNotBlank()) { "Ticker nesmí být prázdný." }
        require(definition.name.isNotBlank()) { "Název nesmí být prázdný." }
        repository.upsertAssetDefinition(
            definition.copy(
                ticker = definition.ticker.trim().uppercase(),
                name = definition.name.trim(),
                exchange = definition.exchange?.trim()?.takeIf { it.isNotEmpty() },
                note = definition.note?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }
}
