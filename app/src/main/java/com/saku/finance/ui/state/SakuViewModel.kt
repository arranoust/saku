package com.saku.finance.ui.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.saku.finance.data.model.Budget
import com.saku.finance.data.model.Debt
import com.saku.finance.data.model.DebtKind
import com.saku.finance.data.model.NavTab
import com.saku.finance.data.model.RecurringBill
import com.saku.finance.data.model.RecurringFrequency
import com.saku.finance.data.model.SavingsGoal
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.data.model.UserPreferences
import com.saku.finance.data.model.Wallet
import com.saku.finance.data.model.WalletType
import com.saku.finance.data.repository.FinanceRepository
import com.saku.finance.util.FinanceConstants
import com.saku.finance.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Immutable
data class MonthlyBarDatum(
    val monthKey: String,
    val label: String,
    val income: Double,
    val expense: Double,
)

@Immutable
data class CategorySlice(
    val category: String,
    val amount: Double,
    val colorHex: String,
    val percent: Int,
)

@Immutable
data class SakuUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val selectedMonth: String = Formatters.currentMonthKey(),
    val wallets: List<Wallet> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val recurringBills: List<RecurringBill> = emptyList(),
    val walletNames: Map<String, String> = emptyMap(),
    val walletBalances: Map<String, Double> = emptyMap(),
    val totalBalance: Double = 0.0,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val monthExpenseByCategory: Map<String, Double> = emptyMap(),
    val sixMonthData: List<MonthlyBarDatum> = emptyList(),
    val categorySlices: List<CategorySlice> = emptyList(),
)

private data class RawDataBundle(
    val wallets: List<Wallet>,
    val transactions: List<Transaction>,
    val budgets: List<Budget>,
    val goals: List<SavingsGoal>,
    val debts: List<Debt>,
    val recurring: List<RecurringBill>,
)

