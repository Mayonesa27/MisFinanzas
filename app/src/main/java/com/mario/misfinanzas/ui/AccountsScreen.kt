package com.mario.misfinanzas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.ACCOUNT_SECTIONS
import com.mario.misfinanzas.data.ADJUST_CATEGORY_EXPENSE_ID
import com.mario.misfinanzas.data.ADJUST_CATEGORY_INCOME_ID
import com.mario.misfinanzas.data.Account
import com.mario.misfinanzas.data.Period
import com.mario.misfinanzas.data.PeriodType
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.Txn
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.accountBalance
import com.mario.misfinanzas.data.fmtInput
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.formatDay
import com.mario.misfinanzas.data.isAdjust
import com.mario.misfinanzas.data.parseNum
import com.mario.misfinanzas.data.totalBalance
import java.time.LocalDate
import kotlin.math.abs

fun accountColor(section: String): Long = when (section) {
    "Efectivo" -> 0xFF16A34A
    "Bancos" -> 0xFF2563EB
    "Inversiones" -> 0xFFF59E0B
    else -> 0xFF0F766E
}

private data class PendingBalanceChange(
    val account: Account,
    val oldBalance: Double,
    val newBalance: Double,
)

@Composable
fun AccountsScreen(onEditTx: (Txn) -> Unit) {
    val data = Repo.data
    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Account?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var pendingChange by remember { mutableStateOf<PendingBalanceChange?>(null) }
    var selectedAccountId by rememberSaveable { mutableStateOf<Long?>(null) }

    val selectedAccount = selectedAccountId?.let { id -> data.accounts.find { it.id == id } }

    BackHandler(enabled = editorOpen || selectedAccount != null || showArchived) {
        when {
            editorOpen -> { editorOpen = false; editing = null }
            selectedAccount != null -> selectedAccountId = null
            else -> showArchived = false
        }
    }

    if (editorOpen) {
        AccountEditorScreen(
            existing = editing,
            onDone = { editorOpen = false; editing = null },
            onRequestBalanceChange = { account, oldBalance, newBalance ->
                pendingChange = PendingBalanceChange(account, oldBalance, newBalance)
            },
        )
        return
    }

    if (selectedAccount != null) {
        AccountDetailScreen(
            account = selectedAccount,
            onBack = { selectedAccountId = null },
            onEditTx = onEditTx,
            onEditAccount = { editing = it; editorOpen = true },
        )
        pendingChange?.let { change ->
            BalanceChangeDialog(change = change, onDismiss = { pendingChange = null })
        }
        return
    }

    if (showArchived) {
        ArchivedAccountsScreen(
            accounts = data.accounts.filter { it.archived },
            onBack = { showArchived = false },
            onRestore = { Repo.setAccountArchived(it.id, false) },
            onOpen = { selectedAccountId = it.id },
        )
        return
    }

    val visible = data.accounts.filter { !it.archived }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailHeader(
            title = "Cuentas",
            actions = {
                IconButton(onClick = { showArchived = true }) {
                    Icon(Icons.Default.Archive, contentDescription = "Cuentas archivadas")
                }
                IconButton(onClick = { editing = null; editorOpen = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Nueva cuenta")
                }
            },
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BalanceCardColor,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("BALANCE TOTAL", fontSize = 11.sp, letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.height(4.dp))
                Text(fmtMoney(totalBalance(data)), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${visible.size} ${if (visible.size == 1) "cuenta" else "cuentas"}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        ACCOUNT_SECTIONS.forEach { section ->
            val list = visible
                .filter { it.section == section }
                .sortedBy { it.name.lowercase() }
            if (list.isNotEmpty()) {
                Text(
                    text = section,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                list.forEach { account ->
                    AccountCard(
                        account = account,
                        balance = accountBalance(account, data),
                        onClick = { selectedAccountId = account.id },
                    )
                }
            }
        }

        if (visible.isEmpty()) {
            EmptyState("👛", "Sin cuentas", "Añade una cuenta para empezar a registrar movimientos.")
        }

        SecondaryButton(
            text = "Añadir cuenta",
            onClick = { editing = null; editorOpen = true },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    pendingChange?.let { change ->
        BalanceChangeDialog(change = change, onDismiss = { pendingChange = null })
    }
}

@Composable
private fun AccountDetailScreen(
    account: Account,
    onBack: () -> Unit,
    onEditTx: (Txn) -> Unit,
    onEditAccount: (Account) -> Unit,
) {
    val data = Repo.data
    var periodTypeName by rememberSaveable { mutableStateOf(PeriodType.MONTH.name) }
    var periodAnchorStr by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val period = Period(PeriodType.valueOf(periodTypeName), LocalDate.parse(periodAnchorStr))
    val onPeriodChange: (Period) -> Unit = { p ->
        periodTypeName = p.type.name
        periodAnchorStr = p.anchor.toString()
    }
    var typeFilter by rememberSaveable { mutableStateOf(0) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var blockedDelete by remember { mutableStateOf(false) }

    val inUse = data.transactions.any { it.accountId == account.id || it.toAccountId == account.id }

    val periodTx = data.transactions.filter {
        period.contains(it.date) && (it.accountId == account.id || it.toAccountId == account.id)
    }
    val isInvestment = account.section == "Inversiones"
    fun counted(t: Txn): Boolean = !t.excludeFromTotals || (isInvestment && t.isAdjust())
    val income = periodTx.filter { it.type == TxType.INCOME && counted(it) }.sumOf { it.amount }
    val expense = periodTx.filter { it.type == TxType.EXPENSE && counted(it) }.sumOf { it.amount }

    val filtered = periodTx.filter { t ->
        when (typeFilter) {
            0 -> true
            1 -> t.type == TxType.EXPENSE
            2 -> t.type == TxType.INCOME
            else -> t.type == TxType.TRANSFER
        }
    }
    val groups = filtered
        .sortedWith(compareByDescending<Txn> { it.date }.thenByDescending { it.id })
        .groupBy { it.date }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
            DetailHeader(
                title = account.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = if (showFilters) "Ocultar filtros" else "Filtros",
                            tint = if (showFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = {
                        if (inUse) blockedDelete = true else confirmDelete = true
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar cuenta")
                    }
                    IconButton(onClick = { onEditAccount(account) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar cuenta")
                    }
                },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                Icon(
                    accountIcon(account.section),
                    contentDescription = null,
                    tint = Color(account.color),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${account.section} · Saldo ${fmtMoney(accountBalance(account, data))}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val typeLabels = listOf("Todos", "Gastos", "Ingresos", "Transferencias")
            if (showFilters) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DropdownField(
                        label = "Periodo",
                        items = PeriodType.entries.map { it.label },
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
                }
            }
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
                subtitle = "Esta cuenta no tiene movimientos con esos filtros.",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
            ) {
                groups.forEach { (date, list) ->
                    item(key = "day-$date") {
                        val dayIncome = list.filter { it.type == TxType.INCOME && counted(it) }.sumOf { it.amount }
                        val dayExpense = list.filter { it.type == TxType.EXPENSE && counted(it) }.sumOf { it.amount }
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
                        TxnRow(data = data, txn = txn, onClick = onEditTx)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar cuenta",
            text = "Se eliminará la cuenta «${account.name}». No se puede deshacer.",
            confirmLabel = "Eliminar",
            onConfirm = {
                confirmDelete = false
                Repo.deleteAccount(account.id)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (blockedDelete) {
        AlertDialog(
            onDismissRequest = { blockedDelete = false },
            title = { Text("No se puede eliminar", fontWeight = FontWeight.Bold) },
            text = { Text("Esta cuenta tiene movimientos. Archívala si ya no la usas.") },
            confirmButton = {
                TextButton(onClick = { blockedDelete = false }) { Text("Entendido") }
            },
        )
    }
}

@Composable
private fun AccountCard(account: Account, balance: Double, onClick: () -> Unit) {
    SurfaceCard(padding = 12.dp, modifier = Modifier.clickable { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(account.color).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(accountIcon(account.section), contentDescription = null, tint = Color(account.color), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(account.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = account.section,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = fmtMoney(balance),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (balance < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AccountEditorScreen(
    existing: Account?,
    onDone: () -> Unit,
    onRequestBalanceChange: (Account, Double, Double) -> Unit,
) {
    val data = Repo.data
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var section by remember { mutableStateOf(existing?.section ?: "Efectivo") }
    val currentBalance = existing?.let { accountBalance(it, data) } ?: 0.0
    var balance by remember { mutableStateOf(if (existing != null) fmtInput(currentBalance) else "") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val inUse = existing != null && data.transactions.any {
        it.accountId == existing.id || it.toAccountId == existing.id
    }

    fun save() {
        val value = if (balance.isBlank()) 0.0 else parseNum(balance)
        when {
            name.isBlank() -> error = "Escribe un nombre."
            value == null -> error = "Saldo no válido."
            else -> {
                if (existing == null) {
                    Repo.upsertAccount(
                        Account(
                            id = 0L,
                            name = name.trim(),
                            type = section,
                            initialBalance = value,
                            color = accountColor(section),
                            section = section,
                        )
                    )
                    onDone()
                } else {
                    val updated = existing.copy(
                        name = name.trim(),
                        type = section,
                        color = accountColor(section),
                        section = section,
                    )
                    Repo.upsertAccount(updated)
                    if (value != currentBalance) {
                        onRequestBalanceChange(updated, currentBalance, value)
                    }
                    onDone()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(
            title = if (existing == null) "Nueva cuenta" else "Editar cuenta",
            onBack = onDone,
        )
        SurfaceCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownField(
                    label = "Sección",
                    items = ACCOUNT_SECTIONS,
                    selected = section,
                    itemLabel = { it },
                    itemIcon = { accountIcon(it) },
                    onSelect = { section = it },
                )
                OutlinedTextField(
                    value = balance,
                    onValueChange = { balance = it; error = null },
                    label = { Text(if (existing == null) "Saldo inicial (€)" else "Saldo actual (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existing != null && inUse) {
                    Text(
                        text = "No se puede eliminar: esta cuenta tiene movimientos.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (error != null) {
                    Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        PrimaryButton(
            text = "Guardar",
            onClick = { save() },
            modifier = Modifier.fillMaxWidth(),
        )
        if (existing != null) {
            SecondaryButton(
                text = if (existing.archived) "Restaurar cuenta" else "Archivar cuenta",
                onClick = {
                    Repo.setAccountArchived(existing.id, !existing.archived)
                    onDone()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (!inUse) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Eliminar cuenta", color = ExpenseRed)
                }
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Eliminar cuenta",
            text = "Se eliminará la cuenta «${existing.name}». No se puede deshacer.",
            confirmLabel = "Eliminar",
            onConfirm = {
                confirmDelete = false
                Repo.deleteAccount(existing.id)
                onDone()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun BalanceChangeDialog(change: PendingBalanceChange, onDismiss: () -> Unit) {
    val data = Repo.data
    val diff = change.newBalance - change.oldBalance
    val isIncrease = diff > 0
    val amount = abs(diff)
    val targetType = if (isIncrease) TxType.INCOME else TxType.EXPENSE
    var choice by remember { mutableStateOf(-1) } // 0 = Sí, 1 = No
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Cambio de saldo", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${change.account.name}: ${fmtMoney(change.oldBalance)} → ${fmtMoney(change.newBalance)}",
                    fontSize = 13.sp,
                )
                Text(
                    text = "¿Quieres registrar el cambio como un movimiento?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                PillSelector(
                    options = listOf("Sí", "No"),
                    selectedIndex = choice,
                    onSelect = { choice = it; error = null },
                )
                if (choice == 0) {
                    val categories = data.categories.filter { it.type == targetType }
                    DropdownField(
                        label = if (isIncrease) "Categoría (ingreso)" else "Categoría (gasto)",
                        items = categories,
                        selected = categories.find { it.id == categoryId },
                        itemLabel = { it.name },
                        itemIcon = { categoryIcon(it.emoji) },
                        onSelect = { categoryId = it.id },
                    )
                } else if (choice == 1) {
                    Text(
                        text = if (change.account.section == "Inversiones") {
                            "Se creará un movimiento «Modificar Saldo». En esta cuenta de Inversiones sí cuenta en los totales de la cuenta (Ingresos, Gastos y Balance)."
                        } else {
                            "Se creará un movimiento «Modificar Saldo». No contará en los totales (mes, año...)."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (error != null) {
                    Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (choice) {
                    0 -> {
                        if (categoryId == null) {
                            error = "Elige una categoría."
                        } else {
                            Repo.upsertTxn(
                                Txn(
                                    id = 0L,
                                    type = targetType,
                                    amount = amount,
                                    accountId = change.account.id,
                                    categoryId = categoryId,
                                    date = LocalDate.now(),
                                    note = "Ajuste de saldo",
                                )
                            )
                            onDismiss()
                        }
                    }
                    1 -> {
                        val adjustCategoryId = if (isIncrease) ADJUST_CATEGORY_INCOME_ID else ADJUST_CATEGORY_EXPENSE_ID
                        Repo.upsertTxn(
                            Txn(
                                id = 0L,
                                type = targetType,
                                amount = amount,
                                accountId = change.account.id,
                                categoryId = adjustCategoryId,
                                date = LocalDate.now(),
                                note = "Modificar saldo",
                                excludeFromTotals = true,
                            )
                        )
                        onDismiss()
                    }
                    else -> error = "Elige Sí o No."
                }
            }) {
                Text(
                    text = "Guardar",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun ArchivedAccountsScreen(
    accounts: List<Account>,
    onBack: () -> Unit,
    onRestore: (Account) -> Unit,
    onOpen: (Account) -> Unit,
) {
    val data = Repo.data
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailHeader(title = "Cuentas archivadas", onBack = onBack)
        if (accounts.isEmpty()) {
            EmptyState("🗄️", "Sin cuentas archivadas", "Cuando archives una cuenta aparecerá aquí.")
        } else {
            accounts
                .sortedBy { it.name.lowercase() }
                .forEach { account ->
                    SurfaceCard(padding = 12.dp, modifier = Modifier.clickable { onOpen(account) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(account.color).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(accountIcon(account.section), contentDescription = null, tint = Color(account.color), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(account.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${account.section} · ${fmtMoney(accountBalance(account, data))}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { onRestore(account) }) {
                                Text("Restaurar")
                            }
                        }
                    }
                }
        }
    }
}
