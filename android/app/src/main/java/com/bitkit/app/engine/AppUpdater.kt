package com.bitkit.app.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.bitkit.app.BuildConfig
import com.bitkit.app.data.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class AppUpdater(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://api.github.com/repos/HolyZephyros/BitKit/releases/latest").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "BitKit-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val root = json.parseToJsonElement(body).jsonObject
            val tag = root["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val htmlUrl = root["html_url"]?.jsonPrimitive?.content.orEmpty()
            val assets = root["assets"]?.jsonArray ?: emptyList()
            val apkUrl = assets.firstOrNull { asset ->
                val name = asset.jsonObject["name"]?.jsonPrimitive?.content.orEmpty().lowercase()
                name.endsWith(".apk")
            }?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.content

            val current = "v${BuildConfig.VERSION_NAME}"
            AppUpdateInfo(
                currentVersion = current,
                latestVersion = tag.ifBlank { current },
                updateAvailable = isNewerVersion(tag, current) && !apkUrl.isNullOrBlank(),
                apkUrl = apkUrl,
                releaseUrl = htmlUrl
            )
        }
    }

    suspend fun downloadAndInstallApk(apkUrl: String, onProgress: (Int) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val outFile = File(context.cacheDir, "bitkit_update.apk")
                val tmpFile = File(context.cacheDir, "bitkit_update.apk.tmp")
                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "BitKit-Android/${BuildConfig.VERSION_NAME}")
                    connectTimeout = 20_000
                    readTimeout = 60_000
                }
                val total = conn.contentLengthLong
                var readTotal = 0L
                conn.inputStream.use { input ->
                    tmpFile.outputStream().use { out ->
                        val buf = ByteArray(16_384)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            readTotal += n
                            if (total > 0) {
                                onProgress(((readTotal * 100) / total).toInt().coerceIn(0, 100))
                            }
                        }
                    }
                }
                conn.disconnect()
                if (tmpFile.length() < 1_000_000) error("Downloaded APK is incomplete")
                if (outFile.exists()) outFile.delete()
                tmpFile.renameTo(outFile)

                val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
            }
        }

    companion object {
        fun isNewerVersion(remote: String, local: String): Boolean {
            fun parse(v: String): List<Long> =
                v.trimStart('v', 'V').substringBefore('-').split('.').map { it.toLongOrNull() ?: 0L }
            val r = parse(remote)
            val l = parse(local)
            val maxLen = maxOf(r.size, l.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0L }
                val lv = l.getOrElse(i) { 0L }
                if (rv > lv) return true
                if (rv < lv) return false
            }
            return false
        }
    }
}
