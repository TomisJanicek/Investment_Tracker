package cz.tomasjanicek.investment_tracker.presentation.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.tomasjanicek.investment_tracker.domain.model.Currency
import cz.tomasjanicek.investment_tracker.ui.common.AssetAvatar
import cz.tomasjanicek.investment_tracker.ui.common.ChartSlice
import cz.tomasjanicek.investment_tracker.ui.common.DonutChart
import cz.tomasjanicek.investment_tracker.ui.common.EmptyState
import cz.tomasjanicek.investment_tracker.ui.common.Formatters
import cz.tomasjanicek.investment_tracker.ui.common.LegendRow
import cz.tomasjanicek.investment_tracker.ui.common.ProfitChip
import cz.tomasjanicek.investment_tracker.ui.common.SectionHeader
import cz.tomasjanicek.investment_tracker.ui.common.StatTile
import cz.tomasjanicek.investment_tracker.ui.common.Tag
import cz.tomasjanicek.investment_tracker.ui.common.WeightBar
import cz.tomasjanicek.investment_tracker.ui.common.chartColorAt
import cz.tomasjanicek.investment_tracker.ui.common.chartOtherColor
import cz.tomasjanicek.investment_tracker.ui.common.label
import cz.tomasjanicek.investment_tracker.ui.common.profitColor
import cz.tomasjanicek.investment_tracker.ui.theme.finance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = { Text("Moje portfolio") },
                actions = {
                    if (!state.isEmpty) {
                        IconButton(onClick = { onAction(DashboardAction.OnToggleSearch) }) {
                            Icon(
                                if (state.isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Hledat"
                            )
                        }
                    }
                    IconButton(onClick = { onAction(DashboardAction.OnImportClicked) }) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Importovat portfolio")
                    }
                    DashboardOverflowMenu(onAction)
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            if (!state.isEmpty) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(DashboardAction.OnAddAssetClicked) },
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Transakce") },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            }
        }
    ) { paddingValues ->
        when {
            state.isLoading && state.positionCount == 0 -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary) }

            state.isEmpty -> EmptyState(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = "Portfolio je zatím prázdné",
                message = "Naimportuj svou tabulku s pozicemi (CSV nebo zkopírované buňky ze sheetu), nebo přidej první nákup ručně.",
                primaryAction = "Importovat tabulku" to { onAction(DashboardAction.OnImportClicked) },
                secondaryAction = "Přidat transakci" to { onAction(DashboardAction.OnAddAssetClicked) },
                modifier = Modifier.padding(paddingValues)
            )

            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "hero") {
                    PortfolioHeroCard(state)
                }

                if (state.foreignRates.isNotEmpty()) {
                    item(key = "rates") {
                        RatesNote(state.foreignRates) { onAction(DashboardAction.OnSettingsClicked) }
                    }
                }

                if (state.allocation.isNotEmpty()) {
                    item(key = "allocation") {
                        AllocationCard(state, onAction)
                    }
                }

                if (state.bestPerformer != null && state.worstPerformer != null) {
                    item(key = "highlights") {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile(
                                label = "Nejlepší pozice",
                                value = state.bestPerformer.name,
                                supporting = Formatters.signedPercent(state.bestPerformer.profitLossPercentage),
                                supportingColor = profitColor(state.bestPerformer.profitLossPercentage),
                                modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.large)
                                    .clickable { onAction(DashboardAction.OnAssetClicked(state.bestPerformer.ticker)) }
                            )
                            StatTile(
                                label = "Nejslabší pozice",
                                value = state.worstPerformer.name,
                                supporting = Formatters.signedPercent(state.worstPerformer.profitLossPercentage),
                                supportingColor = profitColor(state.worstPerformer.profitLossPercentage),
                                modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.large)
                                    .clickable { onAction(DashboardAction.OnAssetClicked(state.worstPerformer.ticker)) }
                            )
                        }
                    }
                }

                item(key = "positions_header") {
                    SectionHeader(
                        title = "Pozice",
                        trailing = { SortMenu(state.sortOrder) { onAction(DashboardAction.OnSortOrderChanged(it)) } }
                    )
                }

                item(key = "search") {
                    AnimatedVisibility(
                        visible = state.isSearchVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = { onAction(DashboardAction.OnSearchQueryChanged(it)) },
                            placeholder = { Text("Název, ticker nebo burza") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                cursorColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (state.availableCategories.size > 1) {
                    item(key = "filters") {
                        CategoryFilters(state, onAction)
                    }
                }

                if (state.assets.isEmpty()) {
                    item(key = "no_results") {
                        Text(
                            "Žádná pozice neodpovídá filtru.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                        )
                    }
                }

                items(state.assets, key = { it.ticker }) { asset ->
                    AssetExpressiveItem(
                        asset = asset,
                        onClick = { onAction(DashboardAction.OnAssetClicked(asset.ticker)) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardOverflowMenu(onAction: (DashboardAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Další možnosti")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Správa aktiv") },
                leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                onClick = { expanded = false; onAction(DashboardAction.OnManageAssetsClicked) }
            )
            DropdownMenuItem(
                text = { Text("Aktuální ceny") },
                leadingIcon = { Icon(Icons.Default.ShowChart, contentDescription = null) },
                onClick = { expanded = false; onAction(DashboardAction.OnManagePricesClicked) }
            )
            DropdownMenuItem(
                text = { Text("Směnné kurzy") },
                leadingIcon = { Icon(Icons.Default.CurrencyExchange, contentDescription = null) },
                onClick = { expanded = false; onAction(DashboardAction.OnSettingsClicked) }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Import tabulky") },
                leadingIcon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                onClick = { expanded = false; onAction(DashboardAction.OnImportClicked) }
            )
            DropdownMenuItem(
                text = { Text("Nastavení") },
                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                onClick = { expanded = false; onAction(DashboardAction.OnSettingsClicked) }
            )
        }
    }
}

/**
 * Hero karta – brandová plocha (navy gradient + zlatá částka) v obou režimech.
 */
@Composable
fun PortfolioHeroCard(state: DashboardUiState, modifier: Modifier = Modifier) {
    val finance = MaterialTheme.finance
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(finance.heroStart, finance.heroEnd)))
            .animateContentSize()
    ) {
        // Jemná dekorativní "mince" v rohu
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 56.dp, y = (-56).dp)
                .size(180.dp)
                .clip(CircleShape)
                .background(finance.heroAccent.copy(alpha = 0.08f))
        )
        Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
            Text(
                text = "Celková hodnota",
                style = MaterialTheme.typography.labelLarge,
                color = finance.onHero.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = Formatters.money(state.totalValue),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "totalValue"
            ) { value ->
                Text(
                    text = value,
                    style = MaterialTheme.typography.displaySmall,
                    color = finance.heroAccent,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfitChip(percentage = state.percentageChange, onDark = true)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = Formatters.signedMoney(state.totalProfitLoss),
                    style = MaterialTheme.typography.titleSmall,
                    color = profitColor(state.percentageChange, onDark = true)
                )
            }
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = finance.onHero.copy(alpha = 0.12f))
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                HeroStat("Investováno", Formatters.moneyCompact(state.totalInvested), Modifier.weight(1f))
                HeroStat("Pozic", state.positionCount.toString(), Modifier.weight(0.6f))
                HeroStat(
                    "Realizováno",
                    Formatters.moneyCompact(state.totalRealizedProfit),
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    val onHero = MaterialTheme.finance.onHero
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = onHero.copy(alpha = 0.6f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = onHero, maxLines = 1)
    }
}

