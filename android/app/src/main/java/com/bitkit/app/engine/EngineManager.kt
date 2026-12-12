package com.bitkit.app.engine

import android.content.Context
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class EngineManager(private val context: Context) {
    private val initMutex = Mutex()
    @Volatile
    private var ready = false

    suspend fun ensureInitialized(): Result<String> = withContext(Dispatchers.IO) {
        initMutex.withLock {
            if (ready) {
                return@withContext Result.success(getYtDlpVersion())
            }
            try {
                YoutubeDL.getInstance().init(context)
                FFmpeg.getInstance().init(context)
                runCatching { Aria2c.getInstance().init(context) }
                ready = true
                Result.success(getYtDlpVersion())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun isReady(): Boolean = ready

    fun getYtDlpVersion(): String {
        return runCatching { YoutubeDL.getInstance().version(context) }.getOrNull() ?: "bundled"
    }

    suspend fun updateYtDlp(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized().getOrThrow()
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context,
                YoutubeDL.UpdateChannel.STABLE
            )
            val ver = getYtDlpVersion()
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> "Updated ($ver)"
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Up to date ($ver)"
                null -> ver
            }
        }
    }

    fun nativeLibDir(): File = File(context.applicationInfo.nativeLibraryDir)

    fun ffmpegBinary(): File = File(nativeLibDir(), "libffmpeg.so")

    fun ffprobeBinary(): File = File(nativeLibDir(), "libffprobe.so")

    fun nativeEnvironment(): Map<String, String> {
        val baseDir = File(context.noBackupFilesDir, YoutubeDL.baseName)
        val packagesDir = File(baseDir, "packages")
        val pythonLib = File(packagesDir, "python/usr/lib").absolutePath
        val ffmpegLib = File(packagesDir, "ffmpeg/usr/lib").absolutePath
        val aria2Lib = File(packagesDir, "aria2c/usr/lib").absolutePath
        return mapOf(
            "LD_LIBRARY_PATH" to "$ffmpegLib:$pythonLib:$aria2Lib",
            "TMPDIR" to context.cacheDir.absolutePath
        )
    }
}
