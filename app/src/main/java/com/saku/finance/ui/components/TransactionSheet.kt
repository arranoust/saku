package com.saku.finance.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.saku.finance.data.model.CurrencyCode
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.data.model.Wallet
import com.saku.finance.util.FinanceConstants
import com.saku.finance.util.Formatters

private val QUICK_AMOUNTS_IDR = listOf(25_000L, 50_000L, 100_000L, 250_000L)
private val QUICK_AMOUNTS_OTHER = listOf(10L, 25L, 50L, 100L)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(
    editingTx: Transaction?,
    defaultType: TransactionType,
    wallets: List<Wallet>,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onGoToWallets: () -> Unit,
    onSave: (
        id: String?,
        type: TransactionType,
        amount: Double,
        category: String,
        title: String,
        note: String?,
        date: String,
        walletId: String,
        toWalletId: String?,
        tags: List<String>,
        createdAt: Long?,
    ) -> Unit,
    onDelete: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember(editingTx, defaultType) { mutableStateOf(editingTx?.type ?: defaultType) }
    var amountText by remember(editingTx) {
        mutableStateOf(editingTx?.let { Formatters.formatAmountInput(it.amount) } ?: "")
    }
    var title by remember(editingTx) { mutableStateOf(editingTx?.title ?: "") }
    var category by remember(editingTx, defaultType) {
        mutableStateOf(
            editingTx?.category ?: when (defaultType) {
                TransactionType.INCOME -> FinanceConstants.INCOME_CATEGORIES.first().id
                TransactionType.EXPENSE -> FinanceConstants.EXPENSE_CATEGORIES.first().id
                TransactionType.TRANSFER -> "Transfer"
            },
        )
    }
    var walletId by remember(editingTx, wallets) {
        mutableStateOf(editingTx?.walletId ?: wallets.firstOrNull()?.id ?: "")
    }
    var toWalletId by remember(editingTx, wallets) {
        mutableStateOf(
            editingTx?.toWalletId
                ?: wallets.getOrNull(1)?.id
                ?: wallets.firstOrNull()?.id
                ?: "",
        )
    }
    var date by remember(editingTx) { mutableStateOf(editingTx?.date ?: Formatters.todayIso()) }
    var note by remember(editingTx) { mutableStateOf(editingTx?.note ?: "") }
    var tagsText by remember(editingTx) { mutableStateOf(editingTx?.tags?.joinToString(", ") ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickAmounts = if (currency == CurrencyCode.IDR) QUICK_AMOUNTS_IDR else QUICK_AMOUNTS_OTHER
    val categories = if (type == TransactionType.INCOME) {
        FinanceConstants.INCOME_CATEGORIES
    } else {
        FinanceConstants.EXPENSE_CATEGORIES
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingTx == null) "Catat Transaksi" else "Ubah Transaksi",
                    style = MaterialTheme.typography.titleLarge,
                )
                if (editingTx != null) {
                    IconButton(onClick = {
                        onDelete(editingTx.id)
                        onDismiss()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Hapus transaksi",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (wallets.isEmpty()) {
                Text(
                    text = "Kamu belum memiliki dompet untuk mencatat transaksi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        onDismiss()
                        onGoToWallets()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Buat Dompet Sekarang")
                }
                Spacer(modifier = Modifier.height(8.dp))
                return@Column
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    TransactionType.EXPENSE,
                    TransactionType.INCOME,
                    TransactionType.TRANSFER,
                )
                options.forEachIndexed { idx, option ->
                    SegmentedButton(
                        selected = type == option,
                        onClick = {
                            type = option
                            category = when (option) {
                                TransactionType.INCOME -> FinanceConstants.INCOME_CATEGORIES.first().id
                                TransactionType.EXPENSE -> FinanceConstants.EXPENSE_CATEGORIES.first().id
                                TransactionType.TRANSFER -> "Transfer"
                            }
                            errorMsg = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                    ) {
                        Text(option.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.replace(',', '.')
                    errorMsg = null
                },
                label = { Text("Nominal (${currency.symbol})") },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                quickAmounts.forEach { preset ->
                    SuggestionChip(
                        onClick = {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            amountText = Formatters.formatAmountInput(current + preset)
                            errorMsg = null
                        },
                        label = { Text("+${Formatters.formatQuickPreset(preset)}") },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Keterangan") },
                placeholder = {
                    Text(if (type == TransactionType.TRANSFER) "cth. Pindah saldo ke tunai" else "cth. Makan siang")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
            )

            DatePickerField(
                label = "Tanggal",
                isoDate = date,
                onDateSelected = { date = it },
            )

            WalletDropdownField(
                label = if (type == TransactionType.TRANSFER) "Dari Dompet" else "Dompet",
                wallets = wallets,
                selectedId = walletId,
                onSelect = { walletId = it },
            )

            if (type == TransactionType.TRANSFER) {
                WalletDropdownField(
                    label = "Ke Dompet",
                    wallets = wallets,
                    selectedId = toWalletId,
                    onSelect = {
                        toWalletId = it
                        errorMsg = null
                    },
                )
            } else {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.id) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(240) },
                label = { Text("Catatan (opsional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                shape = MaterialTheme.shapes.small,
            )

            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Tag dipisah koma (opsional)") },
                placeholder = { Text("cth. kerja, rutin") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount <= 0.0) {
                        errorMsg = "Masukkan nominal lebih dari 0."
                        return@Button
                    }
                    if (walletId.isBlank()) {
                        errorMsg = "Pilih dompet terlebih dahulu."
                        return@Button
                    }
                    if (type == TransactionType.TRANSFER && (toWalletId.isBlank() || toWalletId == walletId)) {
                        errorMsg = "Pilih dompet tujuan yang berbeda."
                        return@Button
                    }
                    val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        editingTx?.id,
                        type,
                        amount,
                        category,
                        title,
                        note.ifBlank { null },
                        date,
                        walletId,
                        if (type == TransactionType.TRANSFER) toWalletId else null,
                        tags,
                        editingTx?.createdAt,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(if (editingTx == null) "Simpan Transaksi" else "Simpan Perubahan")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDropdownField(
    label: String,
    wallets: List<Wallet>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedWallet = wallets.firstOrNull { it.id == selectedId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedWallet?.name ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            wallets.forEach { w ->
                DropdownMenuItem(
                    text = { Text("${w.name} (${w.type.label})") },
                    onClick = {
                        onSelect(w.id)
                        expanded = false
                    },
                )
            }
        }
    }
}
