package com.saku.finance.data.repository

import androidx.room.withTransaction
import com.saku.finance.data.local.PreferencesStore
import com.saku.finance.data.local.SakuDatabase
import com.saku.finance.data.local.toEntity
import com.saku.finance.data.local.toModel
import com.saku.finance.data.model.Budget
import com.saku.finance.data.model.Debt
import com.saku.finance.data.model.DebtKind
import com.saku.finance.data.model.DebtStatus
import com.saku.finance.data.model.RecurringBill
import com.saku.finance.data.model.RecurringFrequency
import com.saku.finance.data.model.SakuBackup
import com.saku.finance.data.model.SavingsGoal
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.data.model.UserPreferences
import com.saku.finance.data.model.Wallet
import com.saku.finance.data.model.WalletType
import com.saku.finance.util.Formatters
import com.saku.finance.util.sanitizeHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FinanceRepository(
    private val db: SakuDatabase,
    private val preferencesStore: PreferencesStore,
) {
    private val walletDao = db.walletDao()
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val goalDao = db.goalDao()
    private val debtDao = db.debtDao()
    private val recurringDao = db.recurringDao()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val preferences: Flow<UserPreferences> = preferencesStore.preferencesFlow
    val wallets: Flow<List<Wallet>> = walletDao.observeAll().map { list -> list.map { it.toModel() } }
    val transactions: Flow<List<Transaction>> = transactionDao.observeAll().map { list -> list.map { it.toModel() } }
    val budgets: Flow<List<Budget>> = budgetDao.observeAll().map { list -> list.map { it.toModel() } }
    val goals: Flow<List<SavingsGoal>> = goalDao.observeAll().map { list -> list.map { it.toModel() } }
    val debts: Flow<List<Debt>> = debtDao.observeAll().map { list -> list.map { it.toModel() } }
    val recurringBills: Flow<List<RecurringBill>> = recurringDao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        preferencesStore.update(transform)
    }

    // --- Wallets ---
    suspend fun saveWallet(
        id: String? = null,
        name: String,
        type: WalletType,
        initialBalance: Double,
        colorHex: String,
        note: String?,
        createdAt: Long? = null,
    ): Wallet? = withContext(Dispatchers.IO) {
        val cleanName = name.trim().take(50)
        if (cleanName.isBlank()) return@withContext null
        val wallet = Wallet(
            id = id ?: Formatters.generateId("wal"),
            name = cleanName,
            type = type,
            initialBalance = if (initialBalance.isFinite()) initialBalance else 0.0,
            colorHex = sanitizeHex(colorHex),
            note = note?.trim()?.take(160)?.ifBlank { null },
            createdAt = createdAt ?: System.currentTimeMillis(),
        )
        walletDao.upsert(wallet.toEntity())
        wallet
    }

    suspend fun deleteWallet(id: String) = withContext(Dispatchers.IO) {
        db.withTransaction {
            transactionDao.deleteByWalletId(id)
            recurringDao.deleteByWalletId(id)
            walletDao.deleteById(id)
        }
    }

    // --- Transactions ---
    suspend fun saveTransaction(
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
    ): Result<Transaction> = withContext(Dispatchers.IO) {
        if (!amount.isFinite() || amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Nominal harus lebih dari 0."))
        }
        if (walletId.isBlank() || walletDao.getById(walletId) == null) {
            return@withContext Result.failure(IllegalArgumentException("Dompet sumber tidak ditemukan."))
        }
        val cleanToWallet = if (type == TransactionType.TRANSFER) {
            if (toWalletId.isNullOrBlank() || toWalletId == walletId) {
                return@withContext Result.failure(IllegalArgumentException("Pilih dompet tujuan yang berbeda."))
            }
            if (walletDao.getById(toWalletId) == null) {
                return@withContext Result.failure(IllegalArgumentException("Dompet tujuan tidak ditemukan."))
            }
            toWalletId
        } else {
            null
        }
        val cleanCategory = if (type == TransactionType.TRANSFER) "Transfer" else category.trim().take(40).ifBlank { "Lainnya" }
        val cleanTitle = title.trim().take(100).ifBlank {
            if (type == TransactionType.TRANSFER) "Transfer Antar Dompet" else cleanCategory
        }
        val cleanTags = tags.map { it.trim().removePrefix("#").take(24) }.filter { it.isNotEmpty() }.distinct().take(8)
        val tx = Transaction(
            id = id ?: Formatters.generateId("tx"),
            type = type,
            amount = amount,
            category = cleanCategory,
            title = cleanTitle,
            note = note?.trim()?.take(240)?.ifBlank { null },
            date = Formatters.sanitizeIsoDate(date),
            walletId = walletId,
            toWalletId = cleanToWallet,
            tags = cleanTags,
            createdAt = createdAt ?: System.currentTimeMillis(),
        )
        transactionDao.upsert(tx.toEntity())
        Result.success(tx)
    }

    suspend fun deleteTransaction(id: String) = withContext(Dispatchers.IO) {
        transactionDao.deleteById(id)
    }

    // --- Budgets ---
    suspend fun upsertBudget(category: String, monthKey: String, limitAmount: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!limitAmount.isFinite() || limitAmount <= 0.0) {
                return@withContext Result.failure(IllegalArgumentException("Batas anggaran harus lebih dari 0."))
            }
            val cleanCat = category.trim().take(40)
            val cleanMonth = Formatters.sanitizeMonthKey(monthKey)
            val existing = budgetDao.findByCategoryMonth(cleanCat, cleanMonth)
            val record = Budget(
                id = existing?.id ?: Formatters.generateId("bdg"),
                category = cleanCat,
                monthKey = cleanMonth,
                limitAmount = limitAmount,
            )
            budgetDao.upsert(record.toEntity())
            Result.success(Unit)
        }

    suspend fun deleteBudget(id: String) = withContext(Dispatchers.IO) {
        budgetDao.deleteById(id)
    }

    // --- Goals ---
    suspend fun addGoal(
        name: String,
        targetAmount: Double,
        currentAmount: Double,
        deadline: String?,
        colorHex: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank() || !targetAmount.isFinite() || targetAmount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Nama dan target tabungan wajib diisi."))
        }
        val goal = SavingsGoal(
            id = Formatters.generateId("gol"),
            name = cleanName,
            targetAmount = targetAmount,
            currentAmount = currentAmount.coerceAtLeast(0.0).takeIf { it.isFinite() } ?: 0.0,
            deadline = deadline?.trim()?.takeIf { it.isNotEmpty() }?.let { Formatters.sanitizeIsoDate(it) },
            colorHex = sanitizeHex(colorHex),
            createdAt = System.currentTimeMillis(),
        )
        goalDao.upsert(goal.toEntity())
        Result.success(Unit)
    }

    suspend fun depositGoal(id: String, addAmount: Double): Result<Unit> = withContext(Dispatchers.IO) {
        if (!addAmount.isFinite() || addAmount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Nominal setoran harus lebih dari 0."))
        }
        val existing = goalDao.getById(id) ?: return@withContext Result.failure(IllegalArgumentException("Target tidak ditemukan."))
        goalDao.upsert(existing.copy(currentAmount = existing.currentAmount + addAmount))
        Result.success(Unit)
    }

    suspend fun deleteGoal(id: String) = withContext(Dispatchers.IO) {
        goalDao.deleteById(id)
    }

    // --- Debts ---
    suspend fun addDebt(
        kind: DebtKind,
        person: String,
        amount: Double,
        dueDate: String?,
        note: String?,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanPerson = person.trim().take(60)
        if (cleanPerson.isBlank() || !amount.isFinite() || amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Nama dan nominal wajib diisi."))
        }
        val debt = Debt(
            id = Formatters.generateId("dbt"),
            kind = kind,
            person = cleanPerson,
            amount = amount,
            paidAmount = 0.0,
            dueDate = dueDate?.trim()?.takeIf { it.isNotEmpty() }?.let { Formatters.sanitizeIsoDate(it) },
            note = note?.trim()?.take(160)?.ifBlank { null },
            status = DebtStatus.OPEN,
            createdAt = System.currentTimeMillis(),
        )
        debtDao.upsert(debt.toEntity())
        Result.success(Unit)
    }

    suspend fun payDebt(id: String, payAmount: Double): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!payAmount.isFinite() || payAmount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Nominal pembayaran harus lebih dari 0."))
        }
        val existing = debtDao.getById(id) ?: return@withContext Result.failure(IllegalArgumentException("Catatan tidak ditemukan."))
        if (existing.status == DebtStatus.SETTLED.name) {
            return@withContext Result.failure(IllegalArgumentException("Catatan sudah lunas."))
        }
        val nextPaid = (existing.paidAmount + payAmount).coerceAtMost(existing.amount)
        val settled = nextPaid >= existing.amount - 0.001
        debtDao.upsert(
            existing.copy(
                paidAmount = if (settled) existing.amount else nextPaid,
                status = if (settled) DebtStatus.SETTLED.name else DebtStatus.OPEN.name,
            ),
        )
        Result.success(settled)
    }

    suspend fun deleteDebt(id: String) = withContext(Dispatchers.IO) {
        debtDao.deleteById(id)
    }

    // --- Recurring ---
    suspend fun addRecurring(
        title: String,
        type: TransactionType,
        amount: Double,
        category: String,
        walletId: String,
        frequency: RecurringFrequency,
        nextDate: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isBlank() || !amount.isFinite() || amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Judul dan nominal wajib diisi."))
        }
        if (walletDao.getById(walletId) == null) {
            return@withContext Result.failure(IllegalArgumentException("Dompet tidak ditemukan."))
        }
        val safeType = if (type == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        val bill = RecurringBill(
            id = Formatters.generateId("rec"),
            title = cleanTitle,
            type = safeType,
            amount = amount,
            category = category.trim().take(40).ifBlank { "Tagihan" },
            walletId = walletId,
            frequency = frequency,
            nextDate = Formatters.sanitizeIsoDate(nextDate),
            createdAt = System.currentTimeMillis(),
        )
        recurringDao.upsert(bill.toEntity())
        Result.success(Unit)
    }

    suspend fun payRecurring(id: String): Result<String> = withContext(Dispatchers.IO) {
        db.withTransaction {
            val bill = recurringDao.getById(id)?.toModel()
                ?: return@withTransaction Result.failure(IllegalArgumentException("Tagihan rutin tidak ditemukan."))
            if (walletDao.getById(bill.walletId) == null) {
                return@withTransaction Result.failure(IllegalArgumentException("Dompet tagihan sudah tidak ada."))
            }
            val tx = Transaction(
                id = Formatters.generateId("tx"),
                type = bill.type,
                amount = bill.amount,
                category = bill.category,
                title = bill.title,
                note = "Dicatat otomatis dari jadwal rutin (${bill.frequency.label})",
                date = Formatters.todayIso(),
                walletId = bill.walletId,
                tags = listOf("rutin"),
                createdAt = System.currentTimeMillis(),
            )
            transactionDao.upsert(tx.toEntity())
            val nextDate = Formatters.advanceDate(bill.nextDate, bill.frequency)
            recurringDao.upsert(bill.copy(nextDate = nextDate).toEntity())
            Result.success(nextDate)
        }
    }

    suspend fun deleteRecurring(id: String) = withContext(Dispatchers.IO) {
        recurringDao.deleteById(id)
    }

    // --- Bulk Data / Backup / Export ---
    suspend fun loadSampleData() = withContext(Dispatchers.IO) {
        val sample = SampleData.build()
        db.withTransaction {
            walletDao.insertAll(sample.wallets.map { it.toEntity() })
            transactionDao.insertAll(sample.transactions.map { it.toEntity() })
            budgetDao.insertAll(sample.budgets.map { it.toEntity() })
            goalDao.insertAll(sample.goals.map { it.toEntity() })
            debtDao.insertAll(sample.debts.map { it.toEntity() })
            recurringDao.insertAll(sample.recurring.map { it.toEntity() })
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.withTransaction {
            transactionDao.deleteAll()
            recurringDao.deleteAll()
            budgetDao.deleteAll()
            goalDao.deleteAll()
            debtDao.deleteAll()
            walletDao.deleteAll()
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val backup = SakuBackup(
            version = 1,
            exportedAt = Formatters.todayIso(),
            preferences = preferencesStore.getCurrent(),
            wallets = walletDao.getAll().map { it.toModel() },
            transactions = transactionDao.getAll().map { it.toModel() },
            budgets = budgetDao.getAll().map { it.toModel() },
            goals = goalDao.getAll().map { it.toModel() },
            debts = debtDao.getAll().map { it.toModel() },
            recurring = recurringDao.getAll().map { it.toModel() },
        )
        json.encodeToString(backup)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val backup = json.decodeFromString<SakuBackup>(rawJson)
            db.withTransaction {
                transactionDao.deleteAll()
                recurringDao.deleteAll()
                budgetDao.deleteAll()
                goalDao.deleteAll()
                debtDao.deleteAll()
                walletDao.deleteAll()

                walletDao.insertAll(backup.wallets.map { it.copy(colorHex = sanitizeHex(it.colorHex)).toEntity() })
                transactionDao.insertAll(backup.transactions.map { it.copy(date = Formatters.sanitizeIsoDate(it.date)).toEntity() })
                budgetDao.insertAll(backup.budgets.map { it.copy(monthKey = Formatters.sanitizeMonthKey(it.monthKey)).toEntity() })
                goalDao.insertAll(backup.goals.map { it.copy(colorHex = sanitizeHex(it.colorHex)).toEntity() })
                debtDao.insertAll(backup.debts.map { it.toEntity() })
                recurringDao.insertAll(backup.recurring.map { it.copy(nextDate = Formatters.sanitizeIsoDate(it.nextDate)).toEntity() })
            }
            preferencesStore.update { backup.preferences }
            backup.transactions.size
        }
    }

    fun buildCsv(transactions: List<Transaction>, walletNames: Map<String, String>): String {
        fun esc(v: String?): String = "\"${(v ?: "").replace("\"", "\"\"")}\""
        val header = listOf("Tanggal", "Tipe", "Judul", "Kategori", "Dompet", "Dompet Tujuan", "Nominal", "Catatan", "Tag")
            .joinToString(",")
        val rows = transactions.map { tx ->
            listOf(
                tx.date,
                tx.type.name.lowercase(),
                tx.title,
                tx.category,
                walletNames[tx.walletId] ?: tx.walletId,
                tx.toWalletId?.let { walletNames[it] ?: it } ?: "",
                Formatters.formatAmountInput(tx.amount).ifBlank { "0" },
                tx.note ?: "",
                tx.tags.joinToString("; "),
            ).joinToString(",") { esc(it) }
        }
        return (listOf(header) + rows).joinToString("\n")
    }
}
