package com.saku.finance.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.saku.finance.ui.components.ScreenHeader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.ui.components.TransactionRow
import com.saku.finance.ui.state.SakuUiState
import com.saku.finance.ui.theme.LocalSakuColors
import com.saku.finance.util.Formatters

@Composable
fun TransactionsScreen(
    uiState: SakuUiState,
    onEditTx: (Transaction) -> Unit,
    onDuplicateTx: (Transaction) -> Unit,
    onDeleteTx: (String) -> Unit,
    onBuildCsv: (List<Transaction>) -> String,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val currency = uiState.preferences.currency
    val masked = uiState.preferences.masked
    val sakuColors = LocalSakuColors.current

    var query by remember { mutableStateOf("") }
    var scopeAll by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var walletFilter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(uiState.transactions, uiState.selectedMonth, query, scopeAll, typeFilter, walletFilter) {
        val q = query.trim().lowercase()
        uiState.transactions.filter { tx ->
            if (!scopeAll && !tx.date.startsWith(uiState.selectedMonth)) return@filter false
            if (typeFilter != null && tx.type != typeFilter) return@filter false
            if (walletFilter != null && tx.walletId != walletFilter && tx.toWalletId != walletFilter) return@filter false
            if (q.isNotEmpty()) {
                val hay = "${tx.title} ${tx.category} ${tx.note ?: ""} ${tx.tags.joinToString(" ")}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }
    }

    val totals = remember(filtered) {
        val inc = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val exp = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        Triple(inc, exp, inc - exp)
    }

    val grouped = remember(filtered) {
        filtered.groupBy { it.date }.toSortedMap(compareByDescending { it })
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val csv = onBuildCsv(filtered)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            }
        }.onSuccess {
            onNotify("File CSV berhasil disimpan.")
        }.onFailure {
            onNotify("Gagal mengekspor CSV.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Transaksi",
                subtitle = if (scopeAll) "Semua periode · ${filtered.size} catatan"
                else "${Formatters.formatMonthLabel(uiState.selectedMonth)} · ${filtered.size} catatan",
                trailing = {
                    IconButton(
                        onClick = {
                            val suffix = if (scopeAll) "semua" else uiState.selectedMonth
                            csvLauncher.launch("saku-transaksi-$suffix.csv")
                        },
                        enabled = filtered.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Ekspor CSV")
                    }
                },
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari judul, kategori, catatan, tag...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = !scopeAll,
                    onClick = { scopeAll = false },
                    label = { Text("Bulan ini") },
                )
                FilterChip(
                    selected = scopeAll,
                    onClick = { scopeAll = true },
                    label = { Text("Semua") },
                )
                TransactionType.entries.forEach { t ->
                    FilterChip(
                        selected = typeFilter == t,
                        onClick = { typeFilter = if (typeFilter == t) null else t },
                        label = { Text(t.label) },
                    )
                }
                uiState.wallets.forEach { w ->
                    FilterChip(
                        selected = walletFilter == w.id,
                        onClick = { walletFilter = if (walletFilter == w.id) null else w.id },
                        label = { Text(w.name) },
                    )
                }
            }
        }

        // Totals strip
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.large,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompactTotal("Masuk", Formatters.formatCompactMoney(totals.first, currency), masked, sakuColors.income)
                    CompactTotal("Keluar", Formatters.formatCompactMoney(totals.second, currency), masked, sakuColors.expense)
                    CompactTotal(
                        "Bersih",
                        Formatters.formatCompactMoney(totals.third, currency),
                        masked,
                        if (totals.third >= 0) MaterialTheme.colorScheme.onSurface else sakuColors.expense,
                    )
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Tidak ada transaksi yang cocok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(grouped.entries.toList(), key = { it.key }, contentType = { "tx_group" }) { (dateKey, dayItems) ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = Formatters.formatDateId(dateKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "${dayItems.size} catatan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        dayItems.forEachIndexed { idx, tx ->
                            var menuExpanded by remember(tx.id) { mutableStateOf(false) }
                            TransactionRow(
                                tx = tx,
                                walletNames = uiState.walletNames,
                                currency = currency,
                                masked = masked,
                                onClick = { onEditTx(tx) },
                                trailing = {
                                    Box {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "Aksi transaksi",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Duplikasi") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDuplicateTx(tx)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDeleteTx(tx.id)
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                            if (idx < dayItems.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTotal(
    label: String,
    value: String,
    masked: Boolean,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (masked) "••••" else value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
