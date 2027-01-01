package com.mario.misfinanzas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.Account
import com.mario.misfinanzas.data.Period
import com.mario.misfinanzas.data.PeriodType
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.Txn
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.fmtInput
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.formatDay
import com.mario.misfinanzas.data.parseNum
import com.mario.misfinanzas.data.periodTransactions
import com.mario.misfinanzas.data.sumExpense
import com.mario.misfinanzas.data.sumIncome
import java.time.LocalDate

@Composable
fun TransactionsScreen(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    onEditTx: (Txn) -> Unit,
) {
    val data = Repo.data
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf(0) }
    var accountFilter by rememberSaveable { mutableStateOf(0L) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var hidingTxn by remember { mutableStateOf<Txn?>(null) }

    val periodTx = periodTransactions(data, period)
    val income = sumIncome(periodTx)
    val expense = sumExpense(periodTx)

    val filtered = periodTx.filter { t ->
        val category = data.categories.find { it.id == t.categoryId }
        val account = data.accounts.find { it.id == t.accountId }
        val destination = data.accounts.find { it.id == t.toAccountId }
        val typeOk = when (typeFilter) {
            0 -> true
            1 -> t.type == TxType.EXPENSE
            2 -> t.type == TxType.INCOME
            else -> t.type == TxType.TRANSFER
        }
        val accountOk = accountFilter == 0L ||
            t.accountId == accountFilter ||
            t.toAccountId == accountFilter
        val q = query.trim().lowercase()
        val textOk = q.isEmpty() ||
            t.note.lowercase().contains(q) ||
            category?.name?.lowercase()?.contains(q) == true ||
            account?.name?.lowercase()?.contains(q) == true ||
            destination?.name?.lowercase()?.contains(q) == true
        typeOk && accountOk && textOk && (showHidden || !t.hidden) && !t.excludeFromTotals
    }

    val groups = filtered
        .sortedWith(compareByDescending<Txn> { it.date }.thenByDescending { it.id })
        .groupBy { it.date }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
            DetailHeader(
                title = "Movimientos",
                actions = {
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = if (showFilters) "Ocultar filtros" else "Filtros",
                            tint = if (showFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = {
                        showSearch = !showSearch
                        if (!showSearch) query = ""
                    }) {
                        Icon(
                            imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (showSearch) "Cerrar búsqueda" else "Buscar",
                        )
                    }
                    IconButton(onClick = { showHidden = !showHidden }) {
                        Icon(
                            imageVector = if (showHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showHidden) "Ocultar movimientos ocultos" else "Mostrar movimientos ocultos",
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
            Spacer(Modifier.height(8.dp))
            val periodLabels = PeriodType.entries.map { it.label }
            val typeLabels = listOf("Todos", "Gastos", "Ingresos", "Transferencias")
            val accountOptions = listOf(0L to "Todas") + data.accounts.map { it.id to it.name }
            if (showFilters) {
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
            }
            Spacer(Modifier.height(10.dp))
            SurfaceCard(padding = 12.dp) {
                PeriodNavigator(period = period, onChange = onPeriodChange, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                val balance = income - expense
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryColumn(
                        label = "Ingresos",
                        value = fmtMoney(income),
                        color = IncomeGreen,
                        alignment = TextAlign.Start,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryColumn(
                        label = "Gastos",
                        value = fmtMoney(expense),
                        color = ExpenseRed,
                        alignment = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryColumn(
                        label = "Balance",
                        value = fmtMoney(balance),
                        color = if (balance >= 0) IncomeGreen else ExpenseRed,
                        alignment = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        if (filtered.isEmpty()) {
            EmptyState(
                emoji = "🧾",
                title = "Sin movimientos",
                subtitle = if (periodTx.isEmpty()) {
                    "Pulsa el botón + para añadir tu primer gasto o ingreso."
                } else {
                    "No hay resultados con esos filtros."
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
            ) {
                groups.forEach { (date, list) ->
                    item(key = "day-$date") {
                        val dayIncome = list.filter { it.type == TxType.INCOME && !it.excludeFromTotals }.sumOf { it.amount }
                        val dayExpense = list.filter { it.type == TxType.EXPENSE && !it.excludeFromTotals }.sumOf { it.amount }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDay(date),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (dayIncome > 0) {
                                Text("+${fmtMoney(dayIncome)} ", fontSize = 11.sp, color = IncomeGreen)
                            }
                            if (dayExpense > 0) {
                                Text("−${fmtMoney(dayExpense)}", fontSize = 11.sp, color = ExpenseRed)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    items(list, key = { it.id }) { txn ->
                        TxnRow(
                            data = data,
                            txn = txn,
                            onClick = onEditTx,
                            onLongClick = { hidingTxn = txn },
                        )
                    }
                }
            }
        }
    }

    hidingTxn?.let { txn ->
        HideTxnDialog(txn = txn, onDismiss = { hidingTxn = null })
    }
}

@Composable
fun TransactionEditorScreen(existing: Txn?, onDismiss: () -> Unit) {
    val data = Repo.data
    val selectableAccounts = data.accounts.filter {
        !it.archived || it.id == existing?.accountId || it.id == existing?.toAccountId
    }
    var type by remember { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var amount by remember { mutableStateOf(existing?.amount?.let { fmtInput(it) } ?: "") }
    var accountId by remember {
        mutableStateOf(existing?.accountId ?: selectableAccounts.firstOrNull()?.id)
    }
    var toAccountId by remember {
        mutableStateOf(
            existing?.toAccountId ?: selectableAccounts.firstOrNull { it.id != accountId }?.id
        )
    }
    var categoryId by remember {
        mutableStateOf(
            existing?.categoryId
                ?: data.categories.firstOrNull { it.type == TxType.EXPENSE && !it.hidden }?.id
        )
    }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save() {
        val value = parseNum(amount)
        when {
            value == null || value <= 0.0 -> error = "Escribe un importe mayor que 0."
            accountId == null -> error = "Elige una cuenta."
            type == TxType.TRANSFER && (toAccountId == null || toAccountId == accountId) ->
                error = "Elige una cuenta de destino distinta."
            type != TxType.TRANSFER && categoryId == null ->
                error = "Elige una categoría."
            else -> {
                val saved = Txn(
                    id = existing?.id ?: 0L,
                    type = type,
                    amount = value,
                    accountId = accountId!!,
                    toAccountId = if (type == TxType.TRANSFER) toAccountId else null,
                    categoryId = if (type == TxType.TRANSFER) null else categoryId,
                    date = date,
                    note = note.trim(),
                    excludeFromTotals = existing?.excludeFromTotals ?: false,
                    hidden = existing?.hidden ?: false,
                )
                Repo.upsertTxn(saved)
                onDismiss()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
            DetailHeader(
                title = if (existing == null) "Nuevo movimiento" else "Editar movimiento",
                onBack = onDismiss,
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar movimiento")
                        }
                    }
                },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SurfaceCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillSelector(
                        options = listOf("Gasto", "Ingreso", "Transferencia"),
                        selectedIndex = when (type) {
                            TxType.EXPENSE -> 0
                            TxType.INCOME -> 1
                            TxType.TRANSFER -> 2
                        },
                        onSelect = { index ->
                            type = when (index) {
                                0 -> TxType.EXPENSE
                                1 -> TxType.INCOME
                                else -> TxType.TRANSFER
                            }
                            if (type != TxType.TRANSFER) {
                                val current = data.categories.find { it.id == categoryId }
                                if (current == null || current.type != type) {
                                    categoryId = data.categories.firstOrNull { it.type == type && !it.hidden }?.id
                                }
                            }
                            error = null
                        },
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it; error = null },
                        label = { Text("Importe (€)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val selectedAccount = selectableAccounts.find { it.id == accountId }
                    DropdownField(
                        label = if (type == TxType.TRANSFER) "Cuenta de origen" else "Cuenta",
                        items = selectableAccounts,
                        selected = selectedAccount,
                        itemLabel = { it.name },
                        itemIcon = { accountIcon(it.section) },
                        itemColor = { Color(accountColor(it.section)) },
                        onSelect = { account: Account ->
                            accountId = account.id
                            if (toAccountId == account.id) {
                                toAccountId = selectableAccounts.firstOrNull { a -> a.id != account.id }?.id
                            }
                        },
                    )
                    if (type == TxType.TRANSFER) {
                        val destinations = selectableAccounts.filter { it.id != accountId }
                        DropdownField(
                            label = "Cuenta de destino",
                            items = destinations,
                            selected = destinations.find { it.id == toAccountId },
                            itemLabel = { it.name },
                            itemIcon = { accountIcon(it.section) },
                            itemColor = { Color(accountColor(it.section)) },
                            onSelect = { toAccountId = it.id },
                        )
                    } else {
                        val categories = data.categories.filter { it.type == type && (!it.hidden || it.id == categoryId) }
                        DropdownField(
                            label = "Categoría",
                            items = categories,
                            selected = categories.find { it.id == categoryId },
                            itemLabel = { it.name },
                            itemIcon = { categoryIcon(it.emoji) },
                            onSelect = { categoryId = it.id },
                        )
                    }
                    Column {
                        Text(
                            text = "Fecha",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        DateField(date = date, onChange = { date = it })
                    }
                                            NoteField(value = note, onValueChange = { note = it })
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
            PrimaryButton(
                text = "Guardar",
                onClick = { save() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Eliminar movimiento",
            text = "Se eliminará este movimiento. No se puede deshacer.",
            confirmLabel = "Eliminar",
            onConfirm = {
                confirmDelete = false
                Repo.deleteTxn(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun HideTxnDialog(txn: Txn, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (txn.hidden) "Mostrar movimiento" else "Ocultar movimiento",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Text(
                text = if (txn.hidden) {
                    "El movimiento volverá a verse en la lista de Movimientos."
                } else {
                    "El movimiento dejará de verse en la lista de Movimientos. No se borra y sigue contando en los totales."
                }
            )
        },
        confirmButton = {
            TextButton(onClick = {
                Repo.setTxnHidden(txn.id, !txn.hidden)
                onDismiss()
            }) {
                Text(if (txn.hidden) "Mostrar" else "Ocultar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun SummaryColumn(
    label: String,
    value: String,
    color: Color,
    alignment: TextAlign,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = when (alignment) {
            TextAlign.End -> Alignment.End
            TextAlign.Center -> Alignment.CenterHorizontally
            else -> Alignment.Start
        },
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}
