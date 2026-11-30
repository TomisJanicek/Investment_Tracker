package cz.tomasjanicek.investment_tracker.data.repository

import cz.tomasjanicek.investment_tracker.data.local.dao.PortfolioDao
import cz.tomasjanicek.investment_tracker.data.local.entity.AssetEntity
import cz.tomasjanicek.investment_tracker.data.local.entity.AssetPriceEntity
import cz.tomasjanicek.investment_tracker.data.local.entity.TransactionEntity
import cz.tomasjanicek.investment_tracker.domain.calculation.PositionCalculator
import cz.tomasjanicek.investment_tracker.domain.model.*
import cz.tomasjanicek.investment_tracker.domain.repository.PortfolioRepository
import kotlinx.coroutines.flow.*
import java.math.BigDecimal
import java.time.LocalDateTime
import javax.inject.Inject

class PortfolioRepositoryImpl @Inject constructor(
    private val dao: PortfolioDao
) : PortfolioRepository {

    override fun getPrices(): Flow<Map<String, BigDecimal>> {
        return dao.getAllAssetPrices().map { allPrices ->
            allPrices.groupBy { it.ticker }.mapValues { (_, prices) ->
                prices.maxByOrNull { it.timestamp }?.price ?: BigDecimal.ZERO
            }
        }
    }

    override fun getPriceHistory(ticker: String): Flow<List<PricePointDomainModel>> {
        return dao.getPriceHistoryForTicker(ticker.uppercase()).map { entities ->
            entities.map { PricePointDomainModel(it.price, it.timestamp) }
        }
    }

    override fun getAllAssets(): Flow<List<AssetDomainModel>> {
        return combine(
            dao.getAllTransactions(),
            getPrices(),
            dao.getAllAssets()
        ) { transactions, prices, assets ->
            val assetMap = assets.associateBy { it.ticker }

            transactions.groupBy { it.ticker }.map { (ticker, txList) ->
                val entity = assetMap[ticker]
                // Výpočet pozice je čistá doménová logika (average cost) – repozitář jen mapuje data.
                val position = PositionCalculator.calculate(txList.map { it.toTrade() })

                AssetDomainModel(
                    ticker = ticker,
                    name = entity?.name ?: txList.firstOrNull()?.name ?: ticker,
                    currentPrice = prices[ticker] ?: BigDecimal.ZERO,
                    totalQuantity = position.quantity,
                    totalInvested = position.costBasis,
                    currency = Currency.fromCode(entity?.currency),
                    category = AssetCategory.fromStorage(entity?.category),
                    exchange = entity?.exchange,
                    note = entity?.note,
                    realizedProfit = position.realizedProfit
                )
            }.filter { it.totalQuantity > BigDecimal.ZERO }
        }
    }

    override fun getAssetDetails(ticker: String): Flow<AssetDetailDomainModel> {
        val tickerUpper = ticker.uppercase()
        return combine(
            dao.getTransactionsForTicker(tickerUpper),
            getPrices(),
            dao.getAllAssets()
        ) { transactions, prices, assets ->
            val entity = assets.find { it.ticker == tickerUpper }
            val position = PositionCalculator.calculate(transactions.map { it.toTrade() })

            AssetDetailDomainModel(
                ticker = tickerUpper,
                name = entity?.name ?: transactions.firstOrNull()?.name ?: tickerUpper,
                currentPrice = prices[tickerUpper] ?: BigDecimal.ZERO,
                totalQuantity = position.quantity,
                transactions = transactions.map { tx ->
                    TransactionDomainModel(
                        id = tx.id,
                        type = tx.type,
                        quantity = tx.quantity,
                        pricePerShare = tx.pricePerShare,
                        timestamp = tx.timestamp
                    )
                },
                totalInvested = position.costBasis,
                averageBuyPrice = position.averagePrice,
                realizedProfit = position.realizedProfit,
                currency = Currency.fromCode(entity?.currency),
                category = AssetCategory.fromStorage(entity?.category),
                exchange = entity?.exchange,
                note = entity?.note
            )
        }
    }

    override suspend fun addTransaction(
        ticker: String,
        type: String,
        quantity: BigDecimal,
        price: BigDecimal,
        timestamp: LocalDateTime
    ) {
        val tickerUpper = ticker.uppercase()

        // Zjistíme, zda už aktivum máme definované, abychom použili jeho název
        val existingAsset = dao.getAssetByTicker(tickerUpper)
        val name = existingAsset?.name ?: tickerUpper

        // Pokud aktivum neexistuje, vytvoříme ho (automatické založení)
        if (existingAsset == null) {
            dao.upsertAsset(AssetEntity(ticker = tickerUpper, name = name))
        }

        dao.insertTransaction(
            TransactionEntity(
                ticker = tickerUpper,
                name = name,
                type = type,
                quantity = quantity,
                pricePerShare = price,
                timestamp = timestamp
            )
        )
    }

    override suspend fun deleteTransaction(transactionId: Long) {
        dao.deleteTransaction(transactionId)
    }

    override suspend fun addAssetPrice(ticker: String, price: BigDecimal, timestamp: LocalDateTime) {
        dao.insertAssetPrice(
            AssetPriceEntity(
                ticker = ticker.uppercase(),
                price = price,
                timestamp = timestamp
            )
        )
    }

    override suspend fun deleteAssetPrice(ticker: String, timestamp: LocalDateTime) {
        dao.deleteAssetPrice(ticker.uppercase(), timestamp)
    }

    override suspend fun editAssetPrice(
        ticker: String,
        oldTimestamp: LocalDateTime,
        newPrice: BigDecimal,
        newTimestamp: LocalDateTime
    ) {
        dao.updateAssetPrice(ticker.uppercase(), oldTimestamp, newPrice, newTimestamp)
    }

    override fun getAllDefinedAssets(): Flow<List<AssetDefinitionDomainModel>> {
        return dao.getAllAssets().map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun getAssetDefinition(ticker: String): AssetDefinitionDomainModel? =
        dao.getAssetByTicker(ticker.uppercase())?.toDomain()

    override suspend fun upsertAssetDefinition(definition: AssetDefinitionDomainModel) {
        dao.upsertAsset(
            AssetEntity(
                ticker = definition.ticker.uppercase(),
                name = definition.name,
                category = definition.category.name,
                currency = definition.currency.code,
                exchange = definition.exchange,
                note = definition.note
            )
        )
    }

    override suspend fun deleteAssetDefinition(ticker: String) {
        dao.deleteAsset(ticker.uppercase())
    }

    override suspend fun clearAssetHistory(ticker: String) {
        dao.deleteTransactionsForTicker(ticker.uppercase())
        dao.deletePricesForTicker(ticker.uppercase())
    }

    override suspend fun refreshCurrentPrices() {
        // Future API implementation
    }

    private fun TransactionEntity.toTrade() = PositionCalculator.Trade(
        type = type,
        quantity = quantity,
        price = pricePerShare,
        timestamp = timestamp
    )

    private fun AssetEntity.toDomain() = AssetDefinitionDomainModel(
        ticker = ticker,
        name = name,
        currency = Currency.fromCode(currency),
        category = AssetCategory.fromStorage(category),
        exchange = exchange,
        note = note
    )
}
