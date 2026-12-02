package com.example.defterdar.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.defterdar.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val tag: String = "",
    val versionName: String = "",
    val versionCode: Int = 0,
    val releaseNotes: String = "",
    val apkName: String = "",
    val apkSize: Long = 0L,
    val hasApk: Boolean = false,
    val publishedAt: String = "",
    val downloadPath: String = ""
)

object UpdateManager {
    private const val PREFS_NAME = "defterdar_prefs"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version_code"

    fun isUpdateAvailable(info: AppReleaseInfo): Boolean {
        return info.versionCode > BuildConfig.VERSION_CODE && info.hasApk && info.downloadPath.isNotBlank()
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
        else "${bytes / 1024} KB"
    }

    fun getLastNotifiedVersion(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LAST_NOTIFIED_VERSION, 0)
    }

    fun markVersionNotified(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_NOTIFIED_VERSION, versionCode)
            .apply()
    }

    suspend fun fetchLatestRelease(baseUrl: String, force: Boolean = false): Result<AppReleaseInfo> =
        withContext(Dispatchers.IO) {
            try {
                val cleanBase = baseUrl.trim().trimEnd('/')
                val url = URL("$cleanBase/api/app/latest-release${if (force) "?force=true" else ""}")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } } ?: ""
                conn.disconnect()

                if (code !in 200..299) {
                    val detail = try { JSONObject(text).optString("detail") } catch (_: Exception) { "" }
                    return@withContext Result.failure(Exception(detail.ifBlank { "Sürüm kontrolü başarısız (HTTP $code)" }))
                }

                val obj = JSONObject(text)
                val info = AppReleaseInfo(
                    tag = obj.optString("tag"),
                    versionName = obj.optString("version_name"),
                    versionCode = obj.optInt("version_code", 0),
                    releaseNotes = obj.optString("release_notes"),
                    apkName = obj.optString("apk_name"),
                    apkSize = obj.optLong("apk_size", 0L),
                    hasApk = obj.optBoolean("has_apk", false),
                    publishedAt = obj.optString("published_at"),
                    downloadPath = obj.optString("download_path")
                )
                Result.success(info)
            } catch (e: Exception) {
                Result.failure(Exception("Güncelleme sunucusuna ulaşılamadı: ${e.message ?: "Ağ hatası"}"))
            }
        }

    suspend fun downloadApk(
        context: Context,
        baseUrl: String,
        release: AppReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val path = release.downloadPath.ifBlank { "/api/app/download-apk/${release.tag}" }
            val url = URL("$cleanBase$path")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 60_000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(Exception("APK indirilemedi (HTTP $code)"))
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSize
            val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
            // Eski indirilmiş APK'ları temizle
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeName = release.apkName.ifBlank { "defterdar-${release.tag}.apk" }
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            val outFile = File(updatesDir, safeName)

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(32 * 1024)
                    var downloaded = 0L
                    var read: Int
                    var lastReport = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L && (downloaded - lastReport >= 64 * 1024 || downloaded >= totalBytes)) {
                            lastReport = downloaded
                            val p = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            onProgress(p)
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            // İndirilen dosyanın geçerli bir APK (ZIP) olduğunu doğrula
            val header = ByteArray(4)
            val headerLen = outFile.inputStream().use { it.read(header) }
            val isZip = headerLen == 4 &&
                header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() && header[3] == 0x04.toByte()
            if (!isZip || outFile.length() < 50_000L) {
                runCatching { outFile.delete() }
                return@withContext Result.failure(Exception("İndirilen APK dosyası geçersiz veya eksik. Sunucuda GitHub erişimini kontrol edin."))
            }

            onProgress(1f)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(Exception("APK indirme hatası: ${e.message ?: "Bilinmeyen hata"}"))
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
        }
        context.startActivity(intent)
    }
}
