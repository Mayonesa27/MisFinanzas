package com.mario.misfinanzas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.AppData
import com.mario.misfinanzas.data.Period
import com.mario.misfinanzas.data.PeriodType
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.Txn
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.monthTransactions
import com.mario.misfinanzas.data.periodTransactions
import com.mario.misfinanzas.data.sumExpense
import com.mario.misfinanzas.data.sumIncome
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen(period: Period, onPeriodChange: (Period) -> Unit) {
    val data = Repo.data
    var typeFilter by rememberSaveable { mutableStateOf(0) }
    var accountFilter by rememberSaveable { mutableStateOf(0L) }
    var query by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }

    fun matches(t: Txn): Boolean {
        if (t.excludeFromTotals) return false
        val typeOk = when (typeFilter) {
            0 -> true
            1 -> t.type == TxType.EXPENSE
            2 -> t.type == TxType.INCOME
            else -> t.type == TxType.TRANSFER
        }
        val accountOk = accountFilter == 0L ||
            t.accountId == accountFilter ||
            t.toAccountId == accountFilter
        val category = data.categories.find { it.id == t.categoryId }
        val account = data.accounts.find { it.id == t.accountId }
        val destination = data.accounts.find { it.id == t.toAccountId }
        val q = query.trim().lowercase()
        val textOk = q.isEmpty() ||
            t.note.lowercase().contains(q) ||
            category?.name?.lowercase()?.contains(q) == true ||
            account?.name?.lowercase()?.contains(q) == true ||
            destination?.name?.lowercase()?.contains(q) == true
        return typeOk && accountOk && textOk
    }

    val periodTx = periodTransactions(data, period)
    val relevant = periodTx.filter { matches(it) }

    val filterLabels = listOf("Movimientos", "Gastos", "Ingresos", "Transferencias")
    val sectionLabel = filterLabels[typeFilter]
    val totalColor = when (typeFilter) {
        1 -> ExpenseRed
        2 -> IncomeGreen
        else -> MaterialTheme.colorScheme.onSurface
    }

    val locale = Locale.forLanguageTag("es-ES")
    val evolution = when (period.type) {
        PeriodType.WEEK -> {
            val start = period.weekStart
            (0..6).map { offset ->
                val day = start.plusDays(offset.toLong())
                val tx = data.transactions.filter { it.date == day && matches(it) }
                Triple(
                    day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    sumIncome(tx),
                    sumExpense(tx),
                )
            }
        }
        PeriodType.MONTH -> (5 downTo 0).map { back ->
            val m = YearMonth.from(period.anchor).minusMonths(back.toLong())
            val tx = data.transactions.filter { YearMonth.from(it.date) == m && matches(it) }
            val label = m.month.getDisplayName(TextStyle.SHORT, locale)
            Triple(label, sumIncome(tx), sumExpense(tx))
        }
        PeriodType.YEAR -> (1..12).map { monthNumber ->
            val m = YearMonth.of(period.anchor.year, monthNumber)
            val tx = data.transactions.filter { YearMonth.from(it.date) == m && matches(it) }
            val label = m.month.getDisplayName(TextStyle.SHORT, locale)
            Triple(label, sumIncome(tx), sumExpense(tx))
        }
        PeriodType.ALL -> {
            val years = data.transactions.filter { matches(it) }.map { it.date.year }.distinct()
            if (years.isEmpty()) {
                emptyList()
            } else {
                (years.min()..years.max()).map { year ->
                    val tx = data.transactions.filter { it.date.year == year && matches(it) }
                    Triple(year.toString(), sumIncome(tx), sumExpense(tx))
                }
            }
        }
    }
    val evolutionTitle = when (period.type) {
        PeriodType.WEEK -> "Evolución (semana)"
        PeriodType.MONTH -> "Evolución (6 meses)"
        PeriodType.YEAR -> "Evolución (${period.anchor.year})"
        PeriodType.ALL -> "Evolución (por años)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DetailHeader(
            title = "Estadísticas",
            actions = {
                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) query = ""
                }) {
                    Icon(
                        imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (showSearch) "Cerrar búsqueda" else "Buscar",
                    )
                }
            },
        )
        if (showSearch) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar por nota, categoría o cuenta") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
        }
        val periodLabels = PeriodType.entries.map { it.label }
        val typeLabels = listOf("Todos", "Gastos", "Ingresos", "Transferencias")
        val accountOptions = listOf(0L to "Todas") + data.accounts.map { it.id to it.name }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DropdownField(
                label = "Periodo",
                items = periodLabels,
                selected = period.type.label,
                itemLabel = { it },
                onSelect = { label ->
                    val type = PeriodType.entries.first { it.label == label }
                    onPeriodChange(Period(type, period.anchor))
                },
                modifier = Modifier.weight(1f),
                compact = true,
            )
            DropdownField(
                label = "Movimiento",
                items = typeLabels.indices.toList(),
                selected = typeFilter,
                itemLabel = { typeLabels[it] },
                onSelect = { typeFilter = it },
                modifier = Modifier.weight(1f),
                compact = true,
            )
            DropdownField(
                label = "Cuenta",
                items = accountOptions,
                selected = accountOptions.find { it.first == accountFilter },
                itemLabel = { it.second },
                onSelect = { accountFilter = it.first },
                modifier = Modifier.weight(1f),
                compact = true,
            )
        }
        PeriodNavigator(period = period, onChange = onPeriodChange, modifier = Modifier.fillMaxWidth())

        if (typeFilter == 0) {
            CategoryStatsCard(
                title = "Gastos del periodo",
                totalColor = ExpenseRed,
                transactions = relevant.filter { it.type == TxType.EXPENSE },
                data = data,
            )
            CategoryStatsCard(
                title = "Ingresos del periodo",
                totalColor = IncomeGreen,
                transactions = relevant.filter { it.type == TxType.INCOME },
                data = data,
            )
        } else {
            CategoryStatsCard(
                title = "$sectionLabel del periodo",
                totalColor = totalColor,
                transactions = relevant,
                data = data,
            )
        }

        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(evolutionTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(IncomeGreen))
                    Spacer(Modifier.width(4.dp))
                    Text("Ingresos", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(ExpenseRed))
                    Spacer(Modifier.width(4.dp))
                    Text("Gastos", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (evolution.isEmpty()) {
                Text(
                    text = "Sin movimientos todavía.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                IncomeExpenseBars(points = evolution)
            }
        }
    }
}

