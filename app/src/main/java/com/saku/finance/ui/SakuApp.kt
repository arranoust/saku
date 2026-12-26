package com.saku.finance.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.ui.components.TransactionSheet
import com.saku.finance.ui.screens.OverviewScreen
import com.saku.finance.ui.screens.PlanningScreen
import com.saku.finance.ui.screens.SettingsScreen
import com.saku.finance.ui.screens.TransactionsScreen
import com.saku.finance.ui.screens.WalletsScreen
import com.saku.finance.ui.state.SakuViewModel
import com.saku.finance.ui.theme.SakuTheme

private enum class SakuRoute(val route: String, val label: String, val icon: ImageVector) {
    OVERVIEW("overview", "Ringkasan", Icons.Rounded.Dashboard),
    TRANSACTIONS("transactions", "Transaksi", Icons.Rounded.ReceiptLong),
    WALLETS("wallets", "Dompet", Icons.Rounded.AccountBalanceWallet),
    PLANNING("planning", "Rencana", Icons.Rounded.CalendarMonth),
    SETTINGS("settings", "Setelan", Icons.Rounded.Settings),
}

@Composable
fun SakuApp(viewModel: SakuViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: SakuRoute.OVERVIEW.route

    var txSheetOpen by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<Transaction?>(null) }
    var defaultTxType by remember { mutableStateOf(TransactionType.EXPENSE) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateTo: (SakuRoute) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openNewTx: (TransactionType) -> Unit = { type ->
        editingTx = null
        defaultTxType = type
        txSheetOpen = true
    }

    val openEditTx: (Transaction) -> Unit = { tx ->
        editingTx = tx
        defaultTxType = tx.type
        txSheetOpen = true
    }

    SakuTheme(
        themeMode = uiState.preferences.themeMode,
        useDynamicColor = uiState.preferences.useDynamicColor,
        seedColorHex = uiState.preferences.seedColorHex,
        cornerStyle = uiState.preferences.cornerStyle,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentRoute == SakuRoute.OVERVIEW.route || currentRoute == SakuRoute.TRANSACTIONS.route) {
                    FloatingActionButton(
                        onClick = { openNewTx(TransactionType.EXPENSE) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Catat transaksi")
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    SakuRoute.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateTo(dest) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            if (!uiState.isReady) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                NavHost(
                    navController = navController,
                    startDestination = SakuRoute.OVERVIEW.route,
                    modifier = Modifier.padding(innerPadding),
                ) {
                    composable(SakuRoute.OVERVIEW.route) {
                        OverviewScreen(
                            uiState = uiState,
                            onShiftMonth = viewModel::shiftMonth,
                            onToggleMasked = viewModel::toggleMasked,
                            onOpenNewTx = openNewTx,
                            onEditTx = openEditTx,
                            onNavigateTransactions = { navigateTo(SakuRoute.TRANSACTIONS) },
                            onNavigatePlanning = { navigateTo(SakuRoute.PLANNING) },
                            onLoadSampleData = viewModel::loadSampleData,
                        )
                    }
                    composable(SakuRoute.TRANSACTIONS.route) {
                        TransactionsScreen(
                            uiState = uiState,
                            onEditTx = openEditTx,
                            onDuplicateTx = viewModel::duplicateTransaction,
                            onDeleteTx = viewModel::deleteTransaction,
                            onBuildCsv = viewModel::buildCsv,
                            onNotify = viewModel::notifyMessage,
                        )
                    }
                    composable(SakuRoute.WALLETS.route) {
                        WalletsScreen(
                            uiState = uiState,
                            onSaveWallet = viewModel::saveWallet,
                            onDeleteWallet = viewModel::deleteWallet,
                            onAddGoal = viewModel::addGoal,
                            onDepositGoal = viewModel::depositGoal,
                            onDeleteGoal = viewModel::deleteGoal,
                        )
                    }
                    composable(SakuRoute.PLANNING.route) {
                        PlanningScreen(
                            uiState = uiState,
                            onShiftMonth = viewModel::shiftMonth,
                            onUpsertBudget = viewModel::upsertBudget,
                            onDeleteBudget = viewModel::deleteBudget,
                            onAddRecurring = viewModel::addRecurring,
                            onPayRecurring = viewModel::payRecurring,
                            onDeleteRecurring = viewModel::deleteRecurring,
                            onAddDebt = viewModel::addDebt,
                            onPayDebt = viewModel::payDebt,
                            onDeleteDebt = viewModel::deleteDebt,
                        )
                    }
                    composable(SakuRoute.SETTINGS.route) {
                        SettingsScreen(
                            uiState = uiState,
                            onUpdatePreferences = viewModel::updatePreferences,
                            onBuildBackupJson = viewModel::buildBackupJson,
                            onImportBackupJson = viewModel::importBackupJson,
                            onLoadSampleData = viewModel::loadSampleData,
                            onClearAllData = viewModel::clearAllData,
                            onNotify = viewModel::notifyMessage,
                        )
                    }
                }
            }
        }

        if (txSheetOpen) {
            TransactionSheet(
                editingTx = editingTx,
                defaultType = defaultTxType,
                wallets = uiState.wallets,
                currency = uiState.preferences.currency,
                onDismiss = { txSheetOpen = false },
                onGoToWallets = { navigateTo(SakuRoute.WALLETS) },
                onSave = { id, type, amount, category, title, note, date, walletId, toWalletId, tags, createdAt ->
                    viewModel.saveTransaction(
                        id = id,
                        type = type,
                        amount = amount,
                        category = category,
                        title = title,
                        note = note,
                        date = date,
                        walletId = walletId,
                        toWalletId = toWalletId,
                        tags = tags,
                        createdAt = createdAt,
                        onSuccess = { txSheetOpen = false },
                    )
                },
                onDelete = viewModel::deleteTransaction,
            )
        }
    }
}
