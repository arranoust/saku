package com.saku.finance.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.saku.finance.data.model.NavTab
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.ui.components.TransactionSheet
import com.saku.finance.ui.screens.AppearanceSettingsScreen
import com.saku.finance.ui.screens.DataSettingsScreen
import com.saku.finance.ui.screens.GoalsScreen
import com.saku.finance.ui.screens.NavbarSettingsScreen
import com.saku.finance.ui.screens.OverviewScreen
import com.saku.finance.ui.screens.PlanningScreen
import com.saku.finance.ui.screens.ProfileSettingsScreen
import com.saku.finance.ui.screens.SettingsScreen
import com.saku.finance.ui.screens.TransactionsScreen
import com.saku.finance.ui.screens.WalletsScreen
import com.saku.finance.ui.state.SakuViewModel
import com.saku.finance.ui.theme.SakuTheme

private const val ROUTE_SETTINGS_APPEARANCE = "settings/appearance"
private const val ROUTE_SETTINGS_NAVBAR = "settings/navbar"
private const val ROUTE_SETTINGS_PROFILE = "settings/profile"
private const val ROUTE_SETTINGS_DATA = "settings/data"

fun navTabIcon(tab: NavTab): ImageVector = when (tab) {
    NavTab.OVERVIEW -> Icons.Rounded.Dashboard
    NavTab.TRANSACTIONS -> Icons.Rounded.ReceiptLong
    NavTab.WALLETS -> Icons.Rounded.AccountBalanceWallet
    NavTab.GOALS -> Icons.Rounded.Savings
    NavTab.PLANNING -> Icons.Rounded.CalendarMonth
    NavTab.SETTINGS -> Icons.Rounded.Settings
}

@Composable
fun SakuApp(viewModel: SakuViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavTab.OVERVIEW.route
    val activeTabs = uiState.preferences.navTabs
    val isSettingsSubScreen = currentRoute.startsWith("settings/")

    var txSheetOpen by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<Transaction?>(null) }
    var defaultTxType by remember { mutableStateOf(TransactionType.EXPENSE) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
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

    val startRoute = remember { activeTabs.firstOrNull()?.route ?: NavTab.OVERVIEW.route }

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
                if (currentRoute == NavTab.OVERVIEW.route || currentRoute == NavTab.TRANSACTIONS.route) {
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
                if (!isSettingsSubScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        activeTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateToRoute(tab.route) },
                                icon = { Icon(navTabIcon(tab), contentDescription = tab.label) },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            // Transisi sangat ringan (fade singkat / instant exit) agar tetap smooth di HP lama
            NavHost(
                navController = navController,
                startDestination = startRoute,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(durationMillis = 120)) },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 90)) },
            ) {
                composable(NavTab.OVERVIEW.route) {
                    OverviewScreen(
                        uiState = uiState,
                        onShiftMonth = viewModel::shiftMonth,
                        onToggleMasked = viewModel::toggleMasked,
                        onOpenNewTx = openNewTx,
                        onEditTx = openEditTx,
                        onNavigateTransactions = { navigateToRoute(NavTab.TRANSACTIONS.route) },
                        onNavigatePlanning = { navigateToRoute(NavTab.PLANNING.route) },
                        onLoadSampleData = viewModel::loadSampleData,
                    )
                }
                composable(NavTab.TRANSACTIONS.route) {
                    TransactionsScreen(
                        uiState = uiState,
                        onEditTx = openEditTx,
                        onDuplicateTx = viewModel::duplicateTransaction,
                        onDeleteTx = viewModel::deleteTransaction,
                        onBuildCsv = viewModel::buildCsv,
                        onNotify = viewModel::notifyMessage,
                    )
                }
                composable(NavTab.WALLETS.route) {
                    WalletsScreen(
                        uiState = uiState,
                        onSaveWallet = viewModel::saveWallet,
                        onDeleteWallet = viewModel::deleteWallet,
                        onAddGoal = viewModel::addGoal,
                        onDepositGoal = viewModel::depositGoal,
                        onDeleteGoal = viewModel::deleteGoal,
                        showGoalsToggle = !activeTabs.contains(NavTab.GOALS),
                    )
                }
                composable(NavTab.GOALS.route) {
                    GoalsScreen(
                        uiState = uiState,
                        onAddGoal = viewModel::addGoal,
                        onDepositGoal = viewModel::depositGoal,
                        onDeleteGoal = viewModel::deleteGoal,
                    )
                }
                composable(NavTab.PLANNING.route) {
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
                composable(NavTab.SETTINGS.route) {
                    SettingsScreen(
                        uiState = uiState,
                        onOpenAppearance = { navController.navigate(ROUTE_SETTINGS_APPEARANCE) },
                        onOpenNavbar = { navController.navigate(ROUTE_SETTINGS_NAVBAR) },
                        onOpenProfile = { navController.navigate(ROUTE_SETTINGS_PROFILE) },
                        onOpenData = { navController.navigate(ROUTE_SETTINGS_DATA) },
                    )
                }
                composable(ROUTE_SETTINGS_APPEARANCE) {
                    AppearanceSettingsScreen(
                        prefs = uiState.preferences,
                        onBack = { navController.popBackStack() },
                        onUpdatePreferences = viewModel::updatePreferences,
                    )
                }
                composable(ROUTE_SETTINGS_NAVBAR) {
                    NavbarSettingsScreen(
                        activeTabs = uiState.preferences.navTabs,
                        onBack = { navController.popBackStack() },
                        onSaveTabs = viewModel::setNavTabs,
                        onResetTabs = viewModel::resetNavTabs,
                    )
                }
                composable(ROUTE_SETTINGS_PROFILE) {
                    ProfileSettingsScreen(
                        prefs = uiState.preferences,
                        onBack = { navController.popBackStack() },
                        onUpdatePreferences = viewModel::updatePreferences,
                        onNotify = viewModel::notifyMessage,
                    )
                }
                composable(ROUTE_SETTINGS_DATA) {
                    DataSettingsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onBuildBackupJson = viewModel::buildBackupJson,
                        onImportBackupJson = viewModel::importBackupJson,
                        onLoadSampleData = viewModel::loadSampleData,
                        onClearAllData = viewModel::clearAllData,
                        onNotify = viewModel::notifyMessage,
                    )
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
                onGoToWallets = { navigateToRoute(NavTab.WALLETS.route) },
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
