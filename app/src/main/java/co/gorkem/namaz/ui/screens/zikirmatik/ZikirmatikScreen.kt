package co.gorkem.namaz.ui.screens.zikirmatik

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.Zikir

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZikirmatikScreen(
    modifier: Modifier = Modifier,
    viewModel: ZikirmatikViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val mode by viewModel.screenMode.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (mode == 0) stringResource(R.string.zikir_free_counter) else stringResource(R.string.home_tesbihat_vakti),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                )
            )
        }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeTab(
                    text = stringResource(R.string.home_tesbihat_vakti),
                    selected = mode == 0,
                    onClick = { viewModel.setScreenMode(0) },
                    modifier = Modifier.weight(1f)
                )
                ModeTab(
                    text = stringResource(R.string.zikir_free_counter),
                    selected = mode == 1,
                    onClick = { viewModel.setScreenMode(1) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (mode == 0) {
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

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModeTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shape = CircleShape,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun FreeZikirCounter(
    viewModel: ZikirmatikViewModel,
    context: android.content.Context
) {
    val zikirs by viewModel.zikirs.collectAsState()
    val currentZikir by viewModel.currentZikir.collectAsState()
    val selected = currentZikir?.takeIf { !it.isNamazTesbihati }
        ?: zikirs.firstOrNull { !it.isNamazTesbihati }
    var showAddDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newTargetText by remember { mutableStateOf("33") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.zikir_add)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text(stringResource(R.string.zikir_zikir_name)) },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newTargetText,
                        onValueChange = { newTargetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.zikir_target_count)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newTitle.isNotBlank(),
                    onClick = {
                        val target = newTargetText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        viewModel.addCustomZikir(newTitle.trim(), target)
                        newTitle = ""
                        newTargetText = "33"
                        showAddDialog = false
                    }
                ) {
                    Text(stringResource(R.string.zikir_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.zikir_cancel))
                }
            }
        )
    }

    if (selected == null) {
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val progress = if (selected.targetCount > 0) {
        (selected.currentCount.toFloat() / selected.targetCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.zikirmatik_delete_confirm_title)) },
            text = { Text(stringResource(R.string.zikirmatik_delete_confirm_desc, selected.title)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteCustomZikir(selected)
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.zikirmatik_reset_confirm_title)) },
            text = { Text(stringResource(R.string.zikirmatik_reset_confirm_desc, selected.title)) },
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            zikirs.filter { !it.isNamazTesbihati }.forEach { zikir ->
                TextButton(onClick = { viewModel.selectZikir(zikir) }) {
                    Text(
                        text = zikir.title,
                        fontWeight = if (zikir.id == selected.id) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row {
                TextButton(onClick = { showAddDialog = true }) {
                    Text(stringResource(R.string.zikir_add))
                }
                if (!selected.isNamazTesbihati) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text(stringResource(R.string.zikir_delete))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ZikirProgressRing(
            currentCount = selected.currentCount,
            targetCount = selected.targetCount,
            animatedProgress = progress,
            onClick = {
                val next = selected.currentCount + 1
                val reached = selected.targetCount > 0 && next % selected.targetCount == 0
                vibrate(context, isTargetReached = reached)
                viewModel.increment()
            },
            modifier = Modifier.size(232.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.zikir_tap_to_count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = { showResetConfirm = true }) {
            Text(text = stringResource(R.string.zikir_reset))
        }
    }
}
