package com.mario.misfinanzas.data

import android.content.Context
import java.io.File
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId

// Copia de seguridad automática: cada X días guarda el JSON en la carpeta de
// la app (Android/data/com.mario.misfinanzas/files/copias).
// El usuario puede activar o desactivar la copia automática, elegir cada
// cuántos días se hace y cuántas copias se guardan.
object AutoBackup {
    private const val PREFS = "misfinanzas_backup"
    private const val KEY_LAST = "last_backup_ms"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_INTERVAL = "interval_days"
    private const val KEY_KEEP = "keep"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    val INTERVAL_OPTIONS = listOf(
        1 to "Diaria",
        3 to "Cada 3 días",
        7 to "Semanal",
        14 to "Cada 2 semanas",
        30 to "Mensual",
    )
    val KEEP_OPTIONS = listOf(3, 5, 8, 12)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun syncExternal(context: Context) {
        if (AppSettings.isReady) ExternalBackup.syncNow(context)
    }

    fun dir(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "copias")

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        syncExternal(context)
    }

    fun intervalDays(context: Context): Int =
        prefs(context).getInt(KEY_INTERVAL, 7).coerceAtLeast(1)

    fun setIntervalDays(context: Context, days: Int) {
        prefs(context).edit().putInt(KEY_INTERVAL, days.coerceAtLeast(1)).apply()
        syncExternal(context)
    }

    fun keepCount(context: Context): Int =
        prefs(context).getInt(KEY_KEEP, 8).coerceAtLeast(1)

    fun setKeepCount(context: Context, count: Int) {
        prefs(context).edit().putInt(KEY_KEEP, count.coerceAtLeast(1)).apply()
        syncExternal(context)
    }

    fun lastBackupMillis(context: Context): Long? {
        val ms = prefs(context).getLong(KEY_LAST, 0L)
        return if (ms > 0L) ms else null
    }

    fun lastBackupDate(context: Context): LocalDate? {
        val ms = prefs(context).getLong(KEY_LAST, 0L)
        if (ms <= 0L) return null
        return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    /** Fecha en la que toca la siguiente copia automática, si está activada. */
    fun nextBackupDate(context: Context): LocalDate? {
        if (!isEnabled(context)) return null
        val last = lastBackupDate(context) ?: return LocalDate.now()
        return last.plusDays(intervalDays(context).toLong())
    }

    fun runIfNeeded(context: Context) {
        if (!isEnabled(context)) return
        val last = prefs(context).getLong(KEY_LAST, 0L)
        val now = System.currentTimeMillis()
        if (last > 0L && now - last < intervalDays(context) * DAY_MS) return
        runNow(context)
    }

    fun runNow(context: Context): Boolean {
        return runCatching {
            val folder = dir(context)
            if (!folder.exists()) folder.mkdirs()
            val name = "mis_finanzas_" + LocalDate.now() + ".json"
            File(folder, name).writeText(Repo.exportJson(), Charsets.UTF_8)
            val copies = listBackups(context)
            copies.drop(keepCount(context)).forEach { it.delete() }
            prefs(context).edit().putLong(KEY_LAST, System.currentTimeMillis()).apply()
            true
        }.getOrDefault(false)
    }

    /** Copias guardadas en la carpeta de la app, de la más nueva a la más vieja. */
    fun listBackups(context: Context): List<File> =
        dir(context).listFiles { f ->
            f.isFile && f.name.startsWith("mis_finanzas_") && f.name.endsWith(".json")
        }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun restore(context: Context, file: File): Boolean {
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return false
        return Repo.importJson(text)
    }

    /** Restaura los ajustes de copia de una copia de seguridad. */
    fun applyBackup(context: Context, enabled: Boolean, intervalDays: Int, keep: Int, lastMs: Long) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_INTERVAL, intervalDays.coerceIn(1, 365))
            .putInt(KEY_KEEP, keep.coerceIn(1, 100))
            .putLong(KEY_LAST, if (lastMs > 0L) lastMs else 0L)
            .apply()
    }
}
