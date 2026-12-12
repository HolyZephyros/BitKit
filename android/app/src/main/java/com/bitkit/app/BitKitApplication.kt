package com.bitkit.app

import android.app.Application
import com.bitkit.app.core.BitKitI18n
import com.bitkit.app.data.BitKitRepository
import com.bitkit.app.data.CookieStore
import com.bitkit.app.engine.AppUpdater
import com.bitkit.app.engine.DownloadEngine
import com.bitkit.app.engine.EngineManager
import com.bitkit.app.engine.FfmpegEngine

class BitKitApplication : Application() {
    lateinit var i18n: BitKitI18n
        private set
    lateinit var repository: BitKitRepository
        private set
    lateinit var cookieStore: CookieStore
        private set
    lateinit var engineManager: EngineManager
        private set
    lateinit var downloadEngine: DownloadEngine
        private set
    lateinit var ffmpegEngine: FfmpegEngine
        private set
    lateinit var appUpdater: AppUpdater
        private set

    override fun onCreate() {
        super.onCreate()
        repository = BitKitRepository(this)
        cookieStore = CookieStore(this)
        val settings = repository.loadSettings()
        i18n = BitKitI18n(this).apply { init(settings.language) }
        engineManager = EngineManager(this)
        downloadEngine = DownloadEngine(engineManager, repository, cookieStore)
        ffmpegEngine = FfmpegEngine(engineManager, repository)
        appUpdater = AppUpdater(this)
    }
}
