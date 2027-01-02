package com.mario.misfinanzas.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONObject

// Guarda una copia de los datos y de los ajustes en una carpeta elegida por el
// usuario, fuera de la app (por ejemplo Documentos). Esa copia sigue ahí si se
// borra la app: al instalarla de nuevo se elige la misma carpeta y los datos y
// los ajustes vuelven (PIN, huella, tema, color y ajustes de copia).
object ExternalBackup {
    private const val PREFS = "misfinanzas_external"
    private const val KEY_URI = "tree_uri"
    private const val KEY_NAME = "tree_name"
    private const val KEY_ASKED = "asked_restore"
    const val FILE_NAME = "mis_finanzas.json"

    enum class LinkResult { RESTORED, LINKED, FAILED }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun flags() =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    fun folderUri(context: Context): Uri? =
        prefs(context).getString(KEY_URI, null)?.let { runCatching { Uri.parse(it) }.getOrNull() }

    fun folderName(context: Context): String? =
        prefs(context).getString(KEY_NAME, null)

    fun isEnabled(context: Context): Boolean = folderUri(context) != null

    private fun dataIsEmpty(): Boolean {
        val d = Repo.data
        return d.accounts.isEmpty() && d.transactions.isEmpty() && d.budgets.isEmpty() &&
            d.assets.isEmpty() && d.recurrings.isEmpty()
    }

    /** En una instalacion nueva con datos vacios, conviene ofrecer recuperar. */
    fun shouldAskRestore(context: Context): Boolean =
        dataIsEmpty() && !isEnabled(context) && !prefs(context).getBoolean(KEY_ASKED, false)

    fun dismissAsk(context: Context) {
        prefs(context).edit().putBoolean(KEY_ASKED, true).apply()
    }

    private fun treeDoc(tree: Uri): Uri =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    private fun displayName(context: Context, tree: Uri): String? = runCatching {
        context.contentResolver.query(
            treeDoc(tree),
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    private fun findFile(context: Context, tree: Uri): Uri? {
        val resolver = context.contentResolver
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(
            tree, DocumentsContract.getTreeDocumentId(tree)
        )
        runCatching {
            resolver.query(
                children,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                ),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    if (c.getString(1) == FILE_NAME) {
                        return DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
                    }
                }
            }
        }
        return null
    }

    /** Guarda el texto en la carpeta elegida (la primera vez crea el archivo). */
    fun sync(context: Context, text: String): Boolean {
        val tree = folderUri(context) ?: return false
        return runCatching<Boolean> {
            val resolver = context.contentResolver
            val doc = findFile(context, tree) ?: DocumentsContract.createDocument(
                resolver, treeDoc(tree), "application/json", FILE_NAME
            ) ?: return@runCatching false
            val out = resolver.openOutputStream(doc, "wt") ?: return@runCatching false
            out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            true
        }.getOrDefault(false)
    }

    /** Guarda los datos actuales junto con los ajustes en la carpeta elegida. */
    fun syncNow(context: Context): Boolean {
        if (!isEnabled(context)) return false
        val root = runCatching { JSONObject(Repo.exportJson()) }.getOrNull() ?: return false
        if (AppSettings.isReady) root.put("settings", SettingsBackup.export(context))
        return sync(context, root.toString(2))
    }

    /** Conecta una carpeta. Si los datos estan vacios y ya hay copia, la importa. */
    fun setFolder(context: Context, tree: Uri): LinkResult = runCatching {
        context.contentResolver.takePersistableUriPermission(tree, flags())
        val old = folderUri(context)
        if (old != null && old != tree) {
            runCatching { context.contentResolver.releasePersistableUriPermission(old, flags()) }
        }
        prefs(context).edit()
            .putString(KEY_URI, tree.toString())
            .putString(KEY_NAME, displayName(context, tree) ?: "carpeta elegida")
            .apply()
        val existing = findFile(context, tree)
        val restored = if (existing != null && dataIsEmpty()) {
            val text = runCatching {
                context.contentResolver.openInputStream(existing)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (text != null && Repo.importJson(text)) {
                val root = runCatching { JSONObject(text) }.getOrNull()
                root?.optJSONObject("settings")?.let { SettingsBackup.apply(context, it) }
                true
            } else {
                false
            }
        } else {
            false
        }
        syncNow(context)
        if (restored) LinkResult.RESTORED else LinkResult.LINKED
    }.getOrDefault(LinkResult.FAILED)

    fun clearFolder(context: Context) {
        val old = folderUri(context)
        if (old != null) {
            runCatching { context.contentResolver.releasePersistableUriPermission(old, flags()) }
        }
        prefs(context).edit().remove(KEY_URI).remove(KEY_NAME).apply()
    }
}
