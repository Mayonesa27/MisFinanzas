package com.mario.misfinanzas.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class TxType { EXPENSE, INCOME, TRANSFER }

data class Account(
    val id: Long = 0L,
    val name: String,
    val type: String,
    val initialBalance: Double = 0.0,
    val color: Long = 0xFF0F766E,
    val section: String = "Bancos",
    val archived: Boolean = false,
)

val ACCOUNT_SECTIONS = listOf("Efectivo", "Bancos", "Inversiones")

fun sectionForType(type: String): String = when (type) {
    "Efectivo" -> "Efectivo"
    "Inversión" -> "Inversiones"
    else -> "Bancos"
}

data class Category(
    val id: Long = 0L,
    val name: String,
    val type: TxType,
    val emoji: String,
    val color: Long,
    val hidden: Boolean = false,
)

data class Txn(
    val id: Long = 0L,
    val type: TxType,
    val amount: Double,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val date: LocalDate,
    val note: String = "",
    val excludeFromTotals: Boolean = false,
    val hidden: Boolean = false,
)

data class Budget(
    val id: Long = 0L,
    val categoryId: Long?,
    val amount: Double,
)

data class Asset(
    val id: Long = 0L,
    val name: String,
    val note: String = "",
)

data class Buy(
    val id: Long = 0L,
    val assetId: Long,
    val date: LocalDate,
    val shares: Double,
    val price: Double,
    val taxes: Double,
    val note: String = "",
)

data class Sell(
    val id: Long = 0L,
    val assetId: Long,
    val date: LocalDate,
    val shares: Double,
    val price: Double,
    val taxes: Double,
    val note: String = "",
)

data class Dividend(
    val id: Long = 0L,
    val assetId: Long,
    val date: LocalDate,
    val shares: Double,
    val perShare: Double,
    val taxes: Double,
    val note: String = "",
)

data class Interest(
    val id: Long = 0L,
    val date: LocalDate,
    val gross: Double,
    val taxes: Double,
    val note: String = "",
)

enum class RepeatType(val label: String) {
    DAILY("Cada día"),
    WEEKLY("Cada semana"),
    MONTHLY("Cada mes"),
    YEARLY("Cada año"),
}

fun LocalDate.nextRepeat(repeat: RepeatType): LocalDate = when (repeat) {
    RepeatType.DAILY -> plusDays(1)
    RepeatType.WEEKLY -> plusWeeks(1)
    RepeatType.MONTHLY -> plusMonths(1)
    RepeatType.YEARLY -> plusYears(1)
}

// Gasto o ingreso fijo que se repite y crea movimientos solo.
data class Recurring(
    val id: Long = 0L,
    val type: TxType,
    val amount: Double,
    val accountId: Long,
    val categoryId: Long? = null,
    val note: String = "",
    val startDate: LocalDate,
    val repeat: RepeatType = RepeatType.MONTHLY,
    val lastApplied: LocalDate? = null,
    val active: Boolean = true,
)

data class AppData(
    val accounts: List<Account> = defaultAccounts(),
    val categories: List<Category> = defaultCategories(),
    val transactions: List<Txn> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val buys: List<Buy> = emptyList(),
    val sells: List<Sell> = emptyList(),
    val dividends: List<Dividend> = emptyList(),
    val interests: List<Interest> = emptyList(),
    val recurrings: List<Recurring> = emptyList(),
)

fun defaultAccounts(): List<Account> = listOf(
    Account(1L, "Efectivo", "Efectivo", 0.0, 0xFF16A34A, section = "Efectivo"),
    Account(2L, "Banco", "Banco", 0.0, 0xFF2563EB, section = "Bancos"),
)

const val ADJUST_CATEGORY_INCOME_ID = 900001L
const val ADJUST_CATEGORY_EXPENSE_ID = 900002L

fun adjustmentCategory(type: TxType): Category =
    if (type == TxType.INCOME) {
        Category(ADJUST_CATEGORY_INCOME_ID, "Modificar Saldo", TxType.INCOME, "tune", 0xFF16A34A, hidden = true)
    } else {
        Category(ADJUST_CATEGORY_EXPENSE_ID, "Modificar Saldo", TxType.EXPENSE, "tune", 0xFFDC2626, hidden = true)
    }

