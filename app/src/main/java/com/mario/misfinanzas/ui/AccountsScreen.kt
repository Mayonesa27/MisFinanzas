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
import com.mario.misfinanzas.data.accountBalance
import com.mario.misfinanzas.data.fmtInput
import com.mario.misfinanzas.data.fmtMoney
import com.mario.misfinanzas.data.parseNum
import com.mario.misfinanzas.data.totalBalance

private val ACCOUNT_TYPES = listOf("Efectivo", "Banco", "Tarjeta", "Ahorro", "Inversión")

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
                    text = "${data.accounts.size} ${if (data.accounts.size == 1) "cuenta" else "cuentas"}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        data.accounts.forEach { account ->
            AccountCard(
                account = account,
                balance = accountBalance(account, data),
                onClick = { editing = account; showDialog = true },
            )
        }

        if (data.accounts.isEmpty()) {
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
    var initial by remember { mutableStateOf(existing?.initialBalance?.let { fmtInput(it) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val inUse = existing != null && data.transactions.any {
        it.accountId == existing.id || it.toAccountId == existing.id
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
                    onSelect = { type = it },
                )
                OutlinedTextField(
                    value = initial,
                    onValueChange = { initial = it; error = null },
                    label = { Text("Saldo inicial (€)") },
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
        },
        confirmButton = {
            TextButton(onClick = {
                val initialValue = if (initial.isBlank()) 0.0 else parseNum(initial)
                when {
                    name.isBlank() -> error = "Escribe un nombre."
                    initialValue == null -> error = "Saldo inicial no válido."
                    else -> {
                        val saved = Account(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            type = type,
                            initialBalance = initialValue,
                            color = accountColor(type),
                        )
                        Repo.upsertAccount(saved)
                        onDismiss()
                    }
                }
            }) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (existing != null && !inUse) {
                    TextButton(onClick = {
                        Repo.deleteAccount(existing.id)
                        onDismiss()
                    }) {
                        Text("Eliminar", color = ExpenseRed)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}