@Composable
private fun CategoryStatsCard(
    title: String,
    totalColor: Color,
    transactions: List<Txn>,
    data: AppData,
) {
    val total = transactions.sumOf { it.amount }
    val byCategory = transactions
        .groupBy { it.categoryId }
        .map { (categoryId, list) ->
            val category = data.categories.find { it.id == categoryId }
            Triple(category, list.sumOf { it.amount }, list.size)
        }
        .sortedByDescending { it.second }

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = fmtMoney(total),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = totalColor,
            )
        }
        Spacer(Modifier.height(12.dp))
        if (byCategory.isEmpty()) {
            Text(
                text = "Sin movimientos en este periodo.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DonutChart(
                    entries = byCategory.take(6).map {
                        Color(it.first?.color ?: 0xFF64748B) to it.second.toFloat()
                    },
                    modifier = Modifier.size(150.dp),
                    centerTitle = fmtMoney(total),
                    centerSub = title.removeSuffix(" del periodo"),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    byCategory.take(6).forEach { (category, amount, _) ->
                        val percent = if (total > 0) (amount / total * 100).toInt() else 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(category?.color ?: 0xFF64748B))
                            )
                            Spacer(Modifier.width(6.dp))
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    categoryIcon(category?.emoji ?: "other"),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = category?.name ?: "Otros",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "$percent%",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            byCategory.forEach { (category, amount, count) ->
                val percent = if (total > 0) (amount / total * 100).toInt() else 0
                val color = Color(category?.color ?: 0xFF64748B)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = category?.name ?: "Sin categoría",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${fmtMoney(amount)} · $percent% · $count ${if (count == 1) "mov." else "movs."}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    val fraction = if (total > 0) (amount / total).toFloat().coerceIn(0f, 1f) else 0f
                    if (fraction > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}