// El campo emoji guarda la clave de un icono plano (ver ui/Icons.kt).
fun defaultCategories(): List<Category> = listOf(
    Category(1L, "Comida", TxType.EXPENSE, "restaurant", 0xFFEF4444),
    Category(2L, "Transporte", TxType.EXPENSE, "transport", 0xFFF59E0B),
    Category(3L, "Ocio", TxType.EXPENSE, "leisure", 0xFF8B5CF6),
    Category(4L, "Compras", TxType.EXPENSE, "shopping", 0xFFEC4899),
    Category(5L, "Casa", TxType.EXPENSE, "home", 0xFF0EA5E9),
    Category(6L, "Salud", TxType.EXPENSE, "health", 0xFF10B981),
    Category(7L, "Otros", TxType.EXPENSE, "other", 0xFF64748B),
    Category(8L, "Nómina", TxType.INCOME, "work", 0xFF16A34A),
    Category(9L, "Ventas", TxType.INCOME, "payments", 0xFF0D9488),
    Category(10L, "Otros ingresos", TxType.INCOME, "savings", 0xFF22C55E),
    adjustmentCategory(TxType.INCOME),
    adjustmentCategory(TxType.EXPENSE),
)

// ---------- Formato ----------

private val ES_LOCALE = Locale.forLanguageTag("es-ES")
private val ES_SYMBOLS = DecimalFormatSymbols(ES_LOCALE)
private val MONEY_FORMAT = DecimalFormat("#,##0.00", ES_SYMBOLS)
private val NUM_FORMAT = DecimalFormat("#,##0.######", ES_SYMBOLS)
private val INPUT_FORMAT = DecimalFormat("0.######", ES_SYMBOLS)
private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", ES_LOCALE)
private val SHORT_DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", ES_LOCALE)
private val DAY_MONTH_FORMAT = DateTimeFormatter.ofPattern("d MMM", ES_LOCALE)
private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE, d MMM", ES_LOCALE)
private val MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", ES_LOCALE)

fun fmtMoney(value: Double): String = MONEY_FORMAT.format(value) + " €"

fun fmtNum(value: Double): String = NUM_FORMAT.format(value)

fun fmtInput(value: Double): String = INPUT_FORMAT.format(value)

fun formatDate(date: LocalDate): String = DATE_FORMAT.format(date)

fun formatShortDate(date: LocalDate): String = SHORT_DATE_FORMAT.format(date)

fun formatDay(date: LocalDate): String {
    val text = DAY_FORMAT.format(date)
    return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ES_LOCALE) else it.toString() }
}

fun monthLabel(month: YearMonth): String {
    val text = MONTH_FORMAT.format(month)
    return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ES_LOCALE) else it.toString() }
}

fun parseNum(input: String): Double? {
    val s = input.trim().replace(" ", "")
    if (s.isEmpty()) return null
    val normalized = if (s.contains(',')) s.replace(".", "").replace(',', '.') else s
    return normalized.toDoubleOrNull()
}

fun typeLabel(type: TxType): String = when (type) {
    TxType.EXPENSE -> "Gasto"
    TxType.INCOME -> "Ingreso"
    TxType.TRANSFER -> "Transferencia"
}

// ---------- Cálculos ----------

fun Buy.amount(): Double = shares * price
fun Buy.net(): Double = amount() + taxes

fun Sell.amount(): Double = shares * price
fun Sell.net(): Double = amount() - taxes

fun Dividend.gross(): Double = shares * perShare
fun Dividend.net(): Double = gross() - taxes

fun Interest.net(): Double = gross - taxes

fun accountBalance(account: Account, data: AppData): Double {
    var balance = account.initialBalance
    data.transactions.forEach { t ->
        when (t.type) {
            TxType.INCOME -> if (t.accountId == account.id) balance += t.amount
            TxType.EXPENSE -> if (t.accountId == account.id) balance -= t.amount
            TxType.TRANSFER -> {
                if (t.accountId == account.id) balance -= t.amount
                if (t.toAccountId == account.id) balance += t.amount
            }
        }
    }
    return balance
}

fun totalBalance(data: AppData): Double = data.accounts.sumOf { accountBalance(it, data) }

fun monthTransactions(data: AppData, month: YearMonth): List<Txn> =
    data.transactions.filter { YearMonth.from(it.date) == month }

// ---------- Periodos (semana, mes, año y todo) ----------

enum class PeriodType(val label: String) {
    WEEK("Semana"),
    MONTH("Mes"),
    YEAR("Año"),
    ALL("Todo"),
}

data class Period(val type: PeriodType, val anchor: LocalDate = LocalDate.now()) {
    val weekStart: LocalDate
        get() = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekEnd: LocalDate
        get() = weekStart.plusDays(6)

    fun contains(date: LocalDate): Boolean = when (type) {
        PeriodType.WEEK -> !date.isBefore(weekStart) && !date.isAfter(weekEnd)
        PeriodType.MONTH -> YearMonth.from(date) == YearMonth.from(anchor)
        PeriodType.YEAR -> date.year == anchor.year
        PeriodType.ALL -> true
    }

