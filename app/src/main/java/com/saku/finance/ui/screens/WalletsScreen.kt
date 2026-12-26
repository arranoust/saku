package com.saku.finance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saku.finance.data.model.SavingsGoal
import com.saku.finance.data.model.Wallet
import com.saku.finance.data.model.WalletType
import com.saku.finance.ui.components.ColorSwatchRow
import com.saku.finance.ui.components.DatePickerField
import com.saku.finance.ui.state.SakuUiState
import com.saku.finance.util.FinanceConstants
import com.saku.finance.util.Formatters
import com.saku.finance.util.parseHexColor
import kotlin.math.roundToInt

@Composable
fun WalletsScreen(
    uiState: SakuUiState,
    onSaveWallet: (id: String?, name: String, type: WalletType, initialBalance: Double, colorHex: String, note: String?, createdAt: Long?) -> Unit,
    onDeleteWallet: (id: String, name: String) -> Unit,
    onAddGoal: (name: String, target: Double, current: Double, deadline: String?, colorHex: String) -> Unit,
    onDepositGoal: (id: String, amount: Double) -> Unit,
    onDeleteGoal: (id: String) -> Unit,
) {
    val currency = uiState.preferences.currency
    val masked = uiState.preferences.masked

    var showWalletSheet by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<Wallet?>(null) }
    var walletToDelete by remember { mutableStateOf<Wallet?>(null) }

    var showGoalSheet by remember { mutableStateOf(false) }
    var depositTarget by remember { mutableStateOf<SavingsGoal?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dompet & Rekening",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Total aset · ${Formatters.formatMoney(uiState.totalBalance, currency, masked)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = {
                    editingWallet = null
                    showWalletSheet = true
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Dompet")
                }
            }
        }

        if (uiState.wallets.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = "Belum ada dompet. Tambahkan rekening bank, tunai, atau e-wallet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(uiState.wallets, key = { it.id }) { w ->
                val balance = uiState.walletBalances[w.id] ?: w.initialBalance
                val badgeColor = parseHexColor(w.colorHex)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(badgeColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = badgeColor,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = w.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(w.type.label)
                                    if (!w.note.isNullOrBlank()) append(" · ${w.note}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = Formatters.formatMoney(balance, currency, masked),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        IconButton(onClick = {
                            editingWallet = w
                            showWalletSheet = true
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Ubah dompet")
                        }
                        IconButton(onClick = { walletToDelete = w }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Hapus dompet",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        // Savings Goals Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Target Tabungan",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FilledTonalButton(onClick = { showGoalSheet = true }) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Target")
                }
            }
        }

        if (uiState.goals.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = "Belum ada target tabungan. Buat target seperti Dana Darurat atau Liburan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(uiState.goals, key = { it.id }) { goal ->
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
                                        .size(36.dp)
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
                                            text = "Target: ${Formatters.formatDateId(goal.deadline)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus target", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = goalColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${Formatters.formatMoney(goal.currentAmount, currency, masked)} / ${Formatters.formatCompactMoney(goal.targetAmount, currency)} ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { depositTarget = goal }) {
                                Text("Setor")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWalletSheet) {
        WalletEditorSheet(
            editing = editingWallet,
            onDismiss = { showWalletSheet = false },
            onSave = { name, type, initBal, colorHex, note ->
                onSaveWallet(editingWallet?.id, name, type, initBal, colorHex, note, editingWallet?.createdAt)
                showWalletSheet = false
            },
        )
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
        var amountText by remember(goal.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { depositTarget = null },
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
                    if (amt > 0.0) {
                        onDepositGoal(goal.id, amt)
                        depositTarget = null
                    }
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { depositTarget = null }) { Text("Batal") }
            },
        )
    }

    walletToDelete?.let { w ->
        AlertDialog(
            onDismissRequest = { walletToDelete = null },
            title = { Text("Hapus dompet \"${w.name}\"?") },
            text = { Text("Transaksi dan jadwal rutin yang terkait dengan dompet ini juga akan dihapus.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteWallet(w.id, w.name)
                    walletToDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { walletToDelete = null }) { Text("Batal") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WalletEditorSheet(
    editing: Wallet?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: WalletType, initialBalance: Double, colorHex: String, note: String?) -> Unit,
) {
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var type by remember(editing) { mutableStateOf(editing?.type ?: WalletType.BANK) }
    var balanceText by remember(editing) { mutableStateOf(editing?.let { Formatters.formatAmountInput(it.initialBalance) } ?: "") }
    var colorHex by remember(editing) { mutableStateOf(editing?.colorHex ?: FinanceConstants.WALLET_COLORS.first()) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (editing == null) "Dompet Baru" else "Ubah Dompet",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(50) },
                label = { Text("Nama Dompet") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WalletType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.label) },
                    )
                }
            }
            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = it.replace(',', '.') },
                label = { Text("Saldo Awal") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(160) },
                label = { Text("Catatan (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ColorSwatchRow(selectedHex = colorHex, onSelect = { colorHex = it })
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, type, balanceText.toDoubleOrNull() ?: 0.0, colorHex, note.ifBlank { null })
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) { Text("Simpan Dompet") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorSheet(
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
