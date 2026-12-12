package com.bitkit.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.bitkit.app.core.BitKitI18n
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class BitKitRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val settingsFile: File get() = File(context.filesDir, "settings.json")
    private val historyFile: File get() = File(context.filesDir, "history.json")

    fun workDir(sub: String): File {
        val dir = File(context.cacheDir, "bitkit_$sub")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun atomicWrite(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun loadSettings(): AppSettings {
        return try {
            if (settingsFile.exists()) {
                json.decodeFromString<AppSettings>(settingsFile.readText(Charsets.UTF_8))
            } else {
                AppSettings(language = BitKitI18n.defaultSystemLocale())
            }
        } catch (_: Exception) {
            AppSettings(language = BitKitI18n.defaultSystemLocale())
        }
    }

    fun saveSettings(settings: AppSettings) {
        runCatching { atomicWrite(settingsFile, json.encodeToString(settings)) }
    }

    fun loadHistory(): List<HistoryItem> {
        return try {
            if (historyFile.exists()) {
                json.decodeFromString<List<HistoryItem>>(historyFile.readText(Charsets.UTF_8))
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addHistoryItem(item: HistoryItem): List<HistoryItem> {
        val updated = (listOf(item) + loadHistory()).take(200)
        runCatching { atomicWrite(historyFile, json.encodeToString(updated)) }
        return updated
    }

    fun clearHistory() {
        runCatching { atomicWrite(historyFile, "[]") }
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "avi" -> "video/x-msvideo"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "opus" -> "audio/opus"
            "ogg" -> "audio/ogg"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    /**
     * Exports a completed temp file to Android public storage (Downloads/BitKit, Movies/BitKit, or Music/BitKit)
     * via MediaStore (API 29+) or legacy external storage (API 24-28).
     */
    fun exportToPublicDownloads(
        sourceFile: File,
        preferredName: String = sourceFile.name,
        folder: SaveFolder = SaveFolder.DOWNLOADS
    ): Pair<String, String> {
        val cleanName = preferredName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "bitkit_media" }
        val mime = guessMimeType(cleanName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val (collectionUri, relDir, displayDir) = when {
                folder == SaveFolder.MOVIES && mime.startsWith("video/") -> Triple(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_MOVIES}/BitKit",
                    "Movies/BitKit"
                )
                folder == SaveFolder.MUSIC && mime.startsWith("audio/") -> Triple(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_MUSIC}/BitKit",
                    "Music/BitKit"
                )
                else -> Triple(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_DOWNLOADS}/BitKit",
                    "Downloads/BitKit"
                )
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collectionUri, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return Pair("$displayDir/$cleanName", uri.toString())
            }
        }

        val envType = when (folder) {
            SaveFolder.MOVIES -> Environment.DIRECTORY_MOVIES
            SaveFolder.MUSIC -> Environment.DIRECTORY_MUSIC
            SaveFolder.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
        }
        val pubDir = File(Environment.getExternalStoragePublicDirectory(envType), "BitKit")
        if (!pubDir.exists()) pubDir.mkdirs()
        val dest = uniqueFile(pubDir, cleanName)
        sourceFile.copyTo(dest, overwrite = true)
        MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mime), null)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
        return Pair(dest.absolutePath, uri.toString())
    }

    private fun uniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_($counter)$ext")
            counter++
        }
        return candidate
    }

    /**
     * Copies a user-picked SAF content:// URI into an app cache file so native FFmpeg/FFprobe can read it at full speed.
     */
    fun copyUriToLocalCache(uri: Uri): Pair<File, String> {
        var displayName = "media_file"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = c.getString(idx)
                    if (!name.isNullOrBlank()) displayName = name
                }
            }
        }
        val safeName = displayName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val dest = File(workDir("inputs"), "${System.currentTimeMillis()}_$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { out -> input.copyTo(out) }
        } ?: error("Cannot open selected file")
        return Pair(dest, displayName)
    }

    fun openMediaUri(uriString: String, fileName: String) {
        if (uriString.isBlank()) return
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, guessMimeType(fileName))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun shareMediaUri(uriString: String, fileName: String) {
        if (uriString.isBlank()) return
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = guessMimeType(fileName)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
