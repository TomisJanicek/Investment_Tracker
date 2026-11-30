package cz.tomasjanicek.investment_tracker.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.ui.common.Formatters
import cz.tomasjanicek.investment_tracker.ui.common.PriceLineChart
import cz.tomasjanicek.investment_tracker.ui.common.ProfitChip
import cz.tomasjanicek.investment_tracker.ui.common.SectionHeader
import cz.tomasjanicek.investment_tracker.ui.common.StatTile
import cz.tomasjanicek.investment_tracker.ui.common.Tag
import cz.tomasjanicek.investment_tracker.ui.common.label
import cz.tomasjanicek.investment_tracker.ui.common.profitColor
import cz.tomasjanicek.investment_tracker.ui.theme.finance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    state: DetailUiState,
    onAction: (DetailAction) -> Unit,
    modifier: Modifier = Modifier
) {
    state.pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { onAction(DetailAction.OnDeleteDismissed) },
            icon = { Icon(Icons.Default.Delete, contentDescription = null) },
            title = { Text("Smazat transakci?") },
            text = {
                Text(
                    "${if (tx.type == "BUY") "Nákup" else "Prodej"} ${Formatters.quantity(tx.quantity)} ks " +
                        "za ${Formatters.price(tx.pricePerShare, state.currency)} ze dne ${tx.dateFormatted}. " +
                        "Pozice se přepočítá."
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(DetailAction.OnDeleteConfirmed) }) {
                    Text("Smazat", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(DetailAction.OnDeleteDismissed) }) { Text("Zrušit") }
            }
        )
    }

    if (state.isPriceSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { onAction(DetailAction.OnDismissPriceSheet) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            PriceSheetContent(state, onAction)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = state.ticker,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(DetailAction.OnBackClicked) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zpět")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAction(DetailAction.OnAddTransactionClicked) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Přidat transakci") },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        },
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { AssetOverviewCard(state = state, onUpdatePrice = { onAction(DetailAction.OnShowPriceSheet) }) }

            item { PositionStats(state) }

            if (state.priceHistory.isNotEmpty()) {
                item { PriceHistoryCard(state) }
            }

            if (!state.note.isNullOrBlank()) {
                item { NoteCard(state.note) }
            }

            item {
                SectionHeader(title = "Historie transakcí")
            }

            if (state.transactions.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Zatím žádné transakce",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(state.transactions, key = { it.id }) { transaction ->
                    TransactionItem(
                        transaction = transaction,
                        currency = state.currency,
                        onDelete = { onAction(DetailAction.OnDeleteTransaction(transaction.id)) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
fun AssetOverviewCard(state: DetailUiState, onUpdatePrice: () -> Unit) {
    val finance = MaterialTheme.finance
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = finance.heroStart),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(state.category.label, color = finance.onHero)
                Tag(state.currency.code, color = finance.onHero)
                state.exchange?.let { Tag(it, color = finance.onHero) }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "Hodnota pozice",
                style = MaterialTheme.typography.labelLarge,
                color = finance.onHero.copy(alpha = 0.75f)
            )
            Text(
                text = Formatters.money(state.totalValue, state.currency),
                style = MaterialTheme.typography.displaySmall,
                color = finance.heroAccent,
                maxLines = 1
            )
            if (state.currency != Currency.BASE) {
                Text(
                    text = "≈ ${Formatters.money(state.totalValueBase)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = finance.onHero.copy(alpha = 0.7f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfitChip(state.profitLossPercentage, onDark = true)
                Spacer(Modifier.width(10.dp))
                Text(
                    Formatters.signedMoney(state.profitLoss, state.currency),
                    style = MaterialTheme.typography.titleSmall,
                    color = profitColor(state.profitLossPercentage, onDark = true)
                )
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = finance.onHero.copy(alpha = 0.12f))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aktuální cena", style = MaterialTheme.typography.labelSmall, color = finance.onHero.copy(alpha = 0.6f))
                    Text(
                        Formatters.price(state.currentPrice, state.currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = finance.onHero
                    )
                }
                FilledTonalButton(
                    onClick = onUpdatePrice,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = finance.onHero.copy(alpha = 0.12f),
                        contentColor = finance.onHero
                    )
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aktualizovat")
                }
            }
        }
    }
}

@Composable
private fun PositionStats(state: DetailUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = "Počet kusů",
                value = Formatters.quantity(state.totalQuantity),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Prům. nákupní cena",
                value = Formatters.price(state.averageBuyPrice, state.currency),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = "Investováno",
                value = Formatters.money(state.totalInvested, state.currency),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Realizovaný zisk",
                value = Formatters.signedMoney(state.realizedProfit, state.currency),
                valueColor = when (state.realizedProfit.signum()) {
                    1 -> MaterialTheme.finance.profit
                    -1 -> MaterialTheme.finance.loss
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PriceHistoryCard(state: DetailUiState) {
    val values = state.priceHistory.map { it.price.toFloat() }
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.card),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Vývoj ceny", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(
                    "${state.priceHistory.size} záznamů",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
            PriceLineChart(
                values = values,
                referenceValue = state.averageBuyPrice.takeIf { state.hasPosition }?.toFloat(),
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Text(
                    Formatters.shortDate(state.priceHistory.first().timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    Formatters.shortDate(state.priceHistory.last().timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.hasPosition) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Přerušovaná čára = průměrná nákupní cena",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NoteCard(note: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(
                Icons.Outlined.StickyNote2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.width(12.dp))
            Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun PriceSheetContent(state: DetailUiState, onAction: (DetailAction) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Aktuální cena ${state.name}", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Uloží nový cenový bod s dnešním datem. Historie zůstane zachována.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = state.priceInput,
            onValueChange = { onAction(DetailAction.OnPriceInputChanged(it)) },
            label = { Text("Cena za kus") },
            suffix = { Text(state.currency.symbol) },
            isError = state.priceError != null,
            supportingText = state.priceError?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                focusedLabelColor = MaterialTheme.colorScheme.secondary,
                cursorColor = MaterialTheme.colorScheme.secondary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onAction(DetailAction.OnPriceSaveClicked) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Uložit cenu", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
fun TransactionItem(
    transaction: TransactionUiModel,
    currency: Currency,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBuy = transaction.type == "BUY"
    val badgeColor = if (isBuy) MaterialTheme.finance.profit else MaterialTheme.finance.loss
    val badgeText = if (isBuy) "NÁKUP" else "PRODEJ"

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.card),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeColor.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.extraSmall
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${Formatters.quantity(transaction.quantity)} ks × ${Formatters.price(transaction.pricePerShare, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = transaction.dateFormatted,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = Formatters.money(transaction.totalPrice, currency),
                style = MaterialTheme.typography.titleSmall
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Smazat",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}