    fun previous(): Period = when (type) {
        PeriodType.WEEK -> copy(anchor = anchor.minusWeeks(1))
        PeriodType.MONTH -> copy(anchor = anchor.minusMonths(1))
        PeriodType.YEAR -> copy(anchor = anchor.minusYears(1))
        PeriodType.ALL -> this
    }

    fun next(): Period = when (type) {
        PeriodType.WEEK -> copy(anchor = anchor.plusWeeks(1))
        PeriodType.MONTH -> copy(anchor = anchor.plusMonths(1))
        PeriodType.YEAR -> copy(anchor = anchor.plusYears(1))
        PeriodType.ALL -> this
    }

    fun label(): String = when (type) {
        PeriodType.WEEK -> {
            val start = weekStart
            val end = weekEnd
            when {
                start.year != end.year ->
                    "${formatShortDate(start)} – ${formatShortDate(end)}"
                start.month != end.month ->
                    "${DAY_MONTH_FORMAT.format(start)} – ${formatShortDate(end)}"
                else -> "${start.dayOfMonth} – ${formatShortDate(end)}"
            }
        }
        PeriodType.MONTH -> monthLabel(YearMonth.from(anchor))
        PeriodType.YEAR -> anchor.year.toString()
        PeriodType.ALL -> "Todo el historial"
    }

    fun noun(): String = when (type) {
        PeriodType.WEEK -> "Semana"
        PeriodType.MONTH -> "Mes"
        PeriodType.YEAR -> "Año"
        PeriodType.ALL -> "Total"
    }
}

fun periodTransactions(data: AppData, period: Period): List<Txn> =
    data.transactions.filter { period.contains(it.date) }

/** Movimiento «Modificar Saldo» (categoría oculta de ajuste). */
fun Txn.isAdjust(): Boolean =
    categoryId == ADJUST_CATEGORY_INCOME_ID || categoryId == ADJUST_CATEGORY_EXPENSE_ID

fun sumIncome(transactions: List<Txn>): Double =
    transactions.filter { it.type == TxType.INCOME && !it.excludeFromTotals }.sumOf { it.amount }

fun sumExpense(transactions: List<Txn>): Double =
    transactions.filter { it.type == TxType.EXPENSE && !it.excludeFromTotals }.sumOf { it.amount }

data class AssetSummary(
    val asset: Asset,
    val compras: Double,
    val ventas: Double,
    val dividendos: Double,
    val fifoCost: Double,
    val ganancias: Double,
    val remainingShares: Double,
    val balance: Double,
    val hasBuys: Boolean,
    val hasSells: Boolean,
)

data class InvTotals(
    val compras: Double,
    val ventas: Double,
    val ganancias: Double,
    val dividendos: Double,
    val intereses: Double,
    val totalGanado: Double,
    val fifoCost: Double,
    val impuestosDividendos: Double,
    val impuestosIntereses: Double,
    val comisionesCV: Double,
)

private const val SHARE_EPS = 0.000001

/** Coste FIFO de las acciones vendidas: se consumen primero las compras más antiguas. */
fun fifoCost(buys: List<Buy>, sells: List<Sell>): Double {
    val lots = ArrayDeque<Pair<Double, Double>>() // acciones restantes, coste por acción
    buys.filter { it.shares > 0.0 }
        .sortedWith(compareBy({ it.date }, { it.id }))
        .forEach { b -> lots.addLast(b.shares to (b.net() / b.shares)) }

    var pending = sells.sumOf { it.shares }
    var cost = 0.0
    while (pending > SHARE_EPS && lots.isNotEmpty()) {
        val (lotShares, lotCost) = lots.first()
        val take = minOf(lotShares, pending)
        cost += take * lotCost
        lots.removeFirst()
        if (lotShares - take > SHARE_EPS) {
            lots.addFirst((lotShares - take) to lotCost)
        }
        pending -= take
    }
    return cost
}

fun summaryFor(asset: Asset, data: AppData, year: Int? = null): AssetSummary {
    val buys = data.buys.filter { it.assetId == asset.id && (year == null || it.date.year == year) }
    val sells = data.sells.filter { it.assetId == asset.id && (year == null || it.date.year == year) }
    val divs = data.dividends.filter { it.assetId == asset.id && (year == null || it.date.year == year) }
    val compras = buys.sumOf { it.net() }
    val ventas = sells.sumOf { it.net() }
    val dividendos = divs.sumOf { it.net() }
    val cost = fifoCost(buys, sells)
    val remaining = buys.sumOf { it.shares } - sells.sumOf { it.shares }
    return AssetSummary(
        asset = asset,
        compras = compras,
        ventas = ventas,
        dividendos = dividendos,
        fifoCost = cost,
        ganancias = ventas - cost,
        remainingShares = remaining,
        balance = ventas + dividendos - cost,
        hasBuys = buys.isNotEmpty(),
        hasSells = sells.isNotEmpty(),
    )
}

