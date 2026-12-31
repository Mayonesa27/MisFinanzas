package com.mario.misfinanzas.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {
    const val OWNER = "Mayonesa27"
    const val REPO = "MisFinanzas"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"

    data class UpdateInfo(
        val tagName: String,
        val versionName: String,
        val changelog: String,
        val downloadUrl: String,
    )

    fun currentVersionName(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" }
            .getOrDefault("")

    suspend fun check(context: Context, token: String): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(API).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            if (token.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            val code = conn.responseCode
            if (code == 404) return@runCatching null
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val body = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(body)
            val tag = json.optString("tag_name")
            val notes = json.optString("body", "")
            val assets = json.optJSONArray("assets") ?: JSONArray()
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                    // Use the API asset URL: browser_download_url does not work for private repos.
                    apkUrl = a.optString("url").ifBlank { a.optString("browser_download_url") }
                    break
                }
            }
            if (apkUrl.isNullOrBlank()) return@runCatching null
            val info = UpdateInfo(tag, tag.trim().trimStart('v', 'V'), notes, apkUrl)
            if (isNewer(tag, currentVersionName(context))) info else null
        }
    }

    suspend fun download(
        context: Context,
        url: String,
        token: String,
        onProgress: (Int) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val file = File(dir, "MisFinanzas-update.apk")
            var currentUrl = url
            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 5) {
                conn?.disconnect()
                val c = URL(currentUrl).openConnection() as HttpURLConnection
                c.instanceFollowRedirects = false
                c.requestMethod = "GET"
                c.setRequestProperty("Accept", "application/octet-stream")
                // Only send the token to the GitHub API; the redirect target is a signed URL.
                if (token.isNotBlank() && currentUrl.contains("api.github.com")) {
                    c.setRequestProperty("Authorization", "Bearer $token")
                }
                c.connectTimeout = 30000
                c.readTimeout = 60000
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                    c.disconnect()
                    if (loc.isNullOrBlank()) return@runCatching null
                    currentUrl = loc
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    c.disconnect()
                    return@runCatching null
                }
                val total = c.contentLength
                c.inputStream.use { input ->
                    FileOutputStream(file).use { out ->
                        val buf = ByteArray(8192)
                        var read = 0
                        var n: Int
                        while (true) {
                            n = input.read(buf)
                            if (n == -1) break
                            out.write(buf, 0, n)
                            read += n
                            if (total > 0) withContext(Dispatchers.Main) { onProgress((read * 100) / total) }
                        }
                    }
                }
                c.disconnect()
                return@runCatching file
            }
            conn?.disconnect()
            null
        }.getOrNull() ?: run { null }
    }

    fun canInstall(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            context.packageManager.canRequestPackageInstalls()
        else true

    fun openInstallSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun install(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    private fun isNewer(remoteTag: String, current: String): Boolean {
        val r = remoteTag.trim().trimStart('v', 'V').split('.').map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val c = current.trim().split('.').map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val n = maxOf(r.size, c.size)
        for (i in 0 until n) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }
}