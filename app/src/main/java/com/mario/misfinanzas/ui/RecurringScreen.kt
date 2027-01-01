package com.mario.misfinanzas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.Account
import com.mario.misfinanzas.data.Recurring
import com.mario.misfinanzas.data.RepeatType
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.fmtInput
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.formatShortDate
import com.mario.misfinanzas.data.nextDate
import com.mario.misfinanzas.data.parseNum
import java.time.LocalDate

@Composable
fun RecurringScreen(onBack: () -> Unit, editId: Long? = null) {
    val initial = if (editId != null) Repo.data.recurrings.find { it.id == editId } else null
    var showEditor by remember { mutableStateOf(initial != null) }
    var editing by remember { mutableStateOf(initial) }

    if (showEditor) {
        RecurringEditorScreen(
            existing = editing,
            onDismiss = { showEditor = false; editing = null },
        )
        return
    }

    val data = Repo.data
    val list = data.recurrings.sortedWith(compareBy({ it.startDate }, { it.id }))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(
            title = "Fijos",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; showEditor = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo fijo")
                }
            },
        )
        Text(
            text = "Gastos e ingresos que se repiten solos (cada día, semana, mes o año). Los movimientos se crean al abrir la app.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (list.isEmpty()) {
            EmptyState(
                emoji = "🔁",
                title = "Sin fijos",
                subtitle = "Pulsa + para añadir un gasto o ingreso que se repita.",
            )
        } else {
            list.forEach { r ->
                val category = data.categories.find { it.id == r.categoryId }
                val account = data.accounts.find { it.id == r.accountId }
                val color = if (r.type == TxType.INCOME) IncomeGreen else ExpenseRed
                SurfaceCard(
                    modifier = Modifier.clickable { editing = r; showEditor = true },
                    padding = 12.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            categoryIcon(category?.emoji ?: "other"),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = r.note.ifBlank { category?.name ?: (if (r.type == TxType.INCOME) "Ingreso fijo" else "Gasto fijo") },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = r.repeat.label +
                                    " · " + (account?.name ?: "Cuenta") +
                                    " · próximo " + formatShortDate(r.nextDate()) +
                                    if (r.active) "" else " · Pausado",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = (if (r.type == TxType.INCOME) "+" else "−") + fmtMoney(r.amount),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = color,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringEditorScreen(existing: Recurring?, onDismiss: () -> Unit) {
    val data = Repo.data
    val selectableAccounts = data.accounts.filter {
        !it.archived || it.id == existing?.accountId
    }
    var type by remember { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var amount by remember { mutableStateOf(existing?.amount?.let { fmtInput(it) } ?: "") }
    var accountId by remember {
        mutableStateOf(existing?.accountId ?: selectableAccounts.firstOrNull()?.id)
    }
    var categoryId by remember {
        mutableStateOf(
            existing?.categoryId
                ?: data.categories.firstOrNull { it.type == TxType.EXPENSE && !it.hidden }?.id
        )
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var startDate by remember { mutableStateOf(existing?.startDate ?: LocalDate.now()) }
    var repeat by remember { mutableStateOf(existing?.repeat ?: RepeatType.MONTHLY) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save() {
        val value = parseNum(amount)
        when {
            value == null || value <= 0.0 -> error = "Escribe un importe mayor que 0."
            accountId == null -> error = "Elige una cuenta."
            categoryId == null -> error = "Elige una categoría."
            else -> {
                val keepProgress = existing != null &&
                    existing.startDate == startDate && existing.repeat == repeat
                Repo.upsertRecurring(
                    Recurring(
                        id = existing?.id ?: 0L,
                        type = type,
                        amount = value,
                        accountId = accountId!!,
                        categoryId = categoryId,
                        note = note.trim(),
                        startDate = startDate,
                        repeat = repeat,
                        lastApplied = if (keepProgress) existing?.lastApplied else null,
                        active = true,
                    )
                )
                onDismiss()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
            DetailHeader(
                title = if (existing == null) "Nuevo fijo" else "Editar fijo",
                onBack = onDismiss,
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar fijo")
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
                        options = listOf("Gasto", "Ingreso"),
                        selectedIndex = if (type == TxType.INCOME) 1 else 0,
                        onSelect = { index ->
                            type = if (index == 1) TxType.INCOME else TxType.EXPENSE
                            val current = data.categories.find { it.id == categoryId }
                            if (current == null || current.type != type) {
                                categoryId = data.categories.firstOrNull { it.type == type && !it.hidden }?.id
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
                    DropdownField(
                        label = "Cuenta",
                        items = selectableAccounts,
                        selected = selectableAccounts.find { it.id == accountId },
                        itemLabel = { it.name },
                        itemIcon = { accountIcon(it.section) },
                        itemColor = { Color(accountColor(it.section)) },
                        onSelect = { account: Account -> accountId = account.id },
                    )
                    val categories = data.categories.filter { it.type == type && !it.hidden }
                    DropdownField(
                        label = "Categoría",
                        items = categories,
                        selected = categories.find { it.id == categoryId },
                        itemLabel = { it.name },
                        itemIcon = { categoryIcon(it.emoji) },
                        onSelect = { categoryId = it.id },
                    )
                    Column {
                        Text(
                            text = "Fecha (primera vez)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        DateField(date = startDate, onChange = { startDate = it })
                    }
                    DropdownField(
                        label = "Repetición",
                        items = RepeatType.entries,
                        selected = repeat,
                        itemLabel = { it.label },
                        onSelect = { repeat = it },
                    )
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
            if (existing != null) {
                SecondaryButton(
                    text = if (existing.active) "Pausar fijo" else "Reanudar fijo",
                    onClick = {
                        Repo.setRecurringActive(existing.id, !existing.active)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = if (existing.active) {
                        "Pausado: no se crearán movimientos nuevos hasta que lo reanudes."
                    } else {
                        "Al reanudar se crean los movimientos que falten hasta hoy."
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Eliminar fijo",
            text = "Se borrará este fijo. Los movimientos ya creados se conservan.",
            confirmLabel = "Eliminar",
            onConfirm = {
                confirmDelete = false
                Repo.deleteRecurring(existing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
