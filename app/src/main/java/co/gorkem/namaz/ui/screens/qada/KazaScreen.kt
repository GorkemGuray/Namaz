package co.gorkem.namaz.ui.screens.qada

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import co.gorkem.namaz.ui.theme.NamazMotion
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.QadaHistoryEntry
import co.gorkem.namaz.ui.components.OrnamentStar
import co.gorkem.namaz.ui.components.PrayerIcon
import co.gorkem.namaz.ui.components.prayerIconTint
import co.gorkem.namaz.ui.theme.ZumrutPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KazaScreen(
    viewModel: KazaViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val counts by viewModel.counts.collectAsState()
    val history by viewModel.history.collectAsState()
    val totalDebt = counts.values.sum()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.qada_undo)
    val actionDoneLabel = stringResource(R.string.qada_action_done)
    val prayerLabels = viewModel.prayers.associateWith { stringResource(it.nameRes) }

    var showCalculator by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val yearsUnit = stringResource(R.string.qada_years_unit)
    val debtAdded = stringResource(R.string.qada_debt_added)
    if (showCalculator) {
        QadaDebtCalculatorSheet(
            onDismiss = { showCalculator = false },
            onApply = { years ->
                viewModel.applyDebtCalculator(years)
                showCalculator = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "$years $yearsUnit · $debtAdded"
                    )
                }
            }
        )
    }

    if (showHistory) {
        QadaHistorySheet(
            history = history,
            onDismiss = { showHistory = false }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.qada_reset_confirm_title)) },
            text = { Text(stringResource(R.string.qada_reset_confirm_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.resetAll()
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_qada),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.qada_more)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.qada_history)) },
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                showHistory = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.qada_reset_all)) },
                            onClick = {
                                showMenu = false
                                showResetConfirm = true
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                QadaHeroCard(
                    totalDebt = totalDebt,
                    onOpenCalculator = { showCalculator = true },
                    onOpenHistory = { showHistory = true }
                )
            }

            item {
                Text(
                    text = stringResource(R.string.qada_prayers_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp).padding(top = 4.dp)
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(28.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        viewModel.prayers.forEachIndexed { index, prayer ->
                            QadaPrayerRow(
                                prayer = prayer,
                                count = counts[prayer] ?: 0,
                                onIncrement = {
                                    viewModel.increment(prayer)
                                    val label = prayerLabels[prayer].orEmpty()
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "$actionDoneLabel: $label",
                                            actionLabel = undoLabel
                                        )
                                        if (result == SnackbarResult.ActionPerformed) viewModel.undoLast()
                                    }
                                },
                                onDecrement = {
                                    viewModel.decrement(prayer)
                                    val label = prayerLabels[prayer].orEmpty()
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "$actionDoneLabel: $label",
                                            actionLabel = undoLabel
                                        )
                                        if (result == SnackbarResult.ActionPerformed) viewModel.undoLast()
                                    }
                                }
                            )
                            if (index < viewModel.prayers.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp)
                                        .fillMaxWidth()
                                        .height(0.5.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.qada_calc_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp).padding(top = 2.dp)
                )
            }

            if (history.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.qada_recent_history),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { showHistory = true }) {
                            Text(stringResource(R.string.qada_see_all))
                        }
                    }
                }
                items(history.take(4)) { entry ->
                    QadaHistoryRow(entry = entry)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun QadaHeroCard(
    totalDebt: Int,
    onOpenCalculator: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OrnamentStar(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(150.dp)
                    .padding(top = 4.dp, end = 4.dp),
                color = ZumrutPalette.BrassSoft.copy(alpha = 0.16f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.qada_total_debt),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                )
                AnimatedContent(
                    targetState = totalDebt,
                    transitionSpec = NamazMotion.counterRollSpec(),
                    label = "qada_total_debt_roll"
                ) { animatedDebt ->
                    Text(
                        text = animatedDebt.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.qada_hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenCalculator,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZumrutPalette.BrassSoft,
                            contentColor = Color(0xFF2B1E05)
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(stringResource(R.string.qada_debt_calculator))
                    }
                    TextButton(
                        onClick = onOpenHistory,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.qada_history))
                    }
                }
            }
        }
    }
}

@Composable
private fun QadaHistoryRow(entry: QadaHistoryEntry) {
    val prayer = remember(entry.prayerName) {
        runCatching { PrayerName.fromName(entry.prayerName) }.getOrNull()
    }
    val dateText = remember(entry.timestampMillis) {
        SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(entry.timestampMillis))
    }
    val positive = entry.delta > 0
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = if (prayer != null) prayerIconTint(prayer).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (prayer != null) {
                    PrayerIcon(name = prayer, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (prayer != null) stringResource(prayer.nameRes) else entry.prayerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (positive) "+${entry.delta}" else "${entry.delta}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = if (positive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QadaHistorySheet(
    history: List<QadaHistoryEntry>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.qada_history),
                style = MaterialTheme.typography.titleLarge
            )
            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.qada_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(history) { entry -> QadaHistoryRow(entry = entry) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QadaDebtCalculatorSheet(
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var yearsText by remember { mutableStateOf("") }
    val years = yearsText.toIntOrNull()?.coerceIn(1, 80)
    val perPrayer = if (years != null) co.gorkem.namaz.domain.usecase.QadaDebtCalculator.perPrayer(years) else 0
    val total = if (years != null) co.gorkem.namaz.domain.usecase.QadaDebtCalculator.total(years) else 0
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.qada_debt_calculator),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(R.string.qada_calculator_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = yearsText,
                onValueChange = { input ->
                    yearsText = input.filter { it.isDigit() }.take(2)
                },
                label = { Text(stringResource(R.string.qada_years_label)) },
                placeholder = { Text(stringResource(R.string.qada_years_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            if (years != null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.qada_calculated_per_prayer, perPrayer),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.qada_calculated_total, total),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.qada_calc_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { years?.let(onApply) },
                enabled = years != null,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.qada_apply))
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    }
}
