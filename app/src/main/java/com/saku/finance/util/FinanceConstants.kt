package com.saku.finance.util

import androidx.compose.ui.graphics.Color
import com.saku.finance.data.model.TransactionType

data class CategoryMeta(
    val id: String,
    val colorHex: String,
)

object FinanceConstants {
    val WALLET_COLORS = listOf(
        "#2E6A4F",
        "#0061A4",
        "#6750A4",
        "#9C4132",
        "#006A6A",
        "#7D5800",
        "#4A5568",
        "#AD1457",
    )

    val EXPENSE_CATEGORIES = listOf(
        CategoryMeta("Makan & Minum", "#D97706"),
        CategoryMeta("Belanja", "#0284C7"),
        CategoryMeta("Transportasi", "#0D9488"),
        CategoryMeta("Tagihan", "#DC2626"),
        CategoryMeta("Hunian", "#4F46E5"),
        CategoryMeta("Kesehatan", "#059669"),
        CategoryMeta("Hiburan", "#9333EA"),
        CategoryMeta("Pendidikan", "#2563EB"),
        CategoryMeta("Keluarga", "#DB2777"),
        CategoryMeta("Lainnya", "#64748B"),
    )

    val INCOME_CATEGORIES = listOf(
        CategoryMeta("Gaji", "#16A34A"),
        CategoryMeta("Bonus", "#0D9488"),
        CategoryMeta("Usaha", "#0284C7"),
        CategoryMeta("Investasi", "#4F46E5"),
        CategoryMeta("Hadiah", "#D97706"),
        CategoryMeta("Lainnya", "#64748B"),
    )

    val ALL_CATEGORY_IDS: List<String> by lazy {
        (EXPENSE_CATEGORIES.map { it.id } + INCOME_CATEGORIES.map { it.id } + "Transfer").distinct()
    }

    val MONTH_NAMES_ID = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )

    val MONTH_SHORT_ID = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    fun getCategoryColor(category: String, type: TransactionType): Color {
        if (type == TransactionType.TRANSFER) return parseHexColor("#4F46E5")
        val list = if (type == TransactionType.INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES
        val hex = list.firstOrNull { it.id == category }?.colorHex ?: "#64748B"
        return parseHexColor(hex)
    }
}

private val parsedColorCache = java.util.concurrent.ConcurrentHashMap<String, Color>()

fun sanitizeHex(hex: String?, fallback: String = "#2E6A4F"): String {
    val value = hex?.trim() ?: return fallback
    return if (value.length == 7 && value[0] == '#' && value.drop(1).all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
        value.uppercase()
    } else {
        fallback
    }
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF2E6A4F)): Color {
    val clean = sanitizeHex(hex)
    return parsedColorCache.getOrPut(clean) {
        runCatching {
            Color(android.graphics.Color.parseColor(clean))
        }.getOrDefault(fallback)
    }
}
