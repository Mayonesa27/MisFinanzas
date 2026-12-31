package com.mario.misfinanzas.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.misfinanzas.data.AppLock
import com.mario.misfinanzas.data.AppSettings
import kotlinx.coroutines.delay

fun biometricAvailable(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    val pm = context.packageManager
    val hasHardware = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (pm.hasSystemFeature(PackageManager.FEATURE_FACE) ||
                pm.hasSystemFeature(PackageManager.FEATURE_IRIS)))
    if (!hasHardware) return false
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return km.isDeviceSecure
}

fun showBiometricPrompt(activity: Activity, onSuccess: () -> Unit, onError: () -> Unit = {}) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onError()
        return
    }
    AppLock.hold = true
    fun release() {
        AppLock.hold = false
    }
    try {
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle("Mis Finanzas")
            .setSubtitle("Usa tu huella o rostro para entrar")
            .setNegativeButton("Usar PIN", activity.mainExecutor) { _, _ ->
                release()
                onError()
            }
            .build()
        prompt.authenticate(
            CancellationSignal(),
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    release()
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    release()
                    onError()
                }
            },
        )
    } catch (e: Exception) {
        release()
        onError()
    }
}

@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var prompted by remember { mutableStateOf(false) }
    val canBio = AppSettings.biometric && biometricAvailable(context)

    fun tryBiometric() {
        val act = activity ?: return
        if (!AppSettings.biometric || !biometricAvailable(context)) return
        showBiometricPrompt(act, onSuccess = { onUnlocked() })
    }

    fun onDigit(digit: String) {
        if (pin.length >= AppSettings.pinLength) return
        error = null
        val next = pin + digit
        pin = next
        if (next.length == AppSettings.pinLength) {
            if (AppSettings.checkPin(next)) {
                onUnlocked()
            } else {
                error = "PIN incorrecto. Inténtalo de nuevo."
                pin = ""
            }
        }
    }

    LaunchedEffect(Unit) {
        if (canBio && !prompted) {
            prompted = true
            delay(350)
            tryBiometric()
        }
    }

    BackHandler(enabled = true) { }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
                .padding(top = 32.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("Mis Finanzas", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = error ?: "Introduce tu PIN para entrar",
                fontSize = 13.sp,
                color = if (error != null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(AppSettings.pinLength) { index ->
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < pin.length) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9").chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        row.forEach { digit ->
                            PinKey(label = digit, onClick = { onDigit(digit) })
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canBio) {
                        PinKey(
                            icon = Icons.Default.Fingerprint,
                            contentDescription = "Usar huella",
                            onClick = { tryBiometric() },
                        )
                    } else {
                        Spacer(Modifier.size(66.dp))
                    }
                    PinKey(label = "0", onClick = { onDigit("0") })
                    PinKey(
                        icon = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Borrar",
                        onClick = {
                            pin = pin.dropLast(1)
                            error = null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PinKey(
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) {
            Text(label, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        } else if (icon != null) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
