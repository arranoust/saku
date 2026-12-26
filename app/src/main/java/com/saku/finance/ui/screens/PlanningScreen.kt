package com.saku.finance.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventRepeat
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.saku.finance.data.model.Debt
import com.saku.finance.data.model.DebtKind
import com.saku.finance.data.model.DebtStatus
import com.saku.finance.data.model.RecurringFrequency
import com.saku.finance.data.model.TransactionType
import com.saku.finance.ui.components.DatePickerField
import com.saku.finance.ui.components.MonthSelectorPill
import com.saku.finance.ui.components.WalletDropdownField
import com.saku.finance.ui.state.SakuUiState
import com.saku.finance.ui.theme.LocalSakuColors
import com.saku.finance.util.FinanceConstants
import com.saku.finance.util.Formatters
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanningScreen(
    uiState: SakuUiState,
    onShiftMonth: (Long) -> Unit,
    onUpsertBudget: (category: String, limit: Double) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onAddRecurring: (title: String, type: TransactionType, amount: Double, category: String, walletId: String, frequency: RecurringFrequency, nextDate: String) -> Unit,
    onPayRecurring: (String) -> Unit,
    onDeleteRecurring: (String) -> Unit,
    onAddDebt: (kind: DebtKind, person: String, amount: Double, dueDate: String?, note: String?) -> Unit,
    onPayDebt: (id: String, amount: Double) -> Unit,
    onDeleteDebt: (String) -> Unit,
) {
    val currency = uiState.preferences.currency
    val masked = uiState.preferences.masked
    val sakuColors = LocalSakuColors.current

    var tabIndex by remember { mutableIntStateOf(0) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showRecurringSheet by remember { mutableStateOf(false) }
    var showDebtSheet by remember { mutableStateOf(false) }
    var payDebtTarget by remember { mutableStateOf<Debt?>(null) }

    val monthBudgets = remember(uiState.budgets, uiState.selectedMonth) {
        uiState.budgets.filter { it.monthKey == uiState.selectedMonth }
    }

    val totalPayable = remember(uiState.debts) {
        uiState.debts.filter { it.kind == DebtKind.PAYABLE && it.status == DebtStatus.OPEN }.sumOf { it.amount - it.paidAmount }
    }
    val totalReceivable = remember(uiState.debts) {
        uiState.debts.filter { it.kind == DebtKind.RECEIVABLE && it.status == DebtStatus.OPEN }.sumOf { it.amount - it.paidAmount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Perencanaan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val tabs = listOf("Anggaran", "Rutin", "Hutang")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = tabIndex == idx,
                            onClick = { tabIndex = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        ) { Text(label) }
                    }
                }
            }
        }

        when (tabIndex) {
            // --- Budgets ---
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MonthSelectorPill(
                            monthKey = uiState.selectedMonth,
                            onPrevious = { onShiftMonth(-1) },
                            onNext = { onShiftMonth(1) },
                        )
                        FilledTonalButton(onClick = { showBudgetSheet = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Atur")
                        }
                    }
                }
                if (monthBudgets.isEmpty()) {
                    item {
                        EmptyPlanningCard("Belum ada anggaran pada ${Formatters.formatMonthLabel(uiState.selectedMonth)}.")
                    }
                } else {
                    items(monthBudgets, key = { it.id }) { b ->
                        val spent = uiState.monthExpenseByCategory[b.category] ?: 0.0
                        val ratio = if (b.limitAmount > 0) (spent / b.limitAmount).toFloat() else 0f
                        val pct = (ratio * 100f).roundToInt()
                        val color = when {
                            ratio >= 1f -> sakuColors.expense
                            ratio >= 0.8f -> sakuColors.warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = b.category,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    IconButton(onClick = { onDeleteBudget(b.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus anggaran", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = color,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${Formatters.formatMoney(spent, currency, masked)} / ${Formatters.formatMoney(b.limitAmount, currency, masked)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Recurring Bills ---
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tagihan & Jadwal Rutin",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FilledTonalButton(
                            onClick = { showRecurringSheet = true },
                            enabled = uiState.wallets.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
                if (uiState.recurringBills.isEmpty()) {
                    item {
                        EmptyPlanningCard(
                            if (uiState.wallets.isEmpty()) "Tambahkan dompet terlebih dahulu untuk membuat jadwal rutin."
                            else "Belum ada tagihan atau transaksi berulang.",
                        )
                    }
                } else {
                    items(uiState.recurringBills, key = { it.id }) { bill ->
                        val isIncome = bill.type == TransactionType.INCOME
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Rounded.EventRepeat,
                                            contentDescription = null,
                                            tint = if (isIncome) sakuColors.income else sakuColors.expense,
                                        )
                                        Column {
                                            Text(bill.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${bill.frequency.label} · ${bill.category} · ${uiState.walletNames[bill.walletId] ?: "Dompet"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteRecurring(bill.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus jadwal", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = Formatters.formatMoney(bill.amount, currency, masked),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isIncome) sakuColors.income else sakuColors.expense,
                                        )
                                        Text(
                                            text = "Jadwal berikut: ${Formatters.formatDateId(bill.nextDate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Button(onClick = { onPayRecurring(bill.id) }) {
                                        Text("Catat Sekarang")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- Debts & Receivables ---
            else -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = sakuColors.expenseContainer,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Sisa Hutang", style = MaterialTheme.typography.labelSmall, color = sakuColors.expense)
                                Text(
                                    Formatters.formatMoney(totalPayable, currency, masked),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.expense,
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = sakuColors.incomeContainer,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Sisa Piutang", style = MaterialTheme.typography.labelSmall, color = sakuColors.income)
                                Text(
                                    Formatters.formatMoney(totalReceivable, currency, masked),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.income,
                                )
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Daftar Hutang & Piutang",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FilledTonalButton(onClick = { showDebtSheet = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Catat")
                        }
                    }
                }
                if (uiState.debts.isEmpty()) {
                    item { EmptyPlanningCard("Tidak ada catatan hutang atau piutang.") }
                } else {
                    items(uiState.debts, key = { it.id }) { debt ->
                        val settled = debt.status == DebtStatus.SETTLED
                        val remaining = (debt.amount - debt.paidAmount).coerceAtLeast(0.0)
                        val ratio = if (debt.amount > 0) (debt.paidAmount / debt.amount).toFloat().coerceIn(0f, 1f) else 0f
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${debt.kind.label} · ${debt.person}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        if (!debt.dueDate.isNullOrBlank()) {
                                            Text(
                                                "Jatuh tempo: ${Formatters.formatDateId(debt.dueDate)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (settled) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Lunas", tint = sakuColors.income)
                                    }
                                    IconButton(onClick = { onDeleteDebt(debt.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (debt.kind == DebtKind.PAYABLE) sakuColors.expense else sakuColors.income,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (settled) "Lunas (${Formatters.formatMoney(debt.amount, currency, masked)})"
                                        else "Sisa ${Formatters.formatMoney(remaining, currency, masked)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (settled) sakuColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!settled) {
                                        TextButton(onClick = { payDebtTarget = debt }) {
                                            Text("Bayar / Cicil")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        var category by remember { mutableStateOf(FinanceConstants.EXPENSE_CATEGORIES.first().id) }
        var limitText by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showBudgetSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Atur Anggaran Bulanan", style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceConstants.EXPENSE_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.id) },
                        )
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.replace(',', '.') },
                    label = { Text("Batas Anggaran (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val limit = limitText.toDoubleOrNull() ?: 0.0
                        if (limit > 0.0) {
                            onUpsertBudget(category, limit)
                            showBudgetSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) { Text("Simpan Anggaran") }
            }
        }
    }

    if (showRecurringSheet) {
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(TransactionType.EXPENSE) }
        var amountText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Tagihan") }
        var walletId by remember { mutableStateOf(uiState.wallets.firstOrNull()?.id ?: "") }
        var freq by remember { mutableStateOf(RecurringFrequency.MONTHLY) }
        var nextDate by remember { mutableStateOf(Formatters.todayIso()) }

        val recCategories = if (type == TransactionType.INCOME) {
            FinanceConstants.INCOME_CATEGORIES
        } else {
            FinanceConstants.EXPENSE_CATEGORIES
        }

        ModalBottomSheet(onDismissRequest = { showRecurringSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Tambah Jadwal Rutin", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionType.EXPENSE,
                        onClick = {
                            type = TransactionType.EXPENSE
                            category = "Tagihan"
                        },
                        label = { Text("Pengeluaran") },
                    )
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = {
                            type = TransactionType.INCOME
                            category = FinanceConstants.INCOME_CATEGORIES.first().id
                        },
                        label = { Text("Pemasukan") },
                    )
                }
                OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.replace(',', '.') },
                    label = { Text("Nominal (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.id) },
                        )
                    }
                }
                WalletDropdownField(label = "Dompet", wallets = uiState.wallets, selectedId = walletId, onSelect = { walletId = it })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecurringFrequency.entries.forEach { f ->
                        FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.label) })
                    }
                }
                DatePickerField(label = "Tanggal Berikutnya", isoDate = nextDate, onDateSelected = { nextDate = it })
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0.0 && walletId.isNotBlank()) {
                            onAddRecurring(title, type, amt, category, walletId, freq, nextDate)
                            showRecurringSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) { Text("Simpan Jadwal") }
            }
        }
    }

    if (showDebtSheet) {
        var kind by remember { mutableStateOf(DebtKind.PAYABLE) }
        var person by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showDebtSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Catat Hutang / Piutang", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DebtKind.entries.forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
                    }
                }
                OutlinedTextField(value = person, onValueChange = { person = it.take(60) }, label = { Text("Nama Pihak") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.replace(',', '.') },
                    label = { Text("Nominal (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DatePickerField(label = "Jatuh Tempo (opsional)", isoDate = dueDate, onDateSelected = { dueDate = it })
                OutlinedTextField(value = note, onValueChange = { note = it.take(160) }, label = { Text("Catatan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (person.isNotBlank() && amt > 0.0) {
                            onAddDebt(kind, person, amt, dueDate.ifBlank { null }, note.ifBlank { null })
                            showDebtSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) { Text("Simpan Catatan") }
            }
        }
    }

    payDebtTarget?.let { debt ->
        var amountText by remember(debt.id) {
            mutableStateOf(Formatters.formatAmountInput((debt.amount - debt.paidAmount).coerceAtLeast(0.0)))
        }
        AlertDialog(
            onDismissRequest = { payDebtTarget = null },
            title = { Text("Bayar ${debt.kind.label} · ${debt.person}") },
            text = {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.replace(',', '.') },
                    label = { Text("Nominal Pembayaran (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onPayDebt(debt.id, amt)
                        payDebtTarget = null
                    }
                }) { Text("Catat") }
            },
            dismissButton = {
                TextButton(onClick = { payDebtTarget = null }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun EmptyPlanningCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
        )
    }
}
