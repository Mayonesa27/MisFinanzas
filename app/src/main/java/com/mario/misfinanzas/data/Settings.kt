package com.mario.misfinanzas.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
}

/** Colores de acento de la app (4 opciones). */
enum class AppAccent(
    val label: String,
    val lightPrimary: Long,
    val lightOnPrimary: Long,
    val lightContainer: Long,
    val lightOnContainer: Long,
    val darkPrimary: Long,
    val darkOnPrimary: Long,
    val darkContainer: Long,
    val darkOnContainer: Long,
) {
    TEAL("Verde", 0xFF0F766E, 0xFFFFFFFF, 0xFFCCFBF1, 0xFF134E4A, 0xFF2DD4BF, 0xFF003731, 0xFF115E59, 0xFFCCFBF1),
    BLUE("Azul", 0xFF2563EB, 0xFFFFFFFF, 0xFFDBEAFE, 0xFF1E3A8A, 0xFF93C5FD, 0xFF172554, 0xFF1E3A8A, 0xFFDBEAFE),
    VIOLET("Violeta", 0xFF7C3AED, 0xFFFFFFFF, 0xFFEDE9FE, 0xFF4C1D95, 0xFFC4B5FD, 0xFF2E1065, 0xFF5B21B6, 0xFFEDE9FE),
    ORANGE("Naranja", 0xFFEA580C, 0xFFFFFFFF, 0xFFFFEDD5, 0xFF7C2D12, 0xFFFDBA74, 0xFF431407, 0xFF9A3412, 0xFFFFEDD5),
}

/** Estado del bloqueo en memoria: se pierde al cerrar el proceso. */
object AppLock {
    var unlocked by mutableStateOf(false)

    /** Mientras es true no se bloquea al pasar a segundo plano (selectores de archivo, huella). */
    var hold: Boolean = false
}

object AppSettings {
    private lateinit var prefs: SharedPreferences
    private lateinit var appContext: Context

    val isReady: Boolean get() = ::prefs.isInitialized

    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set
    var appAccent by mutableStateOf(AppAccent.TEAL)
        private set
    var pinLength by mutableStateOf(4)
        private set
    var biometric by mutableStateOf(false)
        private set
    var autoCheckUpdates by mutableStateOf(true)
        private set

    private var pinRecord by mutableStateOf("")
    val hasPin: Boolean get() = pinRecord.isNotEmpty()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name) ?: "")
        }.getOrDefault(ThemeMode.SYSTEM)
        appAccent = runCatching {
            AppAccent.valueOf(prefs.getString("appAccent", AppAccent.TEAL.name) ?: "")
        }.getOrDefault(AppAccent.TEAL)
        pinRecord = prefs.getString("pin", "") ?: ""
        pinLength = prefs.getInt("pinLength", 4).coerceIn(4, 6)
        biometric = prefs.getBoolean("biometric", false) && pinRecord.isNotEmpty()
        autoCheckUpdates = prefs.getBoolean("autoCheckUpdates", true)
    }

    /** Copia los ajustes a la copia de fuera de la app cuando cambian. */
    private fun syncExternal() {
        if (isReady) ExternalBackup.syncNow(appContext)
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme", mode.name).apply()
        syncExternal()
    }

    fun setAccent(accent: AppAccent) {
        appAccent = accent
        prefs.edit().putString("appAccent", accent.name).apply()
        syncExternal()
    }

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = MessageDigest.getInstance("SHA-256")
            .apply {
                update(salt)
                update(pin.toByteArray(Charsets.UTF_8))
            }
            .digest()
        pinRecord = Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(hash, Base64.NO_WRAP)
        pinLength = pin.length
        prefs.edit()
            .putString("pin", pinRecord)
            .putInt("pinLength", pin.length)
            .apply()
        syncExternal()
    }

    fun checkPin(pin: String): Boolean {
        val parts = pinRecord.split(":")
        if (parts.size != 2) return false
        return runCatching {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val actual = MessageDigest.getInstance("SHA-256")
                .apply {
                    update(salt)
                    update(pin.toByteArray(Charsets.UTF_8))
                }
                .digest()
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    fun clearPin() {
        pinRecord = ""
        pinLength = 4
        biometric = false
        prefs.edit()
            .remove("pin")
            .remove("pinLength")
            .putBoolean("biometric", false)
            .apply()
        syncExternal()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        if (enabled && !hasPin) return
        biometric = enabled
        prefs.edit().putBoolean("biometric", enabled).apply()
        syncExternal()
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        autoCheckUpdates = enabled
        prefs.edit().putBoolean("autoCheckUpdates", enabled).apply()
        syncExternal()
    }

    /** PIN guardado (sal y hash, nunca el PIN en claro) para la copia de seguridad. */
    fun exportPin(): String = pinRecord

    /** Restaura los ajustes de una copia de seguridad. */
    fun applyBackup(
        theme: String?,
        appColor: String?,
        pin: String?,
        pinLengthValue: Int,
        biometricValue: Boolean,
        autoCheck: Boolean,
    ) {
        val newTheme = runCatching { ThemeMode.valueOf(theme ?: "") }.getOrDefault(themeMode)
        val newAccent = runCatching { AppAccent.valueOf(appColor ?: "") }.getOrDefault(appAccent)
        val validPin = pin != null && pin.split(":").size == 2 && runCatching {
            val parts = pin.split(":")
            Base64.decode(parts[0], Base64.NO_WRAP)
            Base64.decode(parts[1], Base64.NO_WRAP)
        }.isSuccess
        val newPin = if (validPin) pin!! else ""
        val newLength = if (newPin.isNotEmpty()) pinLengthValue.coerceIn(4, 6) else 4
        val newBio = biometricValue && newPin.isNotEmpty()
        themeMode = newTheme
        appAccent = newAccent
        pinRecord = newPin
        pinLength = newLength
        biometric = newBio
        autoCheckUpdates = autoCheck
        prefs.edit()
            .putString("theme", newTheme.name)
            .putString("appAccent", newAccent.name)
            .putString("pin", newPin)
            .putInt("pinLength", newLength)
            .putBoolean("biometric", newBio)
            .putBoolean("autoCheckUpdates", autoCheck)
            .apply()
        // La sesión actual sigue abierta; el PIN restaurado se pedirá en la próxima apertura.
        AppLock.unlocked = true
    }
}