@Composable
private fun RatesNote(rates: List<Pair<Currency, java.math.BigDecimal>>, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.CurrencyExchange,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Přepočet: " + rates.joinToString(" · ") { (c, r) -> "1 ${c.symbol} = ${Formatters.money(r, Currency.CZK)}" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text("Upravit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllocationCard(state: DashboardUiState, onAction: (DashboardAction) -> Unit) {
    val slices = state.allocation.map { item ->
        item to if (item.colorIndex < 0) chartOtherColor else chartColorAt(item.colorIndex)
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.card),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Alokace", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AllocationMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.allocationMode == mode,
                        onClick = { onAction(DashboardAction.OnAllocationModeChanged(mode)) },
                        shape = SegmentedButtonDefaults.itemShape(index, AllocationMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        icon = {}
                    ) { Text(mode.label) }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DonutChart(
                    slices = slices.map { (item, color) -> ChartSlice(item.label, item.valueBase.toFloat(), color) },
                    size = 132.dp,
                    thickness = 18.dp,
                    centerTitle = state.allocation.size.toString(),
                    centerSubtitle = when (state.allocationMode) {
                        AllocationMode.POSITIONS -> "skupin"
                        AllocationMode.CURRENCY -> "měn"
                        AllocationMode.CATEGORY -> "typů"
                    }
                )
                Spacer(Modifier.width(20.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slices.forEach { (item, color) ->
                        LegendRow(color = color, label = item.label, value = Formatters.share(item.share))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilters(state: DashboardUiState, onAction: (DashboardAction) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = state.selectedCategory == null,
                onClick = { onAction(DashboardAction.OnCategorySelected(null)) },
                label = { Text("Vše") },
                colors = chipColors()
            )
        }
        items(state.availableCategories) { category ->
            FilterChip(
                selected = state.selectedCategory == category,
                onClick = { onAction(DashboardAction.OnCategorySelected(category)) },
                label = { Text(category.label) },
                leadingIcon = if (state.selectedCategory == category) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null,
                colors = chipColors()
            )
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
)

@Composable
private fun SortMenu(current: SortOrder, onSelected: (SortOrder) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(current.label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = { Text(order.label) },
                    trailingIcon = if (order == current) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null,
                    onClick = { expanded = false; onSelected(order) }
                )
            }
        }
    }
}

@Composable
fun AssetExpressiveItem(
    asset: AssetUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.card),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetAvatar(ticker = asset.ticker, name = asset.name, color = chartColorAt(asset.colorIndex))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${Formatters.quantity(asset.totalQuantity)} ks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (asset.currency != Currency.BASE) {
                            Tag(asset.currency.code)
                        }
                        if (asset.ticker != asset.name.uppercase()) {
                            Text(
                                text = asset.ticker,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.money(asset.totalValueBase),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    Text(
                        text = Formatters.signedPercent(asset.profitLossPercentage),
                        style = MaterialTheme.typography.labelMedium,
                        color = profitColor(asset.profitLossPercentage)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeightBar(
                    fraction = asset.weight.toFloat(),
                    color = chartColorAt(asset.colorIndex),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = Formatters.share(asset.weight),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (asset.currency != Currency.BASE) {
                    Text(
                        text = "  ·  " + Formatters.money(asset.totalValue, asset.currency),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
