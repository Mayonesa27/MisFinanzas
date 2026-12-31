package com.mario.misfinanzas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.Account
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.Txn
import com.mario.misfinanzas.data.accountBalance
import com.mario.misfinanzas.data.defaultAccountSection
import com.mario.misfinanzas.data.fmtInput
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.parseNum
import com.mario.misfinanzas.data.totalBalance
import java.time.LocalDate

private val ACCOUNT_TYPES = listOf("Efectivo", "Banco", "Tarjeta", "Ahorro", "Inversión")
private val ACCOUNT_SECTIONS = listOf("Efectivo", "Bancos", "Inversiones")

fun accountEmoji(type: String): String = when (type) {
    "Efectivo" -> "💵"
    "Banco" -> "🏦"
    "Tarjeta" -> "💳"
    "Ahorro" -> "🐷"
    "Inversión" -> "📈"
    else -> "👛"
}

fun accountColor(type: String): Long = when (type) {
    "Efectivo" -> 0xFF16A34A
    "Banco" -> 0xFF2563EB
    "Tarjeta" -> 0xFF8B5CF6
    "Ahorro" -> 0xFF0D9488
    "Inversión" -> 0xFFF59E0B
    else -> 0xFF0F766E
}

@Composable
fun AccountsScreen() {
    val data = Repo.data
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Account?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    if (showArchived) {
        ArchivedAccountsScreen(onBack = { showArchived = false })
        return
    }

    val activeAccounts = data.accounts.filter { !it.archived }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(
            title = "Cuentas",
            actions = {
                IconButton(onClick = { showArchived = true }) {
                    Icon(Icons.Default.Archive, contentDescription = "Cuentas archivadas")
                }
                IconButton(onClick = { editing = null; showDialog = true }) {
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
                    text = "${activeAccounts.size} ${if (activeAccounts.size == 1) "cuenta" else "cuentas"}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        ACCOUNT_SECTIONS.forEach { section ->
            val sectionAccounts = activeAccounts.filter { it.section == section }
            if (sectionAccounts.isNotEmpty()) {
                Text(
                    text = section,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                sectionAccounts.forEach { account ->
                    AccountCard(
                        account = account,
                        balance = accountBalance(account, data),
                        onClick = { editing = account; showDialog = true },
                    )
                }
            }
        }

        if (activeAccounts.isEmpty()) {
            EmptyState("👛", "Sin cuentas", "Añade una cuenta para empezar a registrar movimientos.")
        }

        SecondaryButton(
            text = "Añadir cuenta",
            onClick = { editing = null; showDialog = true },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDialog) {
        AccountDialog(existing = editing, onDismiss = { showDialog = false })
    }
}

@Composable
private fun ArchivedAccountsScreen(onBack: () -> Unit) {
    val data = Repo.data
    val archived = data.accounts.filter { it.archived }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(title = "Cuentas archivadas", onBack = onBack)

        if (archived.isEmpty()) {
            EmptyState("🗂️", "Sin cuentas archivadas", "Las cuentas archivadas aparecerán aquí.")
        } else {
            archived.forEach { account ->
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(account.color).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(accountEmoji(account.type), fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(account.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = account.type,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { Repo.setAccountArchived(account.id, false) }) {
                            Icon(Icons.Default.Unarchive, contentDescription = "Restaurar")
                            Spacer(Modifier.width(4.dp))
                            Text("Restaurar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCard(account: Account, balance: Double, onClick: () -> Unit) {
    SurfaceCard(modifier = Modifier.clickable { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(account.color).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(accountEmoji(account.type), fontSize = 20.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(account.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = account.type,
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
private fun AccountDialog(existing: Account?, onDismiss: () -> Unit) {
    val data = Repo.data
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "Efectivo") }
    var section by remember { mutableStateOf(existing?.section ?: defaultAccountSection(existing?.type ?: "Efectivo")) }
    var balanceText by remember { mutableStateOf(existing?.let { fmtInput(accountBalance(it, data)) } ?: "") }
    var initialText by remember { mutableStateOf(existing?.initialBalance?.let { fmtInput(it) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    // balance change handling state
    var showBalancePrompt by remember { mutableStateOf(false) }
    var pendingDiff by remember { mutableStateOf(0.0) }
    var pendingNewBalance by remember { mutableStateOf(0.0) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    val inUse = existing != null && data.transactions.any {
        it.accountId == existing.id || it.toAccountId == existing.id
    }

    val currentBalance = existing?.let { accountBalance(it, data) } ?: 0.0

    fun doSaveNoMovement() {
        val newBal = parseNum(balanceText) ?: currentBalance
        val diff = newBal - currentBalance
        // adjust initialBalance
        val newInitial = (existing?.initialBalance ?: 0.0) + diff
        val saved = Account(
            id = existing?.id ?: 0L,
            name = name.trim(),
            type = type,
            initialBalance = newInitial,
            color = accountColor(type),
            section = section,
            archived = existing?.archived ?: false,
        )
        Repo.upsertAccount(saved)
        onDismiss()
    }

    fun doSaveWithMovement() {
        val newBal = parseNum(balanceText) ?: currentBalance
        val diff = newBal - currentBalance
        val catId = selectedCategoryId ?: return
        val txType = if (diff < 0) TxType.EXPENSE else TxType.INCOME
        val tx = Txn(
            type = txType,
            amount = kotlin.math.abs(diff),
            accountId = existing!!.id,
            categoryId = catId,
            date = LocalDate.now(),
            note = "Ajuste de saldo",
        )
        Repo.upsertTxn(tx)
        // update account fields (name, type, section, color) without changing initialBalance
        val saved = Account(
            id = existing.id,
            name = name.trim(),
            type = type,
            initialBalance = existing.initialBalance,
            color = accountColor(type),
            section = section,
            archived = existing.archived,
        )
        Repo.upsertAccount(saved)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Nueva cuenta" else "Editar cuenta",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownField(
                    label = "Tipo",
                    items = ACCOUNT_TYPES,
                    selected = type,
                    itemLabel = { "${accountEmoji(it)} $it" },
                    onSelect = { t ->
                        val oldType = type
                        type = t
                        if (existing == null || section == defaultAccountSection(oldType)) {
                            section = defaultAccountSection(t)
                        }
                    },
                )
                DropdownField(
                    label = "Sección",
                    items = ACCOUNT_SECTIONS,
                    selected = section,
                    itemLabel = { it },
                    onSelect = { section = it },
                )
                if (existing == null) {
                    OutlinedTextField(
                        value = initialText,
                        onValueChange = { initialText = it; error = null },
                        label = { Text("Saldo inicial (€)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = "Saldo actual: ${fmtMoney(currentBalance)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = { balanceText = it; error = null },
                        label = { Text("Nuevo saldo (€)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (existing != null && inUse) {
                    Text(
                        text = "Esta cuenta tiene movimientos.",
                        fontSize = 11.sp,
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
                when {
                    name.isBlank() -> error = "Escribe un nombre."
                    existing == null -> {
                        val initialValue = if (initialText.isBlank()) 0.0 else parseNum(initialText)
                        if (initialValue == null) {
                            error = "Saldo inicial no válido."
                        } else {
                            val saved = Account(
                                id = 0L,
                                name = name.trim(),
                                type = type,
                                initialBalance = initialValue,
                                color = accountColor(type),
                                section = section,
                            )
                            Repo.upsertAccount(saved)
                            onDismiss()
                        }
                    }
                    else -> {
                        val newBal = if (balanceText.isBlank()) currentBalance else parseNum(balanceText)
                        if (newBal == null) {
                            error = "Saldo no válido."
                        } else if (newBal != currentBalance) {
                            pendingDiff = newBal - currentBalance
                            pendingNewBalance = newBal
                            showBalancePrompt = true
                        } else {
                            // no balance change, save fields
                            val saved = Account(
                                id = existing.id,
                                name = name.trim(),
                                type = type,
                                initialBalance = existing.initialBalance,
                                color = accountColor(type),
                                section = section,
                                archived = existing.archived,
                            )
                            Repo.upsertAccount(saved)
                            onDismiss()
                        }
                    }
                }
            }) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    if (existing.archived) {
                        TextButton(onClick = {
                            Repo.setAccountArchived(existing.id, false)
                            onDismiss()
                        }) { Text("Restaurar") }
                    } else {
                        TextButton(onClick = {
                            Repo.setAccountArchived(existing.id, true)
                            onDismiss()
                        }) { Text("Archivar") }
                    }
                    if (!inUse) {
                        TextButton(onClick = {
                            Repo.deleteAccount(existing.id)
                            onDismiss()
                        }) {
                            Text("Eliminar", color = ExpenseRed)
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )

    if (showBalancePrompt) {
        AlertDialog(
            onDismissRequest = { showBalancePrompt = false },
            title = { Text("¿Registrar el cambio como movimiento?", fontWeight = FontWeight.Bold) },
            text = {
                Text("El saldo cambia de ${fmtMoney(currentBalance)} a ${fmtMoney(pendingNewBalance)}.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showBalancePrompt = false
                    // YES: need category
                    selectedCategoryId = data.categories.firstOrNull {
                        it.type == if (pendingDiff < 0) TxType.EXPENSE else TxType.INCOME
                    }?.id
                    showCategoryPicker = true
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showBalancePrompt = false
                    doSaveNoMovement()
                }) { Text("No") }
            },
        )
    }

    if (showCategoryPicker) {
        val txType = if (pendingDiff < 0) TxType.EXPENSE else TxType.INCOME
        val cats = data.categories.filter { it.type == txType }
        AlertDialog(
            onDismissRequest = { showCategoryPicker = false },
            title = { Text("Elige categoría", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c ->
                        SurfaceCard(modifier = Modifier.clickable { selectedCategoryId = c.id }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(c.emoji, fontSize = 18.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(c.name, fontSize = 14.sp, fontWeight = if (selectedCategoryId == c.id) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    if (selectedCategoryId == null) {
                        Text("Selecciona una categoría.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selectedCategoryId != null) {
                        showCategoryPicker = false
                        doSaveWithMovement()
                    }
                }) { Text("Guardar", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryPicker = false }) { Text("Cancelar") }
            },
        )
    }
}
