package com.financas.convx.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val htmlUrl: String
)

/**
 * Verificador e instalador de atualizações in-app via GitHub Releases (repositório público).
 */
object UpdateManager {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/halatalex22-beep/Financas-Az/releases/latest"

    /**
     * Consulta a última release no GitHub e retorna AppReleaseInfo se for mais nova que currentVersion.
     */
    suspend fun checkForUpdate(currentVersion: String): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "FinancasAz-Android")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                error("GitHub retornou HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").removePrefix("v").trim()
            if (tag.isBlank() || !isNewerVersion(tag, currentVersion)) {
                return@runCatching null
            }
            val htmlUrl = json.optString("html_url", "https://github.com/halatalex22-beep/Financas-Az/releases")
            val notes = json.optString("body", "").take(600)
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) return@runCatching null
            AppReleaseInfo(
                versionName = tag,
                downloadUrl = apkUrl,
                releaseNotes = notes,
                htmlUrl = htmlUrl
            )
        }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val r = remote.removePrefix("v").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val l = local.removePrefix("v").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val max = maxOf(r.size, l.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    /**
     * Baixa o APK via DownloadManager para a pasta privada do app e dispara o instalador via FileProvider.
     */
    suspend fun downloadAndInstall(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: error("Armazenamento indisponível")
            val fileName = "FinancasAz-${release.versionName}.apk"
            val targetFile = File(dir, fileName)
            if (targetFile.exists()) targetFile.delete()

            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(release.downloadUrl))
                .setTitle("Finanças Az v${release.versionName}")
                .setDescription("Baixando atualização...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadId = dm.enqueue(request)
            withContext(Dispatchers.Main) { onProgress("Baixando v${release.versionName}...") }

            var finished = false
            var attempts = 0
            while (!finished && attempts < 240) {
                delay(500)
                attempts++
                val cursor = dm.query(DownloadManager.Query().setFilterById(downloadId))
                cursor?.use {
                    if (it.moveToFirst()) {
                        val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val bytes = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        when (status) {
                            DownloadManager.STATUS_RUNNING -> {
                                if (total > 0) {
                                    val pct = ((bytes * 100L) / total).toInt().coerceIn(0, 100)
                                    withContext(Dispatchers.Main) { onProgress("Baixando v${release.versionName} ($pct%)...") }
                                }
                            }
                            DownloadManager.STATUS_SUCCESSFUL -> finished = true
                            DownloadManager.STATUS_FAILED -> error("Falha ao baixar o APK.")
                        }
                    }
                }
            }
            if (!finished || !targetFile.exists()) {
                error("Download não concluído a tempo.")
            }

            withContext(Dispatchers.Main) {
                onProgress("Abrindo instalador...")
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    targetFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
            }
        }
    }
}
