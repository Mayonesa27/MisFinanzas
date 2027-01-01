package com.mario.misfinanzas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.Period
import com.mario.misfinanzas.data.PeriodType
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.Txn
import com.mario.misfinanzas.data.nextDate
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.formatShortDate
import com.mario.misfinanzas.data.periodTransactions
import com.mario.misfinanzas.data.sumExpense
import com.mario.misfinanzas.data.sumIncome
import com.mario.misfinanzas.data.totalBalance

@Composable
fun HomeScreen(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    onOpenSettings: () -> Unit,
    onAddTx: () -> Unit,
    onEditTx: (Txn) -> Unit,
    onSeeAll: () -> Unit,
    onOpenRecurring: () -> Unit,
    onEditRecurring: (Long) -> Unit,
) {
    val data = Repo.data
    val periodTx = periodTransactions(data, period)
    val income = sumIncome(periodTx)
    val expense = sumExpense(periodTx)
    val periodBalance = income - expense
    val total = totalBalance(data)

    val expenseTx = periodTx.filter { it.type == TxType.EXPENSE && !it.excludeFromTotals }
    val categorySpending = expenseTx
        .groupBy { it.categoryId }
        .map { (categoryId, list) ->
            val category = data.categories.find { it.id == categoryId }
            Triple(category, list.sumOf { it.amount }, list.size)
        }
        .sortedByDescending { it.second }

    val totalBudget = data.budgets.find { it.categoryId == null }
    val categoryBudgets = data.budgets.filter { it.categoryId != null }
    val hasBudgets = totalBudget != null || categoryBudgets.isNotEmpty()

    val recent = periodTx
        .filter { !it.hidden && !it.excludeFromTotals }
        .sortedWith(compareByDescending<Txn> { it.date }.thenByDescending { it.id })
        .take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mis Finanzas", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Tus gastos, cuentas y cartera en un solo sitio",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Ajustes")
            }
        }

        PeriodSelector(period = period, onChange = onPeriodChange)

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = BalanceCardColor,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = "BALANCE TOTAL",
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(4.dp))
                Text(fmtMoney(total), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${period.noun()}: ${fmtMoney(income)} de ingresos · ${fmtMoney(expense)} de gastos",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Ingresos", fmtMoney(income), IncomeGreen, Modifier.weight(1f))
            StatTile("Gastos", fmtMoney(expense), ExpenseRed, Modifier.weight(1f))
            StatTile(
                "Balance",
                fmtMoney(periodBalance),
                if (periodBalance >= 0) IncomeGreen else ExpenseRed,
                Modifier.weight(1f),
            )
        }

        SurfaceCard(modifier = Modifier.clickable { onAddTx() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Añadir movimiento", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("Gasto, ingreso o transferencia", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Presupuestos (mensuales: solo en la vista de mes)
        if (period.type == PeriodType.MONTH) {
        SurfaceCard(modifier = Modifier.clickable { onOpenSettings() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Presupuestos", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Editar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(10.dp))
            if (!hasBudgets) {
                Text(
                    text = "Aún no tienes presupuestos. Toca aquí para crear uno total o por categoría en Ajustes.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (totalBudget != null) {
                    val budget = totalBudget.amount
                    val fraction = if (budget > 0) (expense / budget).toFloat() else 0f
                    val barColor = if (fraction > 1f) ExpenseRed else MaterialTheme.colorScheme.primary
                    BudgetBar(fraction = fraction, color = barColor)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (expense > budget) {
                            "Total: te has pasado ${fmtMoney(expense - budget)} (${fmtMoney(expense)} de ${fmtMoney(budget)})"
                        } else {
                            "Total: ${fmtMoney(expense)} gastados de ${fmtMoney(budget)}"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                categoryBudgets.forEach { b ->
                    val category = data.categories.find { it.id == b.categoryId }
                    val spent = expenseTx.filter { it.categoryId == b.categoryId }.sumOf { it.amount }
                    val fraction = if (b.amount > 0) (spent / b.amount).toFloat() else 0f
                    val barColor = if (fraction > 1f) ExpenseRed else Color(category?.color ?: 0xFF0F766E)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                categoryIcon(category?.emoji ?: "other"),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = category?.name ?: "Categoría",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${fmtMoney(spent)} / ${fmtMoney(b.amount)}",
                            fontSize = 11.sp,
                            color = if (fraction > 1f) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    BudgetBar(fraction = fraction, color = barColor)
                }
            }
        }
        }

        // Gastos por categoría
        SurfaceCard {
            Text("Gastos por categoría", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            if (categorySpending.isEmpty()) {
                Text(
                    text = "No hay gastos en este periodo.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DonutChart(
                        entries = categorySpending.take(6).map {
                            Color(it.first?.color ?: 0xFF64748B) to it.second.toFloat()
                        },
                        modifier = Modifier.size(140.dp),
                        centerTitle = fmtMoney(expense),
                        centerSub = "Gastos",
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categorySpending.take(6).forEach { (category, amount, _) ->
                            val percent = if (expense > 0) amount / expense * 100 else 0.0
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
                                    text = "${fmtMoney(amount)} · ${percent.toInt()}%",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Movimientos fijos
        val recurrings = data.recurrings.sortedWith(compareBy({ !it.active }, { it.nextDate() }))
        if (recurrings.isNotEmpty()) {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Fijos", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onOpenRecurring) { Text("Ver todos") }
                }
                recurrings.take(5).forEach { r ->
                    val category = data.categories.find { it.id == r.categoryId }
                    val color = if (r.type == TxType.INCOME) IncomeGreen else ExpenseRed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditRecurring(r.id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            categoryIcon(category?.emoji ?: "other"),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = r.note.ifBlank { category?.name ?: "Fijo" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = r.repeat.label + " · próximo " + formatShortDate(r.nextDate()) +
                                    if (r.active) "" else " · Pausado",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = (if (r.type == TxType.INCOME) "+" else "−") + fmtMoney(r.amount),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (r.active) color else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Últimos movimientos
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Últimos movimientos", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (periodTx.isNotEmpty()) {
                    TextButton(onClick = onSeeAll) { Text("Ver todos") }
                }
            }
            if (recent.isEmpty()) {
                Text(
                    text = "Sin movimientos en este periodo. Pulsa el botón + para apuntar el primero.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recent.forEach { txn ->
                    TxnRow(data = data, txn = txn, onClick = onEditTx)
                }
            }
        }
    }
}

@Composable
private fun BudgetBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val safe = fraction.coerceIn(0f, 1f)
        if (safe > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(safe)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}
