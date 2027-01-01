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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.*

@Composable
fun InvestmentsScreen(
    onOpenAsset: (Long) -> Unit,
    onOpenInterests: () -> Unit,
) {
    val data = Repo.data
    var selectedYear by rememberSaveable { mutableStateOf<Int?>(null) }
    val years = investmentYears(data)
    val totals = investmentTotals(data, selectedYear)
    val summaries = data.assets.map { summaryFor(it, data) }
    val active = summaries.filter { isAssetActive(it) }.sortedBy { it.asset.name.lowercase() }
    val inactive = summaries.filter { !isAssetActive(it) }.sortedBy { it.asset.name.lowercase() }

    var tab by rememberSaveable { mutableStateOf(0) }
    var showNewAsset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(title = "Cartera")

        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Resumen total", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (selectedYear == null) {
                            "Suma de todos los valores, activos e inactivos"
                        } else {
                            "Datos solo de $selectedYear"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                DropdownField(
                    label = null,
                    items = listOf<Int?>(null) + years,
                    selected = selectedYear,
                    itemLabel = { it?.toString() ?: "Siempre" },
                    onSelect = { selectedYear = it },
                    modifier = Modifier.width(116.dp),
                    compact = true,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatTile(
                        "Total compras",
                        fmtMoney(totals.compras),
                        MaterialTheme.colorScheme.onSurface,
                        Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        "Total dividendos",
                        fmtMoney(totals.dividendos),
                        IncomeGreen,
                        Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        "Total intereses",
                        fmtMoney(totals.intereses),
                        IncomeGreen,
                        Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        "Ganancias por ventas",
                        fmtMoney(totals.ganancias),
                        if (totals.ganancias >= 0) IncomeGreen else ExpenseRed,
                        Modifier.fillMaxWidth(),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatTile(
                        "Total ventas",
                        fmtMoney(totals.ventas),
                        MaterialTheme.colorScheme.onSurface,
                        Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        "Impuestos dividendos",
                        fmtMoney(totals.impuestosDividendos),
                        ExpenseRed,
                        Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        "Impuestos intereses",
                        fmtMoney(totals.impuestosIntereses),
                        ExpenseRed,
                        Modifier.fillMaxWidth(),
                    )
                    StatTile(
                        "Comisiones C/V",
                        fmtMoney(totals.comisionesCV),
                        ExpenseRed,
                        Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                    Text(
                        text = "TOTAL GANADO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fmtMoney(totals.totalGanado),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (totals.totalGanado >= 0) IncomeGreen else ExpenseRed,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Total ganado = ganancias en ventas + dividendos + intereses. Los impuestos son informativos.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(
                text = "Intereses",
                onClick = onOpenInterests,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = "Nuevo valor",
                onClick = { showNewAsset = true },
                modifier = Modifier.weight(1f),
            )
        }

        PillSelector(
            options = listOf("Activos (${active.size})", "Inactivos (${inactive.size})"),
            selectedIndex = tab,
            onSelect = { tab = it },
        )

        val list = if (tab == 0) active else inactive
        if (list.isEmpty()) {
            EmptyState(
                emoji = if (tab == 0) "📈" else "🗂️",
                title = if (tab == 0) "Sin valores activos" else "Sin valores inactivos",
                subtitle = if (tab == 0) {
                    "Añade un valor con «Nuevo valor» y registra sus compras, ventas y dividendos."
                } else {
                    "Aquí aparecerán los valores que hayas vendido por completo."
                },
            )
        } else {
            list.forEach { summary ->
                AssetCard(summary = summary, onClick = { onOpenAsset(summary.asset.id) })
            }
        }

        Text(
            text = "El balance usa FIFO: se venden primero las acciones más antiguas compradas. Los valores con 0 acciones pasan a «Inactivos».",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showNewAsset) {
        AssetNameDialog(existing = null, onDismiss = { showNewAsset = false })
    }
}

@Composable
private fun AssetCard(summary: AssetSummary, onClick: () -> Unit) {
    SurfaceCard(modifier = Modifier.clickable { onClick() }, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text("📈", fontSize = 18.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = summary.asset.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${fmtNum(summary.remainingShares)} acciones" +
                        if (summary.hasBuys && summary.balance != 0.0) " · Balance ${fmtMoney(summary.balance)}" else "",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniStat("Compras", fmtMoney(summary.compras), Modifier.weight(1f))
            MiniStat("Ventas", fmtMoney(summary.ventas), Modifier.weight(1f))
            MiniStat("Dividendos", fmtMoney(summary.dividendos), Modifier.weight(1f))
            MiniStat(
                "Balance",
                fmtMoney(summary.balance),
                Modifier.weight(1f),
                if (summary.balance >= 0) IncomeGreen else ExpenseRed,
            )
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    Column(modifier) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AssetNameDialog(existing: Asset?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Nuevo valor" else "Renombrar valor",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nombre (ej. Nvidia, Repsol)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    error = "Escribe un nombre."
                } else {
                    Repo.upsertAsset(
                        Asset(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            note = existing?.note ?: "",
                        )
                    )
                    onDismiss()
                }
            }) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
