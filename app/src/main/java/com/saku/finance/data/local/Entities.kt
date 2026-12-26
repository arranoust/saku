package com.saku.finance.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.saku.finance.data.model.Budget
import com.saku.finance.data.model.Debt
import com.saku.finance.data.model.DebtKind
import com.saku.finance.data.model.DebtStatus
import com.saku.finance.data.model.RecurringBill
import com.saku.finance.data.model.RecurringFrequency
import com.saku.finance.data.model.SavingsGoal
import com.saku.finance.data.model.Transaction
import com.saku.finance.data.model.TransactionType
import com.saku.finance.data.model.Wallet
import com.saku.finance.data.model.WalletType

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val initialBalance: Double,
    val colorHex: String,
    val note: String?,
    val createdAt: Long,
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["walletId"]),
        Index(value = ["toWalletId"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val amount: Double,
    val category: String,
    val title: String,
    val note: String?,
    val date: String,
    val walletId: String,
    val toWalletId: String?,
    val tagsCsv: String,
    val createdAt: Long,
)

@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["monthKey"]),
        Index(value = ["category", "monthKey"], unique = true),
    ],
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val category: String,
    val monthKey: String,
    val limitAmount: Double,
)

@Entity(tableName = "goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val deadline: String?,
    val colorHex: String,
    val createdAt: Long,
)

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val person: String,
    val amount: Double,
    val paidAmount: Double,
    val dueDate: String?,
    val note: String?,
    val status: String,
    val createdAt: Long,
)

@Entity(
    tableName = "recurring_bills",
    indices = [Index(value = ["nextDate"])],
)
data class RecurringBillEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val amount: Double,
    val category: String,
    val walletId: String,
    val frequency: String,
    val nextDate: String,
    val createdAt: Long,
)

private inline fun <reified T : Enum<T>> safeEnum(name: String, fallback: T): T =
    runCatching { enumValueOf<T>(name.uppercase()) }.getOrDefault(fallback)

fun WalletEntity.toModel() = Wallet(
    id = id,
    name = name,
    type = safeEnum(type, WalletType.BANK),
    initialBalance = initialBalance,
    colorHex = colorHex,
    note = note,
    createdAt = createdAt,
)

fun Wallet.toEntity() = WalletEntity(
    id = id,
    name = name,
    type = type.name,
    initialBalance = initialBalance,
    colorHex = colorHex,
    note = note,
    createdAt = createdAt,
)

fun TransactionEntity.toModel() = Transaction(
    id = id,
    type = safeEnum(type, TransactionType.EXPENSE),
    amount = amount,
    category = category,
    title = title,
    note = note,
    date = date,
    walletId = walletId,
    toWalletId = toWalletId,
    tags = if (tagsCsv.isBlank()) emptyList() else tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
    createdAt = createdAt,
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    type = type.name,
    amount = amount,
    category = category,
    title = title,
    note = note,
    date = date,
    walletId = walletId,
    toWalletId = toWalletId,
    tagsCsv = tags.joinToString(","),
    createdAt = createdAt,
)

fun BudgetEntity.toModel() = Budget(
    id = id,
    category = category,
    monthKey = monthKey,
    limitAmount = limitAmount,
)

fun Budget.toEntity() = BudgetEntity(
    id = id,
    category = category,
    monthKey = monthKey,
    limitAmount = limitAmount,
)

fun SavingsGoalEntity.toModel() = SavingsGoal(
    id = id,
    name = name,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    deadline = deadline,
    colorHex = colorHex,
    createdAt = createdAt,
)

fun SavingsGoal.toEntity() = SavingsGoalEntity(
    id = id,
    name = name,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    deadline = deadline,
    colorHex = colorHex,
    createdAt = createdAt,
)

fun DebtEntity.toModel() = Debt(
    id = id,
    kind = safeEnum(kind, DebtKind.PAYABLE),
    person = person,
    amount = amount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    note = note,
    status = safeEnum(status, DebtStatus.OPEN),
    createdAt = createdAt,
)

fun Debt.toEntity() = DebtEntity(
    id = id,
    kind = kind.name,
    person = person,
    amount = amount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    note = note,
    status = status.name,
    createdAt = createdAt,
)

fun RecurringBillEntity.toModel() = RecurringBill(
    id = id,
    title = title,
    type = safeEnum(type, TransactionType.EXPENSE),
    amount = amount,
    category = category,
    walletId = walletId,
    frequency = safeEnum(frequency, RecurringFrequency.MONTHLY),
    nextDate = nextDate,
    createdAt = createdAt,
)

fun RecurringBill.toEntity() = RecurringBillEntity(
    id = id,
    title = title,
    type = type.name,
    amount = amount,
    category = category,
    walletId = walletId,
    frequency = frequency.name,
    nextDate = nextDate,
    createdAt = createdAt,
)
