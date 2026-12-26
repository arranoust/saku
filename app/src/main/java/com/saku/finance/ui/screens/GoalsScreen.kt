package com.saku.finance.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.saku.finance.data.model.CurrencyCode
import com.saku.finance.data.model.SavingsGoal
import com.saku.finance.ui.components.ColorSwatchRow
import com.saku.finance.ui.components.DatePickerField
import com.saku.finance.ui.components.SakuProgressBar
import com.saku.finance.ui.components.ScreenHeader
import com.saku.finance.ui.state.SakuUiState
import com.saku.finance.util.FinanceConstants
import com.saku.finance.util.Formatters
import com.saku.finance.util.parseHexColor
import kotlin.math.roundToInt

/**
 * Layar khusus Target Tabungan (bisa dipasang langsung di navbar bawah).
 */
@Composable
fun GoalsScreen(
    uiState: SakuUiState,
    onAddGoal: (name: String, target: Double, current: Double, deadline: String?, colorHex: String) -> Unit,
    onDepositGoal: (id: String, amount: Double) -> Unit,
    onDeleteGoal: (id: String) -> Unit,
) {
    val currency = uiState.preferences.currency
    val masked = uiState.preferences.masked
    val totalSaved = remember(uiState.goals) { uiState.goals.sumOf { it.currentAmount } }

    var showGoalSheet by remember { mutableStateOf(false) }
    var depositTarget by remember { mutableStateOf<SavingsGoal?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Target Tabungan",
                subtitle = "Terkumpul · ${Formatters.formatMoney(totalSaved, currency, masked)}",
                trailing = {
                    FilledTonalButton(onClick = { showGoalSheet = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Target")
                    }
                },
            )
        }

        if (uiState.goals.isEmpty()) {
            item(key = "empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = "Belum ada target tabungan. Buat target seperti Dana Darurat, Laptop Baru, atau Liburan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(uiState.goals, key = { it.id }, contentType = { "goal" }) { goal ->
                GoalCard(
                    goal = goal,
                    currency = currency,
                    masked = masked,
                    onDeposit = { depositTarget = goal },
                    onDelete = { onDeleteGoal(goal.id) },
                )
            }
        }
    }

    if (showGoalSheet) {
        GoalEditorSheet(
            onDismiss = { showGoalSheet = false },
            onSave = { name, target, current, deadline, colorHex ->
                onAddGoal(name, target, current, deadline, colorHex)
                showGoalSheet = false
            },
        )
    }

    depositTarget?.let { goal ->
        GoalDepositDialog(
            goal = goal,
            currency = currency,
            onDismiss = { depositTarget = null },
            onConfirm = { amt ->
                onDepositGoal(goal.id, amt)
                depositTarget = null
            },
        )
    }
}

@Composable
fun GoalCard(
    goal: SavingsGoal,
    currency: CurrencyCode,
    masked: Boolean,
    onDeposit: () -> Unit,
    onDelete: () -> Unit,
) {
    val pct = if (goal.targetAmount > 0) ((goal.currentAmount / goal.targetAmount) * 100.0).roundToInt().coerceIn(0, 100) else 0
    val goalColor = parseHexColor(goal.colorHex)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(goalColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, tint = goalColor, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!goal.deadline.isNullOrBlank()) {
                            Text(
                                text = "Tenggat · ${Formatters.formatDateId(goal.deadline)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus target", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SakuProgressBar(
                progress = pct / 100f,
                color = goalColor,
                height = 8.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${Formatters.formatMoney(goal.currentAmount, currency, masked)} / ${Formatters.formatCompactMoney(goal.targetAmount, currency)} ($pct%)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onDeposit) {
                    Text("Setor")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, target: Double, current: Double, deadline: String?, colorHex: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var currentText by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf(FinanceConstants.WALLET_COLORS[1]) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Target Tabungan Baru", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Nama Target") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it.replace(',', '.') },
                label = { Text("Target Nominal") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = currentText,
                onValueChange = { currentText = it.replace(',', '.') },
                label = { Text("Saldo Terkumpul Saat Ini") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            DatePickerField(
                label = "Tenggat (opsional)",
                isoDate = deadline,
                onDateSelected = { deadline = it },
            )
            ColorSwatchRow(selectedHex = colorHex, onSelect = { colorHex = it })
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    val target = targetText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && target > 0.0) {
                        onSave(
                            name,
                            target,
                            (currentText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            deadline.ifBlank { null },
                            colorHex,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) { Text("Simpan Target") }
        }
    }
}

@Composable
fun GoalDepositDialog(
    goal: SavingsGoal,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var amountText by remember(goal.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setor ke ${goal.name}") },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.replace(',', '.') },
                label = { Text("Nominal (${currency.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt > 0.0) onConfirm(amt)
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