class SakuViewModel(
    private val repository: FinanceRepository,
) : ViewModel() {
    private val selectedMonthFlow = MutableStateFlow(Formatters.currentMonthKey())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val primaryDataFlow = combine(
        repository.wallets,
        repository.transactions,
        repository.budgets,
    ) { wallets, transactions, budgets ->
        Triple(wallets, transactions, budgets)
    }

    private val secondaryDataFlow = combine(
        repository.goals,
        repository.debts,
        repository.recurringBills,
    ) { goals, debts, recurring ->
        Triple(goals, debts, recurring)
    }

    private val allDataFlow = combine(primaryDataFlow, secondaryDataFlow) { p, s ->
        RawDataBundle(
            wallets = p.first,
            transactions = p.second,
            budgets = p.third,
            goals = s.first,
            debts = s.second,
            recurring = s.third,
        )
    }

    val uiState: StateFlow<SakuUiState> = combine(
        repository.preferences,
        selectedMonthFlow,
        allDataFlow,
    ) { prefs, monthKey, data ->
        computeUiState(prefs, monthKey, data)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SakuUiState(),
        )

    private fun computeUiState(
        prefs: UserPreferences,
        monthKey: String,
        data: RawDataBundle,
    ): SakuUiState {
        val walletNames = data.wallets.associate { it.id to it.name }
        val balances = HashMap<String, Double>(data.wallets.size)
        for (w in data.wallets) balances[w.id] = w.initialBalance

        val monthExpenseByCategory = HashMap<String, Double>()
        var monthIncome = 0.0
        var monthExpense = 0.0

        val sixMonthKeys = (-5L..0L).map { Formatters.shiftMonthKey(monthKey, it) }
        val incomeByMonth = HashMap<String, Double>(6)
        val expenseByMonth = HashMap<String, Double>(6)
        val sixMonthSet = sixMonthKeys.toHashSet()

        for (tx in data.transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    balances[tx.walletId] = (balances[tx.walletId] ?: 0.0) + tx.amount
                }
                TransactionType.EXPENSE -> {
                    balances[tx.walletId] = (balances[tx.walletId] ?: 0.0) - tx.amount
                }
                TransactionType.TRANSFER -> {
                    balances[tx.walletId] = (balances[tx.walletId] ?: 0.0) - tx.amount
                    if (tx.toWalletId != null) {
                        balances[tx.toWalletId] = (balances[tx.toWalletId] ?: 0.0) + tx.amount
                    }
                }
            }

            val txMonth = if (tx.date.length >= 7) tx.date.substring(0, 7) else ""
            if (txMonth == monthKey) {
                if (tx.type == TransactionType.INCOME) {
                    monthIncome += tx.amount
                } else if (tx.type == TransactionType.EXPENSE) {
                    monthExpense += tx.amount
                    monthExpenseByCategory[tx.category] =
                        (monthExpenseByCategory[tx.category] ?: 0.0) + tx.amount
                }
            }
            if (txMonth in sixMonthSet) {
                if (tx.type == TransactionType.INCOME) {
                    incomeByMonth[txMonth] = (incomeByMonth[txMonth] ?: 0.0) + tx.amount
                } else if (tx.type == TransactionType.EXPENSE) {
                    expenseByMonth[txMonth] = (expenseByMonth[txMonth] ?: 0.0) + tx.amount
                }
            }
        }

        val totalBalance = balances.values.sum()

        val sixMonthData = sixMonthKeys.map { key ->
            MonthlyBarDatum(
                monthKey = key,
                label = Formatters.formatMonthShort(key),
                income = incomeByMonth[key] ?: 0.0,
                expense = expenseByMonth[key] ?: 0.0,
            )
        }

        val categorySlices = monthExpenseByCategory.entries
            .sortedByDescending { it.value }
            .map { (category, amount) ->
                val hex = FinanceConstants.EXPENSE_CATEGORIES.firstOrNull { it.id == category }?.colorHex
                    ?: "#64748B"
                val pct = if (monthExpense > 0.0) ((amount / monthExpense) * 100.0).roundToInt() else 0
                CategorySlice(category = category, amount = amount, colorHex = hex, percent = pct)
            }

        return SakuUiState(
            isReady = true,
            preferences = prefs,
            selectedMonth = monthKey,
            wallets = data.wallets,
            transactions = data.transactions,
            budgets = data.budgets,
            goals = data.goals,
            debts = data.debts,
            recurringBills = data.recurring,
            walletNames = walletNames,
            walletBalances = balances,
            totalBalance = totalBalance,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            monthExpenseByCategory = monthExpenseByCategory,
            sixMonthData = sixMonthData,
            categorySlices = categorySlices,
        )
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun shiftMonth(delta: Long) {
        selectedMonthFlow.value = Formatters.shiftMonthKey(selectedMonthFlow.value, delta)
    }

    fun toggleMasked() {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(masked = !it.masked) }
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(transform)
        }
    }

    fun setNavTabs(tabs: List<NavTab>) {
        val clean = NavTab.sanitize(tabs)
        updatePreferences { it.copy(navTabs = clean) }
    }

    fun resetNavTabs() {
        setNavTabs(NavTab.DEFAULT_ACTIVE)
        emitMessage("Navigasi bawah dikembalikan ke default.")
    }

    fun saveWallet(
        id: String? = null,
        name: String,
        type: WalletType,
        initialBalance: Double,
        colorHex: String,
        note: String?,
        createdAt: Long? = null,
    ) {
        viewModelScope.launch {
            val saved = repository.saveWallet(id, name, type, initialBalance, colorHex, note, createdAt)
            if (saved != null) {
                emitMessage(if (id == null) "Dompet \"${saved.name}\" ditambahkan." else "Dompet \"${saved.name}\" diperbarui.")
            } else {
                emitMessage("Nama dompet tidak boleh kosong.")
            }
        }
    }

    fun deleteWallet(id: String, name: String) {
        viewModelScope.launch {
            repository.deleteWallet(id)
            emitMessage("Dompet \"$name\" dihapus.")
        }
    }

    fun saveTransaction(
        id: String? = null,
        type: TransactionType,
        amount: Double,
        category: String,
        title: String,
        note: String?,
        date: String,
        walletId: String,
        toWalletId: String?,
        tags: List<String>,
        createdAt: Long? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveTransaction(id, type, amount, category, title, note, date, walletId, toWalletId, tags, createdAt)
                .onSuccess {
                    emitMessage(if (id == null) "Transaksi dicatat." else "Transaksi diperbarui.")
                    onSuccess()
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Gagal menyimpan transaksi.")
                }
        }
    }

    fun duplicateTransaction(tx: Transaction) {
        saveTransaction(
            id = null,
            type = tx.type,
            amount = tx.amount,
            category = tx.category,
            title = "${tx.title} (Salinan)",
            note = tx.note,
            date = tx.date,
            walletId = tx.walletId,
            toWalletId = tx.toWalletId,
            tags = tx.tags,
        )
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            emitMessage("Transaksi dihapus.")
        }
    }

    fun upsertBudget(category: String, limitAmount: Double) {
        val monthKey = selectedMonthFlow.value
        viewModelScope.launch {
            repository.upsertBudget(category, monthKey, limitAmount)
                .onSuccess { emitMessage("Anggaran $category disimpan.") }
                .onFailure { emitMessage(it.message ?: "Gagal menyimpan anggaran.") }
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.deleteBudget(id)
            emitMessage("Anggaran dihapus.")
        }
    }

    fun addGoal(name: String, targetAmount: Double, currentAmount: Double, deadline: String?, colorHex: String) {
        viewModelScope.launch {
            repository.addGoal(name, targetAmount, currentAmount, deadline, colorHex)
                .onSuccess { emitMessage("Target \"$name\" ditambahkan.") }
                .onFailure { emitMessage(it.message ?: "Gagal menambah target.") }
        }
    }

    fun depositGoal(id: String, addAmount: Double) {
        viewModelScope.launch {
            repository.depositGoal(id, addAmount)
                .onSuccess { emitMessage("Setoran tabungan berhasil dicatat.") }
                .onFailure { emitMessage(it.message ?: "Nominal setoran tidak valid.") }
        }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            repository.deleteGoal(id)
            emitMessage("Target tabungan dihapus.")
        }
    }

    fun addDebt(kind: DebtKind, person: String, amount: Double, dueDate: String?, note: String?) {
        viewModelScope.launch {
            repository.addDebt(kind, person, amount, dueDate, note)
                .onSuccess { emitMessage("Catatan ${kind.label.lowercase()} ditambahkan.") }
                .onFailure { emitMessage(it.message ?: "Gagal menyimpan catatan.") }
        }
    }

    fun payDebt(id: String, payAmount: Double) {
        viewModelScope.launch {
            repository.payDebt(id, payAmount)
                .onSuccess { settled ->
                    emitMessage(if (settled) "Pembayaran dicatat. Status sekarang Lunas." else "Cicilan berhasil dicatat.")
                }
                .onFailure { emitMessage(it.message ?: "Gagal mencatat pembayaran.") }
        }
    }

    fun deleteDebt(id: String) {
        viewModelScope.launch {
            repository.deleteDebt(id)
            emitMessage("Catatan hutang/piutang dihapus.")
        }
    }

    fun addRecurring(
        title: String,
        type: TransactionType,
        amount: Double,
        category: String,
        walletId: String,
        frequency: RecurringFrequency,
        nextDate: String,
    ) {
        viewModelScope.launch {
            repository.addRecurring(title, type, amount, category, walletId, frequency, nextDate)
                .onSuccess { emitMessage("Jadwal rutin \"$title\" ditambahkan.") }
                .onFailure { emitMessage(it.message ?: "Gagal menambah jadwal rutin.") }
        }
    }

    fun payRecurring(id: String) {
        viewModelScope.launch {
            repository.payRecurring(id)
                .onSuccess { nextDate ->
                    emitMessage("Transaksi dicatat. Jadwal berikutnya: ${Formatters.formatDateId(nextDate)}.")
                }
                .onFailure { emitMessage(it.message ?: "Gagal mencatat tagihan rutin.") }
        }
    }

    fun deleteRecurring(id: String) {
        viewModelScope.launch {
            repository.deleteRecurring(id)
            emitMessage("Jadwal rutin dihapus.")
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleData()
            emitMessage("Data contoh berhasil dimuat.")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            emitMessage("Semua data lokal telah dihapus.")
        }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { count -> emitMessage("Backup berhasil dipulihkan ($count transaksi).") }
                .onFailure { emitMessage("File backup JSON tidak valid.") }
        }
    }

    fun buildCsv(transactions: List<Transaction>): String {
        return repository.buildCsv(transactions, uiState.value.walletNames)
    }

    fun notifyMessage(text: String) {
        emitMessage(text)
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SakuViewModel(repository) as T
        }
    }
}