fun isAssetActive(summary: AssetSummary): Boolean = !(summary.hasBuys && summary.remainingShares <= SHARE_EPS)

fun investmentTotals(data: AppData, year: Int? = null): InvTotals {
    val summaries = data.assets.map { summaryFor(it, data, year) }
    val compras = summaries.sumOf { it.compras }
    val ventas = summaries.sumOf { it.ventas }
    val dividendos = summaries.sumOf { it.dividendos }
    val intereses = data.interests
        .filter { year == null || it.date.year == year }
        .sumOf { it.net() }
    val cost = summaries.sumOf { it.fifoCost }
    val ganancias = ventas - cost
    val impuestosDividendos = data.dividends
        .filter { year == null || it.date.year == year }
        .sumOf { it.taxes }
    val impuestosIntereses = data.interests
        .filter { year == null || it.date.year == year }
        .sumOf { it.taxes }
    val comisionesCV = data.buys
        .filter { year == null || it.date.year == year }
        .sumOf { it.taxes } + data.sells
        .filter { year == null || it.date.year == year }
        .sumOf { it.taxes }
    return InvTotals(
        compras = compras,
        ventas = ventas,
        ganancias = ganancias,
        dividendos = dividendos,
        intereses = intereses,
        totalGanado = ganancias + dividendos + intereses,
        fifoCost = cost,
        impuestosDividendos = impuestosDividendos,
        impuestosIntereses = impuestosIntereses,
        comisionesCV = comisionesCV,
    )
}

/** Notas ya usadas para autocompletar. Si no se escribe nada, las 5 últimas. */
fun noteSuggestions(data: AppData, query: String, limit: Int = 6): List<String> {
    val dated = buildList {
        data.transactions.forEach { if (it.note.isNotBlank()) add(it.date to it.note.trim()) }
        data.interests.forEach { if (it.note.isNotBlank()) add(it.date to it.note.trim()) }
        data.buys.forEach { if (it.note.isNotBlank()) add(it.date to it.note.trim()) }
        data.sells.forEach { if (it.note.isNotBlank()) add(it.date to it.note.trim()) }
        data.dividends.forEach { if (it.note.isNotBlank()) add(it.date to it.note.trim()) }
        data.recurrings.forEach { if (it.note.isNotBlank()) add(it.startDate to it.note.trim()) }
    }.sortedByDescending { it.first }
    val notes = dated.map { it.second }.distinct()
    val q = query.trim().lowercase()
    if (q.isEmpty()) return notes.take(5)
    val starts = notes.filter { it.lowercase().startsWith(q) }
    val contains = notes.filter { !it.lowercase().startsWith(q) && it.lowercase().contains(q) }
    return (starts + contains).take(limit)
}

/** Próxima fecha en que se creará el movimiento de un fijo. */
fun Recurring.nextDate(): LocalDate = lastApplied?.nextRepeat(repeat) ?: startDate

/** Años con alguna operación de cartera o interés, de más nuevo a más antiguo. */
fun investmentYears(data: AppData): List<Int> {
    val years = mutableSetOf<Int>()
    data.buys.forEach { years.add(it.date.year) }
    data.sells.forEach { years.add(it.date.year) }
    data.dividends.forEach { years.add(it.date.year) }
    data.interests.forEach { years.add(it.date.year) }
    return years.sortedDescending()
}

// ---------- CSV de movimientos ----------

private fun csvCell(value: String): String =
    if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

fun AppData.transactionsCsv(): String {
    val amountFormat = DecimalFormat("0.00", ES_SYMBOLS)
    val sb = StringBuilder("\uFEFF")
    sb.append("Fecha;Tipo;Cuenta;Categoría;Importe;Nota\r\n")
    transactions.sortedWith(compareBy({ it.date }, { it.id })).forEach { t ->
        val account = accounts.find { it.id == t.accountId }?.name ?: ""
        val category = when (t.type) {
            TxType.TRANSFER -> "Transferencia"
            else -> categories.find { it.id == t.categoryId }?.name ?: ""
        }
        val destination = if (t.type == TxType.TRANSFER) {
            " -> " + (accounts.find { it.id == t.toAccountId }?.name ?: "")
        } else {
            ""
        }
        val row = listOf(
            t.date.toString(),
            typeLabel(t.type),
            account + destination,
            category,
            amountFormat.format(t.amount),
            t.note,
        )
        sb.append(row.joinToString(";") { csvCell(it) }).append("\r\n")
    }
    return sb.toString()
}
