package com.mario.misfinanzas.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mario.misfinanzas.data.AppLock
import com.mario.misfinanzas.data.AppSettings
import com.mario.misfinanzas.data.AutoBackup
import com.mario.misfinanzas.data.ExternalBackup
import com.mario.misfinanzas.data.Period
import com.mario.misfinanzas.data.PeriodType
import com.mario.misfinanzas.data.UpdateChecker
import com.mario.misfinanzas.data.Txn
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class Tab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Inicio", Icons.Default.Home),
    TX("Movim.", Icons.Default.List),
    STATS("Stats", Icons.Default.PieChart),
    ACCOUNTS("Cuentas", Icons.Default.AccountBalanceWallet),
    INV("Cartera", Icons.Default.ShowChart),
}

private sealed interface SubScreen {
    data object Settings : SubScreen
    data class AssetDetail(val assetId: Long) : SubScreen
    data object Interests : SubScreen
    data class Recurring(val editId: Long? = null, val fromSettings: Boolean = false) : SubScreen
}

@Composable
fun AppRoot() {
    var tabName by rememberSaveable { mutableStateOf(Tab.HOME.name) }
    val tab = Tab.valueOf(tabName)
    var periodTypeName by rememberSaveable { mutableStateOf(PeriodType.MONTH.name) }
    var periodAnchorStr by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val period = Period(PeriodType.valueOf(periodTypeName), LocalDate.parse(periodAnchorStr))
    val onPeriodChange: (Period) -> Unit = { p ->
        periodTypeName = p.type.name
        periodAnchorStr = p.anchor.toString()
    }
    var sub by remember { mutableStateOf<SubScreen?>(null) }
    var showTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<Txn?>(null) }
    val scope = rememberCoroutineScope()
    var pendingUpdate by remember { mutableStateOf<UpdateChecker.UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf(0) }

    val context = LocalContext.current
    var showRestorePrompt by remember { mutableStateOf(ExternalBackup.shouldAskRestore(context)) }
    val restoreFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        AppLock.hold = false
        showRestorePrompt = false
        if (uri != null) {
            val result = ExternalBackup.setFolder(context, uri)
            val msg = when (result) {
                ExternalBackup.LinkResult.RESTORED -> "Datos recuperados"
                ExternalBackup.LinkResult.LINKED -> "Carpeta lista para guardar los datos"
                ExternalBackup.LinkResult.FAILED -> "No se pudo usar la carpeta"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        } else {
            ExternalBackup.dismissAsk(context)
        }
    }
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = remember(activity) { activity as? androidx.lifecycle.LifecycleOwner }
    val locked = AppSettings.hasPin && !AppLock.unlocked

    LaunchedEffect(Unit) {
        AutoBackup.runIfNeeded(context)
    }

    LaunchedEffect(AppSettings.hasPin) {
        if (!AppSettings.hasPin) AppLock.unlocked = true
    }

    LaunchedEffect(Unit) {
        if (AppSettings.autoCheckUpdates) {
            UpdateChecker.check(context, "").getOrNull()?.let {
                pendingUpdate = it
                showUpdateDialog = true
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && AppSettings.hasPin) {
                if (activity?.isChangingConfigurations != true && !AppLock.hold) {
                    AppLock.unlocked = false
                }
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    if (locked) {
        LockScreen(onUnlocked = { AppLock.unlocked = true })
        return
    }

    BackHandler(enabled = sub != null || showTxDialog) {
        if (showTxDialog) {
            showTxDialog = false
            editingTx = null
        } else {
            sub = null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (sub == null && !showTxDialog) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = item == tab,
                            onClick = { tabName = item.name },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (sub == null && !showTxDialog && (tab == Tab.HOME || tab == Tab.TX)) {
                FloatingActionButton(
                    onClick = {
                        editingTx = null
                        showTxDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo movimiento")
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (showTxDialog) {
                TransactionEditorScreen(
                    existing = editingTx,
                    onDismiss = {
                        showTxDialog = false
                        editingTx = null
                    },
                )
            } else when (val currentSub = sub) {
                null -> when (tab) {
                    Tab.HOME -> HomeScreen(
                        period = period,
                        onPeriodChange = onPeriodChange,
                        onOpenSettings = { sub = SubScreen.Settings },
                        onAddTx = { editingTx = null; showTxDialog = true },
                        onEditTx = { editingTx = it; showTxDialog = true },
                        onSeeAll = { tabName = Tab.TX.name },
                        onOpenRecurring = { sub = SubScreen.Recurring() },
                        onEditRecurring = { id -> sub = SubScreen.Recurring(editId = id) },
                    )
                    Tab.TX -> TransactionsScreen(
                        period = period,
                        onPeriodChange = onPeriodChange,
                        onEditTx = { editingTx = it; showTxDialog = true },
                    )
                    Tab.STATS -> StatsScreen(
                        period = period,
                        onPeriodChange = onPeriodChange,
                    )
                    Tab.ACCOUNTS -> AccountsScreen(
                        onEditTx = { editingTx = it; showTxDialog = true },
                    )
                    Tab.INV -> InvestmentsScreen(
                        onOpenAsset = { sub = SubScreen.AssetDetail(it) },
                        onOpenInterests = { sub = SubScreen.Interests },
                    )
                }
                SubScreen.Settings -> SettingsScreen(
                    onBack = { sub = null },
                    onOpenRecurring = { sub = SubScreen.Recurring(fromSettings = true) },
                )
                is SubScreen.AssetDetail -> AssetDetailScreen(
                    assetId = currentSub.assetId,
                    onBack = { sub = null },
                )
                SubScreen.Interests -> InterestsScreen(onBack = { sub = null })
                is SubScreen.Recurring -> RecurringScreen(
                    onBack = { sub = if (currentSub.fromSettings) SubScreen.Settings else null },
                    editId = currentSub.editId,
                )
            }
        }
    }

    if (showRestorePrompt) {
        AlertDialog(
            onDismissRequest = {
                showRestorePrompt = false
                ExternalBackup.dismissAsk(context)
            },
            title = { Text("¿Recuperar tus datos?") },
            text = {
                Text(
                    "Si guardaste tus datos fuera de la app, elige la carpeta donde estaban y vuelven a aparecer, " +
                    "con tus ajustes (PIN, huella, tema, color y copias). " +
                    "Si es la primera vez, empieza de cero y activa «Guardar fuera de la app» en Ajustes."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppLock.hold = true
                    restoreFolderLauncher.launch(null)
                }) { Text("Elegir carpeta") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestorePrompt = false
                    ExternalBackup.dismissAsk(context)
                }) { Text("Empezar de cero") }
            },
        )
    }

    if (showUpdateDialog) {
        pendingUpdate?.let { info ->
            AlertDialog(
                onDismissRequest = { showUpdateDialog = false },
                title = { Text("Nueva versión disponible") },
                text = {
                    Column {
                        Text("Versión ${info.versionName}")
                        Spacer(Modifier.size(8.dp))
                        Text(info.changelog.take(500))
                        if (downloadingUpdate) {
                            Spacer(Modifier.size(8.dp))
                            Text("Descargando... $updateProgress%")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (downloadingUpdate) return@TextButton
                        scope.launch {
                            downloadingUpdate = true
                            updateProgress = 0
                            val file = UpdateChecker.download(
                                context = context,
                                url = info.downloadUrl,
                                token = "",
                                onProgress = { updateProgress = it },
                            )
                            downloadingUpdate = false
                            if (file != null) {
                                if (UpdateChecker.canInstall(context)) {
                                    UpdateChecker.install(context, file)
                                    showUpdateDialog = false
                                } else {
                                    UpdateChecker.openInstallSettings(context)
                                }
                            }
                        }
                    }) {
                        Text(if (downloadingUpdate) "Descargando..." else "Descargar e instalar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUpdateDialog = false }) { Text("Más tarde") }
                },
            )
        }
    }
}
