package com.saku.finance.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class CurrencyCode(
    val label: String,
    val languageTag: String,
    val symbol: String,
    val decimals: Int,
) {
    IDR("Rupiah (IDR)", "id-ID", "Rp", 0),
    USD("Dolar AS (USD)", "en-US", "$", 2),
    EUR("Euro (EUR)", "de-DE", "€", 2),
    SGD("Dolar Singapura (SGD)", "en-SG", "S$", 2),
    MYR("Ringgit (MYR)", "ms-MY", "RM", 2),
}

@Serializable
enum class WalletType(val label: String) {
    CASH("Tunai"),
    BANK("Rekening Bank"),
    EWALLET("E-Wallet"),
    INVESTMENT("Investasi"),
    CREDIT("Kartu Kredit"),
}

@Serializable
enum class TransactionType(val label: String) {
    EXPENSE("Pengeluaran"),
    INCOME("Pemasukan"),
    TRANSFER("Transfer"),
}

@Serializable
enum class DebtKind(val label: String) {
    PAYABLE("Hutang"),
    RECEIVABLE("Piutang"),
}

@Serializable
enum class DebtStatus(val label: String) {
    OPEN("Belum Lunas"),
    SETTLED("Lunas"),
}

@Serializable
enum class RecurringFrequency(val label: String) {
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan"),
    YEARLY("Tahunan"),
}

@Serializable
enum class ThemeMode(val label: String) {
    LIGHT("Terang"),
    DARK("Gelap"),
    SYSTEM("Sistem"),
}

@Serializable
enum class CornerStyle(val label: String) {
    MINIMAL("Ringkas"),
    STANDARD("Standar"),
    EXPRESSIVE("Ekspresif"),
}

@Serializable
enum class NavTab(val route: String, val label: String, val required: Boolean = false) {
    OVERVIEW("overview", "Ringkasan"),
    TRANSACTIONS("transactions", "Transaksi"),
    WALLETS("wallets", "Dompet"),
    GOALS("goals", "Tabungan"),
    PLANNING("planning", "Rencana"),
    SETTINGS("settings", "Setelan", required = true);

    companion object {
        val DEFAULT_ACTIVE = listOf(OVERVIEW, TRANSACTIONS, WALLETS, PLANNING, SETTINGS)
        const val MIN_TABS = 2
        const val MAX_TABS = 5

        fun sanitize(raw: List<NavTab>): List<NavTab> {
            val distinct = raw.distinct().toMutableList()
            if (!distinct.contains(SETTINGS)) {
                if (distinct.size >= MAX_TABS) distinct[distinct.lastIndex] = SETTINGS
                else distinct.add(SETTINGS)
            }
            val capped = distinct.take(MAX_TABS).toMutableList()
            if (!capped.contains(SETTINGS)) {
                capped[capped.lastIndex] = SETTINGS
            }
            if (capped.size < MIN_TABS) {
                if (!capped.contains(OVERVIEW)) capped.add(0, OVERVIEW)
                else capped.add(0, TRANSACTIONS)
            }
            return capped
        }
    }
}

@Serializable
data class UserPreferences(
    val displayName: String = "Pengguna Saku",
    val currency: CurrencyCode = CurrencyCode.IDR,
    val useDynamicColor: Boolean = true,
    val seedColorHex: String = "#2E6A4F",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cornerStyle: CornerStyle = CornerStyle.STANDARD,
    val masked: Boolean = false,
    val navTabs: List<NavTab> = NavTab.DEFAULT_ACTIVE,
)

@Serializable
data class Wallet(
    val id: String,
    val name: String,
    val type: WalletType,
    val initialBalance: Double,
    val colorHex: String,
    val note: String? = null,
    val createdAt: Long = 0L,
)

@Serializable
data class Transaction(
    val id: String,
    val type: TransactionType,
    val amount: Double,
    val category: String,
    val title: String,
    val note: String? = null,
    val date: String, // YYYY-MM-DD
    val walletId: String,
    val toWalletId: String? = null,
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
)

@Serializable
data class Budget(
    val id: String,
    val category: String,
    val monthKey: String, // YYYY-MM
    val limitAmount: Double,
)

@Serializable
data class SavingsGoal(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val deadline: String? = null, // YYYY-MM-DD
    val colorHex: String,
    val createdAt: Long = 0L,
)

@Serializable
data class Debt(
    val id: String,
    val kind: DebtKind,
    val person: String,
    val amount: Double,
    val paidAmount: Double,
    val dueDate: String? = null, // YYYY-MM-DD
    val note: String? = null,
    val status: DebtStatus,
    val createdAt: Long = 0L,
)

@Serializable
data class RecurringBill(
    val id: String,
    val title: String,
    val type: TransactionType, // INCOME or EXPENSE
    val amount: Double,
    val category: String,
    val walletId: String,
    val frequency: RecurringFrequency,
    val nextDate: String, // YYYY-MM-DD
    val createdAt: Long = 0L,
)

@Serializable
data class SakuBackup(
    val version: Int = 1,
    val exportedAt: String,
    val preferences: UserPreferences = UserPreferences(),
    val wallets: List<Wallet> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val recurring: List<RecurringBill> = emptyList(),
)
