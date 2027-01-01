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

/** Estado del bloqueo en memoria: se pierde al cerrar el proceso. */
object AppLock {
    var unlocked by mutableStateOf(false)

    /** Mientras es true no se bloquea al pasar a segundo plano (selectores de archivo, huella). */
    var hold: Boolean = false
}

object AppSettings {
    private lateinit var prefs: SharedPreferences

    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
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
        prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name) ?: "")
        }.getOrDefault(ThemeMode.SYSTEM)
        pinRecord = prefs.getString("pin", "") ?: ""
        pinLength = prefs.getInt("pinLength", 4).coerceIn(4, 6)
        biometric = prefs.getBoolean("biometric", false) && pinRecord.isNotEmpty()
        autoCheckUpdates = prefs.getBoolean("autoCheckUpdates", true)
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme", mode.name).apply()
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
    }

    fun setBiometricEnabled(enabled: Boolean) {
        if (enabled && !hasPin) return
        biometric = enabled
        prefs.edit().putBoolean("biometric", enabled).apply()
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        autoCheckUpdates = enabled
        prefs.edit().putBoolean("autoCheckUpdates", enabled).apply()
    }
}
