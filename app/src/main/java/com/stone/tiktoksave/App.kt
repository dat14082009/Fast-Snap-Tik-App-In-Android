package com.stone.tiktoksave

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.room.Room
import com.stone.tiktoksave.data.AppDatabase
import com.stone.tiktoksave.data.HistoryRepository
import com.stone.tiktoksave.data.PosterCache
import com.stone.tiktoksave.data.SettingsRepository
import com.stone.tiktoksave.download.MediaStoreSaver
import com.stone.tiktoksave.download.Notifications
import com.stone.tiktoksave.extractor.douyin.DouyinWebViewExtractor
import com.stone.tiktoksave.extractor.Extractor
import com.stone.tiktoksave.extractor.FallbackExtractor
import com.stone.tiktoksave.extractor.web.MemoryCookieJar
import com.stone.tiktoksave.extractor.RoutingExtractor
import com.stone.tiktoksave.extractor.tiktok.TikTokHttpExtractor
import com.stone.tiktoksave.extractor.tiktok.TikTokWebViewExtractor
import com.stone.tiktoksave.i18n.AppLanguage
import com.stone.tiktoksave.i18n.LanguagePolicy
import com.stone.tiktoksave.i18n.LocaleSupport
import com.stone.tiktoksave.log.AppLog
import com.stone.tiktoksave.log.LogEntry
import com.stone.tiktoksave.log.LogFile
import com.stone.tiktoksave.log.LogLevel
import com.stone.tiktoksave.log.LogRedactor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class App : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val logFile = LogFile(this)
        AppLog.load(logFile.load())
        AppLog.sink = logFile::append
        AppLog.onClear = logFile::clear
        installCrashLogging(logFile)

        container = AppContainer(this)
        Notifications.createChannels(container.contextFor(null))

        // Apply the logging switch; the startup line is written only when logging is on.
        appScope.launch {
            var first = true
            container.settings.logEnabled.collect { enabled ->
                AppLog.enabled = enabled
                if (first && enabled) {
                    AppLog.i(
                        "App",
                        "Started ${getString(R.string.app_name)} ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}), " +
                            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}"
                    )
                }
                first = false
            }
        }

        // Notification channel names follow the app language and are renamed when it changes.
        appScope.launch {
            container.settings.language.collect { stored ->
                Notifications.createChannels(container.contextFor(stored))
            }
        }
    }

    /** When the app crashes, write the crash to the log synchronously first, then let the system continue. */
    private fun installCrashLogging(logFile: LogFile) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                if (AppLog.enabled) {
                    val trace = error.stackTraceToString().take(1500)
                    val message = "App crashed on thread ${thread.name}: ${error.javaClass.name}: ${error.message}\n$trace"
                    logFile.appendNow(LogEntry(System.currentTimeMillis(), LogLevel.ERROR, "Crash", LogRedactor.redact(message)))
                }
            } catch (t: Throwable) {
                // never let logging get in the way of crash handling
            }
            previous?.uncaughtException(thread, error)
        }
    }
}

/** Gathers the shared components; activities, view models and workers all get them from here. */
class AppContainer(private val app: Application) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(MemoryCookieJar())
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Picks by the link's domain. TikTok: WebView (a real browser) first, OkHttp as fallback.
     * Douyin: WebView. The two paths are independent; replace this with another implementation if needed.
     */
    val extractor: Extractor = RoutingExtractor(
        tiktok = FallbackExtractor(
            primary = TikTokWebViewExtractor(app),
            secondary = TikTokHttpExtractor(httpClient)
        ),
        douyin = DouyinWebViewExtractor(app)
    )

    val saver = MediaStoreSaver(app, httpClient)
    val posters = PosterCache(app, httpClient)
    val settings = SettingsRepository(app)
    val history = HistoryRepository(
        Room.databaseBuilder(app, AppDatabase::class.java, "idea.db").build().historyDao()
    )

    /** A context whose resources use the app language (the stored choice, or the first-launch policy). */
    fun contextFor(stored: AppLanguage?): Context =
        LocaleSupport.wrap(app, LanguagePolicy.resolve(stored?.code, LocaleSupport.systemLanguageCode(app)))

    suspend fun localizedContext(): Context = contextFor(settings.language.first())
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
