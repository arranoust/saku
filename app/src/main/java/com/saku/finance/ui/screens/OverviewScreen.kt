package com.saku.finance.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.ui.components.CashflowBarChart
import com.saku.finance.ui.components.CategoryDonutChart
import com.saku.finance.ui.components.MonthSelectorPill
import com.saku.finance.ui.components.TransactionRow
import com.saku.finance.ui.state.SakuUiState
import com.saku.finance.ui.theme.LocalSakuColors
import com.saku.finance.util.Formatters
import kotlin.math.roundToInt

@Composable
fun OverviewScreen(
    uiState: SakuUiState,
    onShiftMonth: (Long) -> Unit,
    onToggleMasked: () -> Unit,
    onOpenNewTx: (TransactionType) -> Unit,
    onEditTx: (Transaction) -> Unit,
    onNavigateTransactions: () -> Unit,
    onNavigatePlanning: () -> Unit,
    onLoadSampleData: () -> Unit,
) {
    val currency = uiState.preferences.currency
    val masked = uiState.preferences.masked
    val sakuColors = LocalSakuColors.current

    val netCashflow = uiState.monthIncome - uiState.monthExpense
    val savingsRate = if (uiState.monthIncome > 0.0) {
        (((uiState.monthIncome - uiState.monthExpense) / uiState.monthIncome) * 100.0).roundToInt()
    } else {
        0
    }

    val monthTransactions = remember(uiState.transactions, uiState.selectedMonth) {
        uiState.transactions.filter { it.date.startsWith(uiState.selectedMonth) }.take(5)
    }

    val monthBudgets = remember(uiState.budgets, uiState.selectedMonth) {
        uiState.budgets.filter { it.monthKey == uiState.selectedMonth }
    }

    val firstName = uiState.preferences.displayName.trim().substringBefore(" ").ifBlank { "Teman" }
    val isEmpty = uiState.wallets.isEmpty() && uiState.transactions.isEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Halo, $firstName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ringkasan keuangan pribadi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MonthSelectorPill(
                        monthKey = uiState.selectedMonth,
                        onPrevious = { onShiftMonth(-1) },
                        onNext = { onShiftMonth(1) },
                    )
                }
            }
        }

        if (isEmpty) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = "Selamat datang di Saku",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Data keuangan tersimpan 100% lokal di perangkat ini tanpa akun atau internet. Muat data contoh atau tambahkan dompet pertamamu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onLoadSampleData) {
                                Text("Muat Data Contoh")
                            }
                            FilledTonalButton(onClick = { onOpenNewTx(TransactionType.EXPENSE) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Catat")
                            }
                        }
                    }
                }
            }
        } else {
            // Hero Balance Card (Material You primaryContainer)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total Saldo Aktif",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                            IconButton(onClick = onToggleMasked, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Sembunyikan saldo",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }

                        Text(
                            text = Formatters.formatMoney(uiState.totalBalance, currency, masked),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickActionPill(
                                icon = Icons.Rounded.ArrowUpward,
                                label = "Keluar",
                                onClick = { onOpenNewTx(TransactionType.EXPENSE) },
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.ArrowDownward,
                                label = "Masuk",
                                onClick = { onOpenNewTx(TransactionType.INCOME) },
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.SwapHoriz,
                                label = "Transfer",
                                onClick = { onOpenNewTx(TransactionType.TRANSFER) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Monthly Summary Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricMiniCard(
                        title = "Pemasukan",
                        value = Formatters.formatMoney(uiState.monthIncome, currency, masked),
                        valueColor = sakuColors.income,
                        modifier = Modifier.weight(1f),
                    )
                    MetricMiniCard(
                        title = "Pengeluaran",
                        value = Formatters.formatMoney(uiState.monthExpense, currency, masked),
                        valueColor = sakuColors.expense,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Arus Kas Bersih",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = Formatters.formatMoney(netCashflow, currency, masked),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (netCashflow >= 0) sakuColors.income else sakuColors.expense,
                            )
                        }
                        Surface(
                            color = if (savingsRate >= 0) sakuColors.incomeContainer else sakuColors.expenseContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = "Tabungan $savingsRate%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (savingsRate >= 0) sakuColors.income else sakuColors.expense,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Cashflow 6-Month Bar Chart
            item {
                SectionCard(title = "Tren Arus Kas") {
                    CashflowBarChart(
                        data = uiState.sixMonthData,
                        currency = currency,
                        masked = masked,
                    )
                }
            }

            // Category Donut Chart
            item {
                SectionCard(title = "Pengeluaran per Kategori") {
                    CategoryDonutChart(
                        slices = uiState.categorySlices,
                        totalExpense = uiState.monthExpense,
                        currency = currency,
                        masked = masked,
                    )
                }
            }

            // Budget Snapshot
            if (monthBudgets.isNotEmpty()) {
                item {
                    SectionCard(
                        title = "Anggaran Bulan Ini",
                        actionLabel = "Kelola",
                        onAction = onNavigatePlanning,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            monthBudgets.take(4).forEach { b ->
                                val spent = uiState.monthExpenseByCategory[b.category] ?: 0.0
                                val ratio = if (b.limitAmount > 0) (spent / b.limitAmount).toFloat() else 0f
                                val barColor = when {
                                    ratio >= 1f -> sakuColors.expense
                                    ratio >= 0.8f -> sakuColors.warning
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = b.category,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (masked) "••••" else "${Formatters.formatCompactMoney(spent, currency)} / ${Formatters.formatCompactMoney(b.limitAmount, currency)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = barColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Transaksi Terbaru",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            TextButton(onClick = onNavigateTransactions) {
                                Text("Semua")
                            }
                        }

                        if (monthTransactions.isEmpty()) {
                            Text(
                                text = "Belum ada transaksi pada bulan ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                            )
                        } else {
                            monthTransactions.forEachIndexed { idx, tx ->
                                TransactionRow(
                                    tx = tx,
                                    walletNames = uiState.walletNames,
                                    currency = currency,
                                    masked = masked,
                                    onClick = { onEditTx(tx) },
                                )
                                if (idx < monthTransactions.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun MetricMiniCard(
    title: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
            }
            content()
        }
    }
}
