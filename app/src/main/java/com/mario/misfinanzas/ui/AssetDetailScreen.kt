package com.mario.misfinanzas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.*
import java.time.LocalDate

@Composable
fun AssetDetailScreen(assetId: Long, onBack: () -> Unit) {
    val data = Repo.data
    val asset = data.assets.find { it.id == assetId }
    if (asset == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val summary = summaryFor(asset, data)
    val buys = data.buys.filter { it.assetId == assetId }.sortedWith(compareByDescending<Buy> { it.date }.thenByDescending { it.id })
    val sells = data.sells.filter { it.assetId == assetId }.sortedWith(compareByDescending<Sell> { it.date }.thenByDescending { it.id })
    val divs = data.dividends.filter { it.assetId == assetId }.sortedWith(compareByDescending<Dividend> { it.date }.thenByDescending { it.id })
    val boughtShares = buys.sumOf { it.shares }
    val soldShares = sells.sumOf { it.shares }

    var tab by rememberSaveable { mutableStateOf(0) }
    var showRename by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    var showBuy by remember { mutableStateOf(false) }
    var editBuy by remember { mutableStateOf<Buy?>(null) }
    var showSell by remember { mutableStateOf(false) }
    var editSell by remember { mutableStateOf<Sell?>(null) }
    var showDiv by remember { mutableStateOf(false) }
    var editDiv by remember { mutableStateOf<Dividend?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(
            title = asset.name,
            onBack = onBack,
            actions = {
                IconButton(onClick = { showRename = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Renombrar")
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                }
            },
        )

        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Resumen del valor", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isAssetActive(summary)) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = if (isAssetActive(summary)) "Activo" else "Inactivo",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAssetActive(summary)) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoTile("Compras", fmtMoney(summary.compras), Modifier.weight(1f))
                InfoTile("Ventas", fmtMoney(summary.ventas), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoTile("Dividendos", fmtMoney(summary.dividendos), Modifier.weight(1f))
                InfoTile("Coste FIFO", fmtMoney(summary.fifoCost), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoTile("Ganancias ventas", fmtMoney(summary.ganancias), Modifier.weight(1f))
                InfoTile("Balance", fmtMoney(summary.balance), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoTile("Acciones restantes", fmtNum(summary.remainingShares), Modifier.weight(1f))
                InfoTile(
                    "Compradas / vendidas",
                    "${fmtNum(boughtShares)} / ${fmtNum(soldShares)}",
                    Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Balance = ventas + dividendos − coste FIFO de lo vendido. Si no hay ventas, el balance son solo los dividendos.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        PillSelector(
            options = listOf("Compra (${buys.size})", "Venta (${sells.size})", "Dividendos (${divs.size})"),
            selectedIndex = tab,
            onSelect = { tab = it },
        )

        when (tab) {
            0 -> {
                SessionHeader(
                    count = buys.size,
                    total = summary.compras,
                    addLabel = "Añadir compra",
                    onAdd = { editBuy = null; showBuy = true },
                )
                if (buys.isEmpty()) {
                    Text("Sin compras todavía.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    buys.forEach { b ->
                        SurfaceCard(
                            modifier = Modifier.clickable { editBuy = b; showBuy = true },
                            padding = 12.dp,
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(formatShortDate(b.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${fmtNum(b.shares)} acc × ${fmtMoney(b.price)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Importe ${fmtMoney(b.amount())} · Impuestos ${fmtMoney(b.taxes)}" +
                                            if (b.note.isNotBlank()) " · ${b.note}" else "",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(fmtMoney(b.net()), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            1 -> {
                SessionHeader(
                    count = sells.size,
                    total = summary.ventas,
                    addLabel = "Añadir venta",
                    onAdd = { editSell = null; showSell = true },
                )
                if (sells.isEmpty()) {
                    Text("Sin ventas todavía.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    sells.forEach { s ->
                        SurfaceCard(
                            modifier = Modifier.clickable { editSell = s; showSell = true },
                            padding = 12.dp,
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(formatShortDate(s.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${fmtNum(s.shares)} acc × ${fmtMoney(s.price)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Importe ${fmtMoney(s.amount())} · Impuestos ${fmtMoney(s.taxes)}" +
                                            if (s.note.isNotBlank()) " · ${s.note}" else "",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(fmtMoney(s.net()), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            else -> {
                SessionHeader(
                    count = divs.size,
                    total = summary.dividendos,
                    addLabel = "Añadir dividendo",
                    onAdd = { editDiv = null; showDiv = true },
                )
                if (divs.isEmpty()) {
                    Text("Sin dividendos todavía.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    divs.forEach { d ->
                        SurfaceCard(
                            modifier = Modifier.clickable { editDiv = d; showDiv = true },
                            padding = 12.dp,
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(formatShortDate(d.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${fmtNum(d.shares)} acc × ${fmtMoney(d.perShare)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Bruto ${fmtMoney(d.gross())} · Impuestos ${fmtMoney(d.taxes)}" +
                                            if (d.note.isNotBlank()) " · ${d.note}" else "",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(fmtMoney(d.net()), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        AssetNameDialog(existing = asset, onDismiss = { showRename = false })
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar valor",
            text = "Se borrarán «${asset.name}» y todos sus movimientos de compra, venta y dividendos.",
            onConfirm = {
                confirmDelete = false
                Repo.deleteAsset(asset.id)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }
    if (showBuy) {
        BuyDialog(assetId = assetId, existing = editBuy, onDismiss = { showBuy = false })
    }
    if (showSell) {
        SellDialog(
            assetId = assetId,
            existing = editSell,
            defaultShares = summary.remainingShares.coerceAtLeast(0.0),
            onDismiss = { showSell = false },
        )
    }
    if (showDiv) {
        DividendDialog(
            assetId = assetId,
            existing = editDiv,
            defaultShares = summary.remainingShares.coerceAtLeast(0.0),
            onDismiss = { showDiv = false },
        )
    }
}

@Composable
private fun SessionHeader(count: Int, total: Double, addLabel: String, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$count ${if (count == 1) "registro" else "registros"} · Total ${fmtMoney(total)}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAdd) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(addLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PreviewBox(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(10.dp),
        )
    }
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                content()
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) { Text("Guardar", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Eliminar", color = ExpenseRed) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}

@Composable
private fun BuyDialog(assetId: Long, existing: Buy?, onDismiss: () -> Unit) {
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var shares by remember { mutableStateOf(existing?.shares?.let { fmtInput(it) } ?: "") }
    var price by remember { mutableStateOf(existing?.price?.let { fmtInput(it) } ?: "") }
    var taxes by remember { mutableStateOf(existing?.taxes?.let { fmtInput(it) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val sh = parseNum(shares)
    val pr = parseNum(price)
    val tx = if (taxes.isBlank()) 0.0 else parseNum(taxes)
    val validPreview = sh != null && pr != null && tx != null
    val previewAmount = if (validPreview) sh!! * pr!! else 0.0
    val previewNet = previewAmount + (tx ?: 0.0)

    FormDialog(
        title = if (existing == null) "Nueva compra" else "Editar compra",
        onDismiss = onDismiss,
        onSave = {
            when {
                sh == null || sh <= 0.0 -> error = "Escribe las acciones (mayor que 0)."
                pr == null || pr < 0.0 -> error = "Precio no válido."
                tx == null || tx < 0.0 -> error = "Impuestos no válidos."
                else -> {
                    Repo.upsertBuy(
                        Buy(
                            id = existing?.id ?: 0L,
                            assetId = assetId,
                            date = date,
                            shares = sh,
                            price = pr,
                            taxes = tx,
                            note = note.trim(),
                        )
                    )
                    onDismiss()
                }
            }
        },
        onDelete = existing?.let {
            {
                Repo.deleteBuy(it.id)
                onDismiss()
            }
        },
    ) {
        Column {
            Text("Fecha", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            DateField(date = date, onChange = { date = it })
        }
        NumberField(shares, { shares = it; error = null }, "Acciones")
        NumberField(price, { price = it; error = null }, "Precio por acción (€)")
        NumberField(taxes, { taxes = it; error = null }, "Impuestos / comisiones (€)")
                    NoteField(value = note, onValueChange = { note = it })
        if (validPreview) {
            PreviewBox("Importe: ${fmtMoney(previewAmount)} · Total neto: ${fmtMoney(previewNet)}")
        }
        if (error != null) {
            Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun SellDialog(assetId: Long, existing: Sell?, defaultShares: Double, onDismiss: () -> Unit) {
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var shares by remember {
        mutableStateOf(
            existing?.shares?.let { fmtInput(it) }
                ?: if (defaultShares > 0.0) fmtInput(defaultShares) else ""
        )
    }
    var price by remember { mutableStateOf(existing?.price?.let { fmtInput(it) } ?: "") }
    var taxes by remember { mutableStateOf(existing?.taxes?.let { fmtInput(it) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val sh = parseNum(shares)
    val pr = parseNum(price)
    val tx = if (taxes.isBlank()) 0.0 else parseNum(taxes)
    val validPreview = sh != null && pr != null && tx != null
    val previewAmount = if (validPreview) sh!! * pr!! else 0.0
    val previewNet = previewAmount - (tx ?: 0.0)

    FormDialog(
        title = if (existing == null) "Nueva venta" else "Editar venta",
        onDismiss = onDismiss,
        onSave = {
            when {
                sh == null || sh <= 0.0 -> error = "Escribe las acciones (mayor que 0)."
                pr == null || pr < 0.0 -> error = "Precio no válido."
                tx == null || tx < 0.0 -> error = "Impuestos no válidos."
                else -> {
                    Repo.upsertSell(
                        Sell(
                            id = existing?.id ?: 0L,
                            assetId = assetId,
                            date = date,
                            shares = sh,
                            price = pr,
                            taxes = tx,
                            note = note.trim(),
                        )
                    )
                    onDismiss()
                }
            }
        },
        onDelete = existing?.let {
            {
                Repo.deleteSell(it.id)
                onDismiss()
            }
        },
    ) {
        Column {
            Text("Fecha", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            DateField(date = date, onChange = { date = it })
        }
        NumberField(shares, { shares = it; error = null }, "Acciones")
        NumberField(price, { price = it; error = null }, "Precio por acción (€)")
        NumberField(taxes, { taxes = it; error = null }, "Impuestos / comisiones (€)")
                    NoteField(value = note, onValueChange = { note = it })
        if (validPreview) {
            PreviewBox("Importe: ${fmtMoney(previewAmount)} · Total neto: ${fmtMoney(previewNet)}")
        }
        if (error != null) {
            Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun DividendDialog(assetId: Long, existing: Dividend?, defaultShares: Double, onDismiss: () -> Unit) {
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var shares by remember {
        mutableStateOf(
            existing?.shares?.let { fmtInput(it) }
                ?: if (defaultShares > 0.0) fmtInput(defaultShares) else ""
        )
    }
    var perShare by remember { mutableStateOf(existing?.perShare?.let { fmtInput(it) } ?: "") }
    var taxes by remember { mutableStateOf(existing?.taxes?.let { fmtInput(it) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val sh = parseNum(shares)
    val ps = parseNum(perShare)
    val tx = if (taxes.isBlank()) 0.0 else parseNum(taxes)
    val validPreview = sh != null && ps != null && tx != null
    val previewGross = if (validPreview) sh!! * ps!! else 0.0
    val previewNet = previewGross - (tx ?: 0.0)

    FormDialog(
        title = if (existing == null) "Nuevo dividendo" else "Editar dividendo",
        onDismiss = onDismiss,
        onSave = {
            when {
                sh == null || sh <= 0.0 -> error = "Escribe las acciones (mayor que 0)."
                ps == null || ps < 0.0 -> error = "Dividendo por acción no válido."
                tx == null || tx < 0.0 -> error = "Impuestos no válidos."
                else -> {
                    Repo.upsertDividend(
                        Dividend(
                            id = existing?.id ?: 0L,
                            assetId = assetId,
                            date = date,
                            shares = sh,
                            perShare = ps,
                            taxes = tx,
                            note = note.trim(),
                        )
                    )
                    onDismiss()
                }
            }
        },
        onDelete = existing?.let {
            {
                Repo.deleteDividend(it.id)
                onDismiss()
            }
        },
    ) {
        Column {
            Text("Fecha", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            DateField(date = date, onChange = { date = it })
        }
        NumberField(shares, { shares = it; error = null }, "Acciones")
        NumberField(perShare, { perShare = it; error = null }, "Dividendo por acción (€)")
        NumberField(taxes, { taxes = it; error = null }, "Impuestos (€)")
                    NoteField(value = note, onValueChange = { note = it })
        if (validPreview) {
            PreviewBox("Bruto: ${fmtMoney(previewGross)} · Total neto: ${fmtMoney(previewNet)}")
        }
        if (error != null) {
            Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun InterestsScreen(onBack: () -> Unit) {
    val data = Repo.data
    val list = data.interests.sortedWith(compareByDescending<Interest> { it.date }.thenByDescending { it.id })
    val totalGross = list.sumOf { it.gross }
    val totalTaxes = list.sumOf { it.taxes }
    val totalNet = list.sumOf { it.net() }

    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Interest?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(
            title = "Intereses",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; showDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo interés")
                }
            },
        )

        SurfaceCard {
            Text("Total intereses netos", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(fmtMoney(totalNet), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = IncomeGreen)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Bruto ${fmtMoney(totalGross)} · Impuestos ${fmtMoney(totalTaxes)}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (list.isEmpty()) {
            EmptyState(
                emoji = "💶",
                title = "Sin intereses",
                subtitle = "Añade los intereses que te pague el banco o la cuenta remunerada.",
            )
        } else {
            val byYear = list.groupBy { it.date.year }.toSortedMap(compareByDescending { it })
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                byYear.forEach { (year, items) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .padding(top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = year.toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Neto ${fmtMoney(items.sumOf { it.net() })}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IncomeGreen,
                        )
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items.forEach { i ->
                                    SurfaceCard(
                                        modifier = Modifier.clickable { editing = i; showDialog = true },
                                        padding = 8.dp,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = formatShortDate(i.date) + if (i.note.isNotBlank()) " · ${i.note}" else "",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("Bruto ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(
                                                        text = fmtMoney(i.gross),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF2563EB),
                                                    )
                                                    Text(" · Impuesto ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(
                                                        text = fmtMoney(i.taxes),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = ExpenseRed,
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = fmtMoney(i.net()),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IncomeGreen,
                                            )
                                        }
                                    }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        InterestDialog(existing = editing, onDismiss = { showDialog = false })
    }
}

@Composable
private fun InterestDialog(existing: Interest?, onDismiss: () -> Unit) {
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var gross by remember { mutableStateOf(existing?.gross?.let { fmtInput(it) } ?: "") }
    var taxes by remember { mutableStateOf(existing?.taxes?.let { fmtInput(it) } ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val gr = parseNum(gross)
    val tx = if (taxes.isBlank()) 0.0 else parseNum(taxes)
    val validPreview = gr != null && tx != null
    val previewNet = (gr ?: 0.0) - (tx ?: 0.0)

    FormDialog(
        title = if (existing == null) "Nuevo interés" else "Editar interés",
        onDismiss = onDismiss,
        onSave = {
            when {
                gr == null || gr <= 0.0 -> error = "Escribe el importe bruto (mayor que 0)."
                tx == null || tx < 0.0 -> error = "Impuestos no válidos."
                else -> {
                    Repo.upsertInterest(
                        Interest(
                            id = existing?.id ?: 0L,
                            date = date,
                            gross = gr,
                            taxes = tx,
                            note = note.trim(),
                        )
                    )
                    onDismiss()
                }
            }
        },
        onDelete = existing?.let {
            {
                Repo.deleteInterest(it.id)
                onDismiss()
            }
        },
    ) {
        Column {
            Text("Fecha", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            DateField(date = date, onChange = { date = it })
        }
        NumberField(gross, { gross = it; error = null }, "Importe bruto (€)")
        NumberField(taxes, { taxes = it; error = null }, "Impuestos (€)")
                    NoteField(value = note, onValueChange = { note = it })
        if (validPreview) {
            PreviewBox("Total neto: ${fmtMoney(previewNet)}")
        }
        if (error != null) {
            Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
        }
    }
}
