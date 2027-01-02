package com.mario.misfinanzas.data

import android.content.Context
import org.json.JSONObject

// Ajustes que viajan en la copia de fuera de la app (mis_finanzas.json):
// tema, color de la app, PIN, huella, búsqueda de actualizaciones y ajustes
// de la copia automática. Así, al reinstalar y recuperar la carpeta, todo
// queda como estaba.
object SettingsBackup {
    fun export(context: Context): JSONObject {
        val o = JSONObject()
        if (!AppSettings.isReady) return o
        o.put("theme", AppSettings.themeMode.name)
        o.put("appColor", AppSettings.appAccent.name)
        o.put("pin", AppSettings.exportPin())
        o.put("pinLength", AppSettings.pinLength)
        o.put("biometric", AppSettings.biometric)
        o.put("autoCheckUpdates", AppSettings.autoCheckUpdates)
        o.put("backupEnabled", AutoBackup.isEnabled(context))
        o.put("backupIntervalDays", AutoBackup.intervalDays(context))
        o.put("backupKeep", AutoBackup.keepCount(context))
        AutoBackup.lastBackupMillis(context)?.let { o.put("backupLastMs", it) }
        return o
    }

    fun apply(context: Context, o: JSONObject) {
        AppSettings.applyBackup(
            theme = o.optString("theme", ""),
            appColor = o.optString("appColor", ""),
            pin = o.optString("pin", ""),
            pinLengthValue = o.optInt("pinLength", 4),
            biometricValue = o.optBoolean("biometric", false),
            autoCheck = o.optBoolean("autoCheckUpdates", true),
        )
        AutoBackup.applyBackup(
            context = context,
            enabled = o.optBoolean("backupEnabled", true),
            intervalDays = o.optInt("backupIntervalDays", 7),
            keep = o.optInt("backupKeep", 8),
            lastMs = o.optLong("backupLastMs", 0L),
        )
    }
}
