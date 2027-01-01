package com.mario.misfinanzas.data

import android.content.Context
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Copia de seguridad automática: una vez cada 7 días guarda el JSON en la
// carpeta de la app (Android/data/com.mario.misfinanzas/files/copias).
object AutoBackup {
    private const val PREFS = "misfinanzas_backup"
    private const val KEY_LAST = "last_backup_ms"
    private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
    private const val KEEP = 8

    fun dir(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "copias")

    fun lastBackupDate(context: Context): LocalDate? {
        val ms = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST, 0L)
        if (ms <= 0L) return null
        return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    fun runIfNeeded(context: Context) {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST, 0L)
        val now = System.currentTimeMillis()
        if (last > 0L && now - last < WEEK_MS) return
        runNow(context)
    }

    fun runNow(context: Context): Boolean {
        return runCatching {
            val folder = dir(context)
            if (!folder.exists()) folder.mkdirs()
            val name = "mis_finanzas_" + LocalDate.now() + ".json"
            File(folder, name).writeText(Repo.exportJson(), Charsets.UTF_8)
            val copies = folder.listFiles { f -> f.isFile && f.name.startsWith("mis_finanzas_") && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() } ?: emptyList()
            copies.drop(KEEP).forEach { it.delete() }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST, System.currentTimeMillis())
                .apply()
            true
        }.getOrDefault(false)
    }
}
