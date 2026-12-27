package co.gorkem.namaz.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import co.gorkem.namaz.R
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.ui.screens.qada.QadaPrayerRow

@Composable
fun QadaSettingsGroup(
    viewModel: SettingsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val qadaCounts by viewModel.qadaCounts.collectAsState()
    val totalDebt = qadaCounts.values.sum()
    val prayers = PrayerName.values()
    var pendingDecrease by remember { mutableStateOf<PrayerName?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.qada_reset_confirm_title)) },
            text = { Text(stringResource(R.string.qada_reset_confirm_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.resetAllQada()
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    pendingDecrease?.let { prayer ->
        AlertDialog(
            onDismissRequest = { pendingDecrease = null },
            title = { Text(stringResource(R.string.qada_decrease)) },
            text = { Text(stringResource(R.string.qada_confirm_decrease)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDecrease = null
                    viewModel.decrementQada(prayer)
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDecrease = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.qada_total_debt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (totalDebt > 0) {
                    TextButton(onClick = { showResetConfirm = true }) {
                        Text(stringResource(R.string.qada_reset_all))
                    }
                }
                Text(
                    text = totalDebt.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            prayers.forEachIndexed { index, prayer ->
                val count = qadaCounts[prayer] ?: 0
                QadaPrayerRow(
                    prayer = prayer,
                    count = count,
                    onIncrement = { viewModel.incrementQada(prayer) },
                    onDecrement = { if (count > 0) pendingDecrease = prayer }
                )

                if (index < prayers.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 56.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}
