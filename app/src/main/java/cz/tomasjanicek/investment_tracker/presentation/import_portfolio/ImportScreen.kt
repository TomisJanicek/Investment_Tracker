package cz.tomasjanicek.investment_tracker.presentation.import_portfolio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lottiefiles.dotlottie.core.compose.ui.DotLottieAnimation
import com.lottiefiles.dotlottie.core.util.DotLottieSource
import cz.tomasjanicek.investment_tracker.domain.importer.ImportedPosition
import cz.tomasjanicek.investment_tracker.ui.common.AssetAvatar
import cz.tomasjanicek.investment_tracker.ui.common.Formatters
import cz.tomasjanicek.investment_tracker.ui.common.Tag
import cz.tomasjanicek.investment_tracker.ui.theme.finance
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    state: ImportUiState,
    events: Flow<ImportViewModel.ImportEvent>,
    onAction: (ImportAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        events.collect { event ->
            when (event) {
                ImportViewModel.ImportEvent.NavigateBack -> onNavigateBack()
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onAction(ImportAction.OnFileSelected(it.toString())) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.hasPreview) "Náhled importu" else "Import tabulky") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.hasPreview && !state.isSuccess) onAction(ImportAction.OnClearPreview)
                        else onAction(ImportAction.OnBackClicked)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zpět")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            if (state.hasPreview && state.positions.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
                    Column(modifier = Modifier.navigationBarsPadding().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Nahradit stávající historii", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "U importovaných tickerů smaže dřívější transakce a ceny – opakovaný import nic nezdvojí.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = state.replaceExisting,
                                onCheckedChange = { onAction(ImportAction.OnReplaceExistingChanged(it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.secondary)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onAction(ImportAction.OnConfirmImport) },
                            enabled = state.canImport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            if (state.isWorking) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Importovat ${state.positions.size} pozic", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.hasPreview) {
                PreviewContent(state)
            } else {
                InputContent(
                    state = state,
                    onAction = onAction,
                    onPickFile = {
                        filePicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "text/*"))
                    }
                )
            }

            if (state.isSuccess) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DotLottieAnimation(
                        source = DotLottieSource.Asset("coin.lottie"),
                        autoplay = true,
                        loop = true,
                        modifier = Modifier.size(220.dp)
                    )
                    Text("Importováno ${state.importedCount} pozic", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}

@Composable
private fun InputContent(
    state: ImportUiState,
    onAction: (ImportAction) -> Unit,
    onPickFile: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.large
            ) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Očekávané sloupce",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ticker · Název firmy · Burza · Měna · Počet kusů · Investovaná částka · " +
                                "Prům. nákupní cena · Datum nákupu · Poznámka\n\n" +
                                "Povinné jsou Ticker, Počet kusů a Investovaná částka (nebo nákupní cena). " +
                                "Hlavičku stačí mít v prvním řádku – pořadí sloupců nehraje roli.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item {
            ImportOptionCard(
                icon = { Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                title = "Soubor CSV",
                subtitle = "Stáhni sheet jako CSV a vyber ho tady.",
            ) {
                Button(
                    onClick = onPickFile,
                    enabled = !state.isWorking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (state.isWorking) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text("Vybrat soubor")
                }
            }
        }

        item {
            ImportOptionCard(
                icon = { Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                title = "Vložit buňky",
                subtitle = "Označ ve sheetu tabulku včetně hlavičky, zkopíruj a vlož sem.",
            ) {
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = { onAction(ImportAction.OnTextChanged(it)) },
                    placeholder = { Text("Ticker\tNázev firmy\tMěna\tPočet kusů\t…") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 5,
                    maxLines = 10,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        cursorColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onAction(ImportAction.OnParseTextClicked) },
                    enabled = state.inputText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Zobrazit náhled") }
            }
        }

        state.errorMessage?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun ImportOptionCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.card)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun PreviewContent(state: ImportUiState) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.heroStart)
            ) {
                Column(modifier = Modifier.padding(20.dp).fillMaxWidth()) {
                    Text(
                        "Nalezeno pozic",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.finance.onHero.copy(alpha = 0.75f)
                    )
                    Text(
                        state.positions.size.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.finance.heroAccent
                    )
                    Spacer(Modifier.height(8.dp))
                    state.totalsByCurrency.forEach { (currency, total) ->
                        Text(
                            "Investováno v ${currency.code}: ${Formatters.money(total, currency)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.finance.onHero
                        )
                    }
                }
            }
        }

        if (state.issues.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text("Upozornění (${state.issues.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(6.dp))
                        state.issues.forEach { issue ->
                            Text(
                                (if (issue.lineNumber > 0) "Řádek ${issue.lineNumber}: " else "") + issue.message,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        state.errorMessage?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        }

        items(state.positions, key = { "${it.lineNumber}-${it.ticker}" }) { position ->
            ImportedPositionRow(position)
        }
    }
}

@Composable
private fun ImportedPositionRow(position: ImportedPosition) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.finance.card)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AssetAvatar(ticker = position.ticker, name = position.name, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(position.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Formatters.quantity(position.quantity)} ks × ${Formatters.price(position.pricePerUnit, position.currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    position.exchange?.let { Tag(it) }
                    if (position.purchaseDate == null) Tag("bez data")
                }
            }
            Text(
                Formatters.money(position.investedAmount, position.currency),
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}
