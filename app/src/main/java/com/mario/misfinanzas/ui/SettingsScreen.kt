package com.mario.misfinanzas.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.*
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenRecurring: () -> Unit = {}) {
    val data = Repo.data
    val context = LocalContext.current
    var lastBackup by remember { mutableStateOf(AutoBackup.lastBackupDate(context)) }
    var backupEnabled by remember { mutableStateOf(AutoBackup.isEnabled(context)) }
    var backupInterval by remember { mutableStateOf(AutoBackup.intervalDays(context)) }
    var backupKeep by remember { mutableStateOf(AutoBackup.keepCount(context)) }
    var showBackups by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<File?>(null) }
    var externalName by remember { mutableStateOf(ExternalBackup.folderName(context)) }
    var openSection by rememberSaveable { mutableStateOf<String?>(null) }

    var categoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var budgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<Budget?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var pinDialog by remember { mutableStateOf<PinDialogMode?>(null) }
    val bioAvailable = remember { biometricAvailable(context) }
    val scope = rememberCoroutineScope()
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    var pendingUpdate by remember { mutableStateOf<UpdateChecker.UpdateInfo?>(null) }

    fun enableBiometric() {
        if (!biometricAvailable(context)) {
            Toast.makeText(context, "Configura una huella en el teléfono primero", Toast.LENGTH_SHORT).show()
            return
        }
        val act = context.findActivity() ?: return
        showBiometricPrompt(act, onSuccess = {
            AppSettings.setBiometricEnabled(true)
            Toast.makeText(context, "Huella activada", Toast.LENGTH_SHORT).show()
        })
    }

    fun toggleBiometric() {
        if (AppSettings.biometric) AppSettings.setBiometricEnabled(false) else enableBiometric()
    }

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        AppLock.hold = false
        if (uri != null) {
            val result = ExternalBackup.setFolder(context, uri)
            externalName = ExternalBackup.folderName(context)
            val msg = when (result) {
                ExternalBackup.LinkResult.RESTORED -> "Datos recuperados de la carpeta"
                ExternalBackup.LinkResult.LINKED -> "Se guardará una copia en esa carpeta"
                ExternalBackup.LinkResult.FAILED -> "No se pudo usar la carpeta"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleExternal() {
        if (externalName != null) {
            ExternalBackup.clearFolder(context)
            externalName = null
            Toast.makeText(context, "Ya no se guarda fuera de la app", Toast.LENGTH_SHORT).show()
        } else {
            AppLock.hold = true
            folderLauncher.launch(null)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        AppLock.hold = false
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(Repo.exportJson().toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            Toast.makeText(
                context,
                if (ok) "Copia exportada" else "No se pudo exportar la copia",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        AppLock.hold = false
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            val ok = text != null && Repo.importJson(text)
            Toast.makeText(
                context,
                if (ok) "Copia importada" else "El archivo no es una copia válida",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        AppLock.hold = false
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(Repo.data.transactionsCsv().toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            Toast.makeText(
                context,
                if (ok) "CSV exportado" else "No se pudo exportar el CSV",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(title = "Ajustes", onBack = onBack)

        // Apariencia
        SettingsSection(
            title = "Apariencia",
            subtitle = "Tema: ${AppSettings.themeMode.label} · Color: ${AppSettings.appAccent.label}",
            icon = Icons.Default.Palette,
            expanded = openSection == "apariencia",
            onToggle = { openSection = if (openSection == "apariencia") null else "apariencia" },
        ) {
            Text(
                text = "Tema",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            PillSelector(
                options = ThemeMode.entries.map { it.label },
                selectedIndex = ThemeMode.entries.indexOf(AppSettings.themeMode),
                onSelect = { AppSettings.setTheme(ThemeMode.entries[it]) },
            )
            Text(
                text = "Color de la app",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AppAccent.entries.forEach { accent ->
                    val selected = AppSettings.appAccent == accent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { AppSettings.setAccent(accent) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(accent.lightPrimary)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Color seleccionado",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = accent.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Seguridad
        SettingsSection(
            title = "Seguridad",
            subtitle = when {
                !AppSettings.hasPin -> "Sin bloqueo: activa un PIN"
                AppSettings.biometric -> "PIN y huella activados"
                else -> "Bloqueo con PIN activado"
            },
            icon = Icons.Default.Security,
            expanded = openSection == "seguridad",
            onToggle = { openSection = if (openSection == "seguridad") null else "seguridad" },
        ) {
            Text(
                text = if (AppSettings.hasPin) {
                    "La app pide tu PIN al abrirla o al volver a ella."
                } else {
                    "Protege la app con un PIN de 4 a 6 dígitos y, si quieres, con tu huella."
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            if (!AppSettings.hasPin) {
                BackupRow(
                    icon = Icons.Default.Lock,
                    title = "Activar bloqueo con PIN",
                    subtitle = "Se pedirá al abrir la app",
                    onClick = { pinDialog = PinDialogMode.CREATE },
                )
            } else {
                BackupRow(
                    icon = Icons.Default.Password,
                    title = "Cambiar PIN",
                    subtitle = "Pide el PIN actual y luego el nuevo",
                    onClick = { pinDialog = PinDialogMode.CHANGE },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BackupRow(
                    icon = Icons.Default.Fingerprint,
                    title = "Usar huella",
                    subtitle = when {
                        AppSettings.biometric -> "Activada: puedes desbloquear con la huella"
                        !bioAvailable -> "No hay huella configurada en este teléfono"
                        else -> "Desbloquea con la huella además del PIN"
                    },
                    onClick = { toggleBiometric() },
                    trailing = if (bioAvailable) {
                        {
                            Switch(
                                checked = AppSettings.biometric,
                                onCheckedChange = { toggleBiometric() },
                            )
                        }
                    } else {
                        null
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BackupRow(
                    icon = Icons.Default.LockOpen,
                    title = "Quitar bloqueo",
                    subtitle = "La app dejará de pedir PIN y huella",
                    danger = true,
                    onClick = { pinDialog = PinDialogMode.REMOVE },
                )
            }
        }

        // Categorías
        SettingsSection(
            title = "Categorías",
            subtitle = "${data.categories.count { !it.hidden }} categorías · añadir o editar",
            icon = Icons.Default.Category,
            expanded = openSection == "categorias",
            onToggle = { openSection = if (openSection == "categorias") null else "categorias" },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { editingCategory = null; categoryDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Añadir", fontWeight = FontWeight.SemiBold)
                }
            }
            listOf(TxType.EXPENSE to "Gastos", TxType.INCOME to "Ingresos").forEach { (type, title) ->
                Text(
                    text = title.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
                data.categories.filter { it.type == type && !it.hidden }.forEach { category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { editingCategory = category; categoryDialog = true }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(category.color).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                categoryIcon(category.emoji),
                                contentDescription = null,
                                tint = Color(category.color),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(category.name, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar categoría",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Presupuestos
        SettingsSection(
            title = "Presupuestos",
            subtitle = "${data.budgets.size} presupuestos mensuales · añadir o editar",
            icon = Icons.Default.Savings,
            expanded = openSection == "presupuestos",
            onToggle = { openSection = if (openSection == "presupuestos") null else "presupuestos" },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { editingBudget = null; budgetDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Añadir", fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                text = "Se aplican a todos los meses. Puedes crear uno total y otros por categoría.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (data.budgets.isEmpty()) {
                Text(
                    text = "Sin presupuestos todavía.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                data.budgets
                    .sortedWith(compareBy({ it.categoryId != null }, { it.categoryId ?: 0L }))
                    .forEach { budget ->
                        val category = data.categories.find { it.id == budget.categoryId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editingBudget = budget; budgetDialog = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (category != null) categoryIcon(category.emoji) else Icons.Default.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = category?.name ?: "Total mensual",
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(fmtMoney(budget.amount), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar presupuesto",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
            }
        }

        // Movimientos fijos
        SettingsSection(
            title = "Movimientos fijos",
            subtitle = "Gastos e ingresos que se repiten",
            icon = Icons.Default.Repeat,
            expanded = openSection == "movimientos",
            onToggle = { openSection = if (openSection == "movimientos") null else "movimientos" },
        ) {
            Text(
                text = "Gastos e ingresos que se repiten cada día, semana, mes o año.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            BackupRow(
                icon = Icons.Default.Repeat,
                title = "Gestionar fijos",
                subtitle = "Añadir, editar o eliminar gastos e ingresos fijos",
                onClick = onOpenRecurring,
            )
        }

        // Copia de seguridad
        SettingsSection(
            title = "Copias de seguridad",
            subtitle = if (externalName != null) {
                "Guardar fuera de la app: $externalName"
            } else {
                "Copia automática, copias guardadas y restaurar"
            },
            icon = Icons.Default.Save,
            expanded = openSection == "copias",
            onToggle = { openSection = if (openSection == "copias") null else "copias" },
        ) {
            Text(
                text = "Todo se guarda en este teléfono. Configura la copia automática o haz una copia cuando quieras.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            BackupRow(
                icon = Icons.Default.Folder,
                title = "Guardar fuera de la app",
                subtitle = if (externalName != null) {
                    "Sí: se guarda en «$externalName». Tus datos siguen ahí aunque borres e instales la app."
                } else {
                    "Elige una carpeta. Tus datos siguen ahí aunque borres e instales la app."
                },
                onClick = { toggleExternal() },
                trailing = {
                    Switch(
                        checked = externalName != null,
                        onCheckedChange = { toggleExternal() },
                    )
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                icon = Icons.Default.Save,
                title = "Copia automática",
                subtitle = if (backupEnabled) {
                    "Activada: se guarda sola en la carpeta copias de la app"
                } else {
                    "Desactivada: solo se hacen copias cuando tú quieras"
                },
                onClick = {
                    backupEnabled = !backupEnabled
                    AutoBackup.setEnabled(context, backupEnabled)
                },
                trailing = {
                    Switch(
                        checked = backupEnabled,
                        onCheckedChange = {
                            backupEnabled = it
                            AutoBackup.setEnabled(context, it)
                        },
                    )
                },
            )
            if (backupEnabled) {
                Text(
                    text = "Frecuencia",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                )
                PillSelector(
                    options = AutoBackup.INTERVAL_OPTIONS.map { it.second },
                    selectedIndex = AutoBackup.INTERVAL_OPTIONS
                        .indexOfFirst { it.first == backupInterval }
                        .coerceAtLeast(0),
                    onSelect = {
                        backupInterval = AutoBackup.INTERVAL_OPTIONS[it].first
                        AutoBackup.setIntervalDays(context, backupInterval)
                    },
                )
                Text(
                    text = "Copias que se guardan",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
                PillSelector(
                    options = AutoBackup.KEEP_OPTIONS.map { "Últimas $it" },
                    selectedIndex = AutoBackup.KEEP_OPTIONS.indexOf(backupKeep).coerceAtLeast(0),
                    onSelect = {
                        backupKeep = AutoBackup.KEEP_OPTIONS[it]
                        AutoBackup.setKeepCount(context, backupKeep)
                    },
                )
                val next = AutoBackup.nextBackupDate(context)
                Text(
                    text = "Última: " +
                        (lastBackup?.let { "${it.dayOfMonth}/${it.monthValue}/${it.year}" } ?: "ninguna todavía") +
                        (next?.let { " · Próxima: ${it.dayOfMonth}/${it.monthValue}/${it.year}" } ?: ""),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 2.dp),
            )
            BackupRow(
                icon = Icons.Default.Save,
                title = "Hacer copia ahora",
                subtitle = lastBackup?.let {
                    "Última: ${it.dayOfMonth}/${it.monthValue}/${it.year} · se guarda en la carpeta copias de la app"
                } ?: "Se guarda en la carpeta copias de la app",
                onClick = {
                    val ok = AutoBackup.runNow(context)
                    if (ok) lastBackup = AutoBackup.lastBackupDate(context)
                    Toast.makeText(
                        context,
                        if (ok) "Copia guardada en la carpeta copias de la app" else "No se pudo guardar la copia",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                icon = Icons.Default.Restore,
                title = "Restaurar copia guardada",
                subtitle = "Elige una de las copias automáticas y vuelve a esos datos",
                onClick = { showBackups = true },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                icon = Icons.Default.Restore,
                title = "Borrar todos los datos",
                subtitle = "Deja la app como el primer día",
                danger = true,
                onClick = { confirmReset = true },
            )
        }

        // Importación / Exportación
        SettingsSection(
            title = "Importación / Exportación",
            subtitle = "Copia JSON y movimientos CSV",
            icon = Icons.Default.ImportExport,
            expanded = openSection == "importexport",
            onToggle = { openSection = if (openSection == "importexport") null else "importexport" },
        ) {
            BackupRow(
                icon = Icons.Default.FileDownload,
                title = "Exportar copia (.json)",
                subtitle = "Incluye gastos, cuentas, presupuestos y cartera",
                onClick = { AppLock.hold = true; exportJsonLauncher.launch("mis_finanzas_${LocalDate.now()}.json") },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                icon = Icons.Default.FileUpload,
                title = "Importar copia (.json)",
                subtitle = "Sustituye los datos actuales por los de la copia",
                onClick = { AppLock.hold = true; importJsonLauncher.launch(arrayOf("*/*")) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                icon = Icons.Default.FileDownload,
                title = "Exportar movimientos (.csv)",
                subtitle = "Para abrir en Excel",
                onClick = { AppLock.hold = true; exportCsvLauncher.launch("movimientos_${LocalDate.now()}.csv") },
            )
        }

        // Actualizaciones
        SettingsSection(
            title = "Actualizaciones",
            subtitle = "Versión 1.8.8 · buscar actualizaciones",
            icon = Icons.Default.SystemUpdate,
            expanded = openSection == "actualizaciones",
            onToggle = { openSection = if (openSection == "actualizaciones") null else "actualizaciones" },
        ) {
            Text(
                text = "Comprueba si hay una versión nueva en GitHub.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            BackupRow(
                icon = Icons.Default.Search,
                title = "Buscar al abrir la app",
                subtitle = if (AppSettings.autoCheckUpdates) {
                    "Sí: comprueba si hay versión nueva al abrir la app"
                } else {
                    "No: solo al pulsar «Buscar actualizaciones»"
                },
                onClick = { AppSettings.setAutoCheckUpdatesEnabled(!AppSettings.autoCheckUpdates) },
                trailing = {
                    Switch(
                        checked = AppSettings.autoCheckUpdates,
                        onCheckedChange = { AppSettings.setAutoCheckUpdatesEnabled(it) },
                    )
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BackupRow(
                icon = Icons.Default.Search,
                title = if (checking) "Comprobando..." else "Buscar actualizaciones",
                subtitle = "Compara la versión instalada con la última del repo",
                onClick = {
                    if (checking || downloading) return@BackupRow
                    scope.launch {
                        checking = true
                        updateStatus = null
                        pendingUpdate = null
                        val result = UpdateChecker.check(context, "")
                        checking = false
                        result.onSuccess { info ->
                            if (info == null) updateStatus = "Ya tienes la última versión."
                            else {
                                pendingUpdate = info
                                updateStatus = "Nueva versión disponible: ${info.versionName}"
                            }
                        }.onFailure { e ->
                            updateStatus = "Error: ${e.message ?: "desconocido"}"
                        }
                    }
                },
            )
            if (checking) {
                Spacer(Modifier.size(8.dp))
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
            if (updateStatus != null) {
                Text(
                    text = updateStatus!!,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            pendingUpdate?.let { info ->
                Spacer(Modifier.size(8.dp))
                Text(
                    text = info.changelog.take(400),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(8.dp))
                TextButton(onClick = {
                    if (downloading) return@TextButton
                    scope.launch {
                        downloading = true
                        progress = 0
                        val file = UpdateChecker.download(
                            context = context,
                            url = info.downloadUrl,
                            token = "",
                            onProgress = { progress = it },
                        )
                        downloading = false
                        if (file != null) {
                            try {
                                if (UpdateChecker.canInstall(context)) {
                                    UpdateChecker.install(context, file)
                                } else {
                                    UpdateChecker.openInstallSettings(context)
                                    updateStatus = "Permite instalar apps desde esta app y vuelve a intentarlo."
                                }
                            } catch (e: Exception) {
                                updateStatus = "Error al instalar: ${e.message ?: "desconocido"}"
                            }
                        } else {
                            updateStatus = "No se pudo descargar la actualización."
                        }
                    }
                }) {
                    Text(
                        text = if (downloading) "Descargando... $progress%" else "Descargar e instalar",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        SurfaceCard {
            Text("Acerca de", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(4.dp))
            Text(
                text = "Mis Finanzas 1.8.8 · Funciona sin conexión y sin cuentas. Ningún dato sale del teléfono.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (categoryDialog) {
        CategoryDialog(existing = editingCategory, onDismiss = { categoryDialog = false })
    }
    if (budgetDialog) {
        BudgetDialog(existing = editingBudget, onDismiss = { budgetDialog = false })
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "Borrar todos los datos",
            text = "Se borrarán todos los movimientos, cuentas, presupuestos y la cartera. No se puede deshacer.",
            confirmLabel = "Borrar todo",
            onConfirm = {
                confirmReset = false
                Repo.reset()
                Toast.makeText(context, "Datos borrados", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { confirmReset = false },
        )
    }
    pinDialog?.let { mode ->
        PinDialog(mode = mode, onDismiss = { pinDialog = null })
    }
    if (showBackups) {
        val backups = AutoBackup.listBackups(context)
        AlertDialog(
            onDismissRequest = { showBackups = false },
            title = {
                Text("Copias guardadas", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (backups.isEmpty()) {
                        Text(
                            text = "No hay copias guardadas todavía.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        backups.forEach { file ->
                            val date = file.name
                                .removePrefix("mis_finanzas_")
                                .removeSuffix(".json")
                            BackupRow(
                                icon = Icons.Default.Restore,
                                title = date,
                                subtitle = "${(file.length() + 1023) / 1024} KB",
                                onClick = {
                                    showBackups = false
                                    pendingRestore = file
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = AutoBackup.runNow(context)
                    if (ok) lastBackup = AutoBackup.lastBackupDate(context)
                    showBackups = false
                    Toast.makeText(
                        context,
                        if (ok) "Copia guardada" else "No se pudo guardar la copia",
                        Toast.LENGTH_SHORT,
                    ).show()
                }) {
                    Text("Hacer copia ahora", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackups = false }) { Text("Cerrar") }
            },
        )
    }
    pendingRestore?.let { file ->
        val date = file.name.removePrefix("mis_finanzas_").removeSuffix(".json")
        ConfirmDialog(
            title = "Restaurar copia",
            text = "Se sustituirán los datos actuales por los de la copia del $date. No se puede deshacer.",
            confirmLabel = "Restaurar",
            onConfirm = {
                val ok = AutoBackup.restore(context, file)
                pendingRestore = null
                if (ok) lastBackup = AutoBackup.lastBackupDate(context)
                Toast.makeText(
                    context,
                    if (ok) "Copia restaurada" else "No se pudo restaurar la copia",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onDismiss = { pendingRestore = null },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SurfaceCard(padding = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Cerrar" else "Abrir",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        if (expanded) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        }
    }
}

private enum class PinDialogMode { CREATE, CHANGE, REMOVE }

@Composable
private fun PinDialog(mode: PinDialogMode, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun digits(value: String) = value.filter { it.isDigit() }.take(6)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (mode) {
                    PinDialogMode.CREATE -> "Activar bloqueo con PIN"
                    PinDialogMode.CHANGE -> "Cambiar PIN"
                    PinDialogMode.REMOVE -> "Quitar bloqueo"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode == PinDialogMode.CHANGE || mode == PinDialogMode.REMOVE) {
                    PinField("PIN actual", current) { current = digits(it); error = null }
                }
                if (mode != PinDialogMode.REMOVE) {
                    PinField("Nuevo PIN (4 a 6 dígitos)", newPin) { newPin = digits(it); error = null }
                    PinField("Repite el nuevo PIN", repeat) { repeat = digits(it); error = null }
                }
                if (error != null) {
                    Text(error!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (mode != PinDialogMode.CREATE && !AppSettings.checkPin(current)) {
                    error = "El PIN actual no es correcto."
                } else if (mode == PinDialogMode.REMOVE) {
                    AppSettings.clearPin()
                    Toast.makeText(context, "Bloqueo desactivado", Toast.LENGTH_SHORT).show()
                    onDismiss()
                } else if (newPin.length !in 4..6) {
                    error = "El PIN debe tener entre 4 y 6 dígitos."
                } else if (newPin != repeat) {
                    error = "Los dos PIN no coinciden."
                } else {
                    AppSettings.setPin(newPin)
                    AppLock.unlocked = true
                    Toast.makeText(
                        context,
                        if (mode == PinDialogMode.CREATE) "Bloqueo activado" else "PIN cambiado",
                        Toast.LENGTH_SHORT,
                    ).show()
                    onDismiss()
                }
            }) {
                Text(
                    text = if (mode == PinDialogMode.REMOVE) "Quitar" else "Guardar",
                    fontWeight = FontWeight.SemiBold,
                    color = if (mode == PinDialogMode.REMOVE) ExpenseRed else Color.Unspecified,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun PinField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BackupRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (danger) ExpenseRed else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (danger) ExpenseRed else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun CategoryDialog(existing: Category?, onDismiss: () -> Unit) {
    val data = Repo.data
    var type by remember { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "other") }
    var color by remember { mutableStateOf(existing?.color ?: CategoryPalette.first()) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    val inUse = existing != null && (
        data.transactions.any { it.categoryId == existing.id } ||
            data.budgets.any { it.categoryId == existing.id }
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Nueva categoría" else "Editar categoría",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (existing == null) {
                    PillSelector(
                        options = listOf("Gasto", "Ingreso"),
                        selectedIndex = if (type == TxType.EXPENSE) 0 else 1,
                        onSelect = { type = if (it == 0) TxType.EXPENSE else TxType.INCOME },
                    )
                } else {
                    Text(
                        text = "Tipo: ${typeLabel(existing.type)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("Icono", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { showPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                categoryIcon(emoji),
                                contentDescription = "Elegir icono",
                                tint = Color(color),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Color", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryPalette.forEach { option ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(option))
                                .clickable { color = option },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (color == option) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Color seleccionado",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                if (existing != null && inUse) {
                    Text(
                        text = "En uso: no se puede eliminar. Puedes cambiar el nombre, el icono o el color.",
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
                if (name.isBlank()) {
                    error = "Escribe un nombre."
                } else {
                    Repo.upsertCategory(
                        Category(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            type = existing?.type ?: type,
                            emoji = emoji.ifBlank { "other" },
                            color = color,
                        )
                    )
                    onDismiss()
                }
            }) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (existing != null && !inUse) {
                    TextButton(onClick = {
                        Repo.deleteCategory(existing.id)
                        onDismiss()
                    }) {
                        Text("Eliminar", color = ExpenseRed)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )

    if (showPicker) {
        IconPickerDialog(
            current = emoji,
            tint = Color(color),
            onSelect = { emoji = it; showPicker = false },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun IconPickerDialog(
    current: String,
    tint: Color,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Elige un icono", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CATEGORY_ICON_KEYS.chunked(6).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { key ->
                            val selected = key == current
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable { onSelect(key) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    categoryIcon(key),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

private data class BudgetTarget(
    val categoryId: Long?,
    val label: String,
    val icon: ImageVector,
)

@Composable
private fun BudgetDialog(existing: Budget?, onDismiss: () -> Unit) {
    val data = Repo.data
    val targets = listOf(BudgetTarget(null, "Total (todos los gastos)", Icons.Default.Savings)) +
        data.categories
            .filter { it.type == TxType.EXPENSE && !it.hidden }
            .sortedBy { it.name.lowercase() }
            .map { BudgetTarget(it.id, it.name, categoryIcon(it.emoji)) }

    var targetId by remember { mutableStateOf(existing?.categoryId) }
    var amount by remember { mutableStateOf(existing?.amount?.let { fmtInput(it) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedTarget = targets.firstOrNull { it.categoryId == targetId } ?: targets.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Nuevo presupuesto" else "Editar presupuesto",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField(
                    label = "Categoría",
                    items = targets,
                    selected = selectedTarget,
                    itemLabel = { it.label },
                    itemIcon = { it.icon },
                    onSelect = { targetId = it.categoryId },
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    label = { Text("Importe mensual (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                val value = parseNum(amount)
                if (value == null || value <= 0.0) {
                    error = "Escribe un importe mayor que 0."
                } else {
                    Repo.upsertBudget(
                        Budget(
                            id = existing?.id ?: 0L,
                            categoryId = selectedTarget.categoryId,
                            amount = value,
                        )
                    )
                    onDismiss()
                }
            }) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = {
                        Repo.deleteBudget(existing.id)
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
