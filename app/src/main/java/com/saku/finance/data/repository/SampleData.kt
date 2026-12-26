package com.saku.finance.data.repository

import com.saku.finance.data.model.Budget
import com.saku.finance.data.model.Debt
import com.saku.finance.data.model.RecurringBill
import com.saku.finance.data.model.RecurringFrequency
import com.saku.finance.data.model.SavingsGoal
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.data.model.Wallet
import com.saku.finance.data.model.WalletType
import com.saku.finance.util.Formatters
import java.time.YearMonth

data class SampleDataset(
    val wallets: List<Wallet>,
    val transactions: List<Transaction>,
    val budgets: List<Budget>,
    val goals: List<SavingsGoal>,
    val debts: List<Debt>,
    val recurring: List<RecurringBill>,
)

object SampleData {
    fun build(): SampleDataset {
        val month = Formatters.currentMonthKey()
        val ym = YearMonth.parse(month)
        val today = Formatters.todayIso()
        val now = System.currentTimeMillis()
        fun day(n: Int): String = "$month-${n.coerceIn(1, 28).toString().padStart(2, '0')}"

        return SampleDataset(
            wallets = listOf(
                Wallet(
                    id = "wallet_bca_demo",
                    name = "Bank BCA",
                    type = WalletType.BANK,
                    initialBalance = 8_500_000.0,
                    colorHex = "#0061A4",
                    note = "Rekening gaji & tabungan harian",
                    createdAt = now - 2000L,
                ),
                Wallet(
                    id = "wallet_cash_demo",
                    name = "Dompet Tunai",
                    type = WalletType.CASH,
                    initialBalance = 750_000.0,
                    colorHex = "#2E6A4F",
                    note = "Uang pegangan harian",
                    createdAt = now - 1000L,
                ),
            ),
            transactions = listOf(
                Transaction(
                    id = "tx_salary_demo",
                    type = TransactionType.INCOME,
                    amount = 9_500_000.0,
                    category = "Gaji",
                    title = "Gaji Bulanan",
                    note = "Transfer payroll kantor",
                    date = day(1),
                    walletId = "wallet_bca_demo",
                    tags = listOf("rutin"),
                    createdAt = now - 400L,
                ),
                Transaction(
                    id = "tx_food_demo",
                    type = TransactionType.EXPENSE,
                    amount = 185_000.0,
                    category = "Makan & Minum",
                    title = "Belanja dapur & makan siang",
                    date = today,
                    walletId = "wallet_cash_demo",
                    createdAt = now - 100L,
                ),
                Transaction(
                    id = "tx_bill_demo",
                    type = TransactionType.EXPENSE,
                    amount = 420_000.0,
                    category = "Tagihan",
                    title = "Listrik & internet rumah",
                    date = day(5),
                    walletId = "wallet_bca_demo",
                    tags = listOf("tagihan"),
                    createdAt = now - 300L,
                ),
                Transaction(
                    id = "tx_transport_demo",
                    type = TransactionType.EXPENSE,
                    amount = 260_000.0,
                    category = "Transportasi",
                    title = "Isi bensin & tol",
                    date = day(8),
                    walletId = "wallet_bca_demo",
                    createdAt = now - 200L,
                ),
            ),
            budgets = listOf(
                Budget(
                    id = "budget_food_demo",
                    category = "Makan & Minum",
                    monthKey = month,
                    limitAmount = 2_000_000.0,
                ),
                Budget(
                    id = "budget_transport_demo",
                    category = "Transportasi",
                    monthKey = month,
                    limitAmount = 800_000.0,
                ),
            ),
            goals = listOf(
                SavingsGoal(
                    id = "goal_emergency_demo",
                    name = "Dana Darurat",
                    targetAmount = 25_000_000.0,
                    currentAmount = 8_500_000.0,
                    deadline = "${ym.year + 1}-06-30",
                    colorHex = "#2E6A4F",
                    createdAt = now,
                ),
            ),
            debts = emptyList(),
            recurring = listOf(
                RecurringBill(
                    id = "rec_internet_demo",
                    title = "Langganan Internet Rumah",
                    type = TransactionType.EXPENSE,
                    amount = 320_000.0,
                    category = "Tagihan",
                    walletId = "wallet_bca_demo",
                    frequency = RecurringFrequency.MONTHLY,
                    nextDate = day(25),
                    createdAt = now,
                ),
            ),
        )
    }
}
