package co.gorkem.namaz.ui.screens.zikirmatik

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import co.gorkem.namaz.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import co.gorkem.namaz.domain.model.Zikir
import co.gorkem.namaz.ui.theme.NamazMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZikirmatikScreen(
    modifier: Modifier = Modifier,
    viewModel: ZikirmatikViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val mode by viewModel.screenMode.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            ModeSegmentedControl(
                selectedMode = mode,
                onSelect = { viewModel.setScreenMode(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(
                        animationSpec = tween(260, easing = NamazMotion.EmphasizedDecelerate),
                        initialOffsetX = { (it * 0.14f).toInt() * dir }
                    ) + fadeIn(tween(220, easing = NamazMotion.EmphasizedDecelerate))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(180, easing = NamazMotion.EmphasizedAccelerate),
                            targetOffsetX = { -(it * 0.10f).toInt() * dir }
                        ) + fadeOut(tween(140, easing = NamazMotion.EmphasizedAccelerate)))
                },
                label = "zikir_mode_transition"
            ) { activeMode ->
                if (activeMode == 0) {
                    NamazTesbihatiFlow(
                        viewModel = viewModel,
                        context = context
                    )
                } else {
                    FreeZikirCounter(
                        viewModel = viewModel,
                        context = context
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModeSegmentedControl(
    selectedMode: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ModeSegment(
                text = stringResource(R.string.home_tesbihat_vakti),
                selected = selectedMode == 0,
                onClick = { onSelect(0) },
                modifier = Modifier.weight(1f)
            )
            ModeSegment(
                text = stringResource(R.string.zikir_tab_zikirmatik),
                selected = selectedMode == 1,
                onClick = { onSelect(1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModeSegment(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(220, easing = NamazMotion.EmphasizedDecelerate),
        label = "mode_segment_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220, easing = NamazMotion.EmphasizedDecelerate),
        label = "mode_segment_fg"
    )
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreeZikirCounter(
    viewModel: ZikirmatikViewModel,
    context: android.content.Context
) {
    val zikirs by viewModel.zikirs.collectAsState()
    val selection by viewModel.activeSelection.collectAsState()
    val freeCount by viewModel.freeCount.collectAsState()
    val freeTarget by viewModel.freeTarget.collectAsState()
    val customZikirs = remember(zikirs) { ZikirmatikLogic.customZikirs(zikirs) }

    var showZikirSheet by remember { mutableStateOf(false) }
    var showZikirDialog by remember { mutableStateOf(false) }
    var editingZikir by remember { mutableStateOf<Zikir?>(null) }
    var dialogTitle by remember { mutableStateOf("") }
    var dialogTargetText by remember { mutableStateOf("33") }
    var zikirPendingDelete by remember { mutableStateOf<Zikir?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val resolvedCustom = (selection as? ActiveZikirSelection.Custom)?.zikir?.let { selected ->
        customZikirs.firstOrNull { it.id == selected.id } ?: customZikirs.firstOrNull()
    }
    val activeCustom = if (selection is ActiveZikirSelection.FreeCounter) null else resolvedCustom
    val isFreeCounter = activeCustom == null
    val displayTitle = if (activeCustom == null) {
        stringResource(R.string.zikir_free_counter)
    } else {
        activeCustom.title
    }
    val activeSubtitle = if (activeCustom == null) {
        if (freeTarget > 0) {
            stringResource(R.string.zikir_target_badge, freeTarget)
        } else {
            stringResource(R.string.zikir_unlimited)
        }
    } else {
        if (activeCustom.targetCount > 0) {
            stringResource(R.string.zikir_progress_fraction, activeCustom.currentCount, activeCustom.targetCount)
        } else {
            stringResource(R.string.zikir_unlimited)
        }
    }
    val currentCount = if (activeCustom == null) freeCount else activeCustom.currentCount
    val targetCount = if (activeCustom == null) freeTarget else activeCustom.targetCount

    fun openAddDialog() {
        editingZikir = null
        dialogTitle = ""
        dialogTargetText = ZikirmatikLogic.DEFAULT_FREE_TARGET.toString()
        showZikirDialog = true
    }

    fun openEditDialog(zikir: Zikir) {
        editingZikir = zikir
        dialogTitle = zikir.title
        dialogTargetText = zikir.targetCount.toString()
        showZikirDialog = true
    }

    if (showZikirSheet) {
        ModalBottomSheet(
            onDismissRequest = { showZikirSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.zikir_my_dhikrs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showZikirSheet = false }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.zikirmatik_close)
                        )
                    }
                }

                ZikirRow(
                    title = stringResource(R.string.zikir_free_counter),
                    subtitle = freeCount.toString(),
                    selected = isFreeCounter,
                    onClick = {
                        viewModel.selectFreeCounter()
                        showZikirSheet = false
                    }
                )

                if (customZikirs.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.zikir_no_saved),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = { viewModel.restoreDefaultZikirs() }) {
                                Text(
                                    text = stringResource(R.string.zikir_restore_defaults),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(customZikirs, key = { it.id }) { zikir ->
                            val selected = activeCustom?.id == zikir.id
                            val progress = if (zikir.targetCount > 0) {
                                stringResource(
                                    R.string.zikir_progress_fraction,
                                    zikir.currentCount,
                                    zikir.targetCount
                                )
                            } else {
                                zikir.currentCount.toString()
                            }
                            ZikirRow(
                                title = zikir.title,
                                subtitle = progress,
                                selected = selected,
                                onClick = {
                                    viewModel.selectZikir(zikir)
                                    showZikirSheet = false
                                },
                                onEdit = {
                                    showZikirSheet = false
                                    openEditDialog(zikir)
                                },
                                onDelete = {
                                    showZikirSheet = false
                                    zikirPendingDelete = zikir
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        showZikirSheet = false
                        openAddDialog()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.zikir_add_new))
                }
            }
        }
    }

    if (showZikirDialog) {
        AlertDialog(
            onDismissRequest = { showZikirDialog = false },
            title = {
                Text(
                    stringResource(
                        if (editingZikir == null) R.string.zikir_add else R.string.zikir_edit
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dialogTitle,
                        onValueChange = { dialogTitle = it },
                        label = { Text(stringResource(R.string.zikir_zikir_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dialogTargetText,
                        onValueChange = { dialogTargetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.zikir_target_count)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZikirmatikLogic.TARGET_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = (dialogTargetText.toIntOrNull() ?: -1) == preset,
                                onClick = { dialogTargetText = preset.toString() },
                                label = { Text(if (preset == 0) "∞" else preset.toString()) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = dialogTitle.isNotBlank(),
                    onClick = {
                        val target = dialogTargetText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        val trimmed = dialogTitle.trim()
                        val editing = editingZikir
                        if (editing == null) {
                            viewModel.addCustomZikir(trimmed, target)
                        } else {
                            viewModel.updateCustomZikir(editing, trimmed, target)
                        }
                        showZikirDialog = false
                    }
                ) {
                    Text(stringResource(R.string.zikir_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showZikirDialog = false }) {
                    Text(stringResource(R.string.zikir_cancel))
                }
            }
        )
    }

    zikirPendingDelete?.let { zikir ->
        AlertDialog(
            onDismissRequest = { zikirPendingDelete = null },
            title = { Text(stringResource(R.string.zikirmatik_delete_confirm_title)) },
            text = { Text(stringResource(R.string.zikirmatik_delete_confirm_desc, zikir.title)) },
            confirmButton = {
                TextButton(onClick = {
                    zikirPendingDelete = null
                    viewModel.deleteCustomZikir(zikir)
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { zikirPendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.zikirmatik_reset_confirm_title)) },
            text = { Text(stringResource(R.string.zikirmatik_reset_confirm_desc, displayTitle)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.reset()
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = { showZikirSheet = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.zikir_change),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        ZikirProgressRing(
            currentCount = currentCount,
            targetCount = targetCount,
            onClick = {
                val next = ZikirmatikLogic.incrementCount(currentCount)
                val reached = targetCount > 0 && next % targetCount == 0
                vibrate(context, isTargetReached = reached)
                viewModel.increment()
            },
            modifier = Modifier.size(252.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (isFreeCounter) {
            Surface(
                onClick = {
                    viewModel.setFreeTarget(ZikirmatikLogic.nextTargetPreset(freeTarget))
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (freeTarget > 0) {
                            stringResource(R.string.zikir_target_pill, freeTarget)
                        } else {
                            stringResource(R.string.zikir_target_pill_unlimited)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.zikir_target_cycle),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Text(
            text = stringResource(R.string.zikir_tap_to_count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = { viewModel.decrement() },
                enabled = currentCount > 0,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.zikir_decrement),
                    modifier = Modifier.size(22.dp)
                )
            }
            FilledTonalButton(
                onClick = { showResetConfirm = true },
                enabled = currentCount > 0,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.zikir_reset))
            }
        }
    }
}

@Composable
private fun ZikirRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.zikirmatik_current),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.zikir_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.zikir_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
