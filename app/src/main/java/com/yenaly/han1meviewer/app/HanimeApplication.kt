package com.yenaly.han1meviewer.app

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.decode.BitmapFactoryDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.developer.crashx.config.CrashConfig
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.crashlytics.setCustomKeys
import com.google.firebase.database.database
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.constant.DOWNLOAD_NOTIFICATION_CHANNEL
import com.yenaly.han1meviewer.constant.FirebaseConstants
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.UPDATE_NOTIFICATION_CHANNEL
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.base.BaseApplication
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.player.MediaMemoryBudget
import com.yenaly.han1meviewer.logic.player.MpvRuntime
import com.yenaly.han1meviewer.logic.prefs.AppSettingsStore
import com.yenaly.han1meviewer.logic.prefs.isMainProcess
import com.yenaly.han1meviewer.logic.session.AppSession
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.util.analytics.FirebaseGuard
import com.yenaly.han1meviewer.util.ui.AnimeShaders
import com.yenaly.han1meviewer.util.analytics.HAnalytics
import com.yenaly.han1meviewer.util.ui.ThemeUtils
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import okhttp3.OkHttpClient
import java.net.ProxySelector
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/**
 * @project Hanime1
 * @author Yenaly Liew
 * @time 2022/06/08 008 17:32
 */
@HiltAndroidApp
class HanimeApplication : BaseApplication(), SingletonImageLoader.Factory, Configuration.Provider {

    @Inject
    lateinit var appSession: AppSession

    @Inject
    lateinit var settingsStore: AppSettingsStore

    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    // WorkManager 改为按需初始化（Manifest 已移除默认初始化器），用 Hilt 的工厂创建 @HiltWorker
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(hiltWorkerFactory).build()

    companion object {
        const val TAG = "HanimeApplication"
    }

    override fun newImageLoader(context: Context): ImageLoader {
        // 按设备 Java 堆上限分档计算图片内存缓存与并发解码上限，避免低内存设备 OOM
        val memoryClassMb = context.getSystemService(ActivityManager::class.java)
            ?.memoryClass
            ?.takeIf { it > 0 }
            ?: 256
        val cpuCount = Runtime.getRuntime().availableProcessors()
        val memoryCacheBytes = MediaMemoryBudget.imageMemoryCacheBytes(memoryClassMb)
        val maxConcurrentDecodes = MediaMemoryBudget.maxConcurrentImageDecodes(memoryClassMb, cpuCount)

        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizeBytes(memoryCacheBytes)
                    .build()
            }
            .decoderCoroutineContext(Dispatchers.IO.limitedParallelism(maxConcurrentDecodes))
            // 下载封面等非 Compose 场景统一走全局 ImageLoader，
            // 在这里挂上 HDns 与超时等网络配置；手动注册的组件排在
            // ServiceLoader 默认组件之前，会优先生效。
            .components {
                add(BitmapFactoryDecoder.Factory(Semaphore(maxConcurrentDecodes)))
                add(
                    OkHttpNetworkFetcherFactory(
                        OkHttpClient.Builder()
                            .connectTimeout(5, TimeUnit.SECONDS)
                            .dns(HDns())
                            .build()
                    )
                )
            }
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // #676 部分情况下会OOM，设置内存上限
        // UI_HIDDEN 是官方推荐释放 Bitmap 等界面资源的等级，同时也能覆盖后台内存压力。
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            SingletonImageLoader.get(this).memoryCache?.clear()
        }
    }

    private fun initCrashX() {
        CrashConfig.Builder.create()
            .backgroundMode(CrashConfig.BACKGROUND_MODE_SHOW_CUSTOM)
            .enabled(true)
            .includeDeviceInfo(true)
            .showErrorDetails(true)
            .showRestartButton(true)
            .showCloseButton(true)
            .showReportButton(true)
            .showCopyButtonInDetails(true)
            .logErrorOnRestart(true)
            .trackActivities(true)
            .minTimeBetweenCrashesMs(3000)
            .errorTitle(getString(R.string.crash_title))
            .errorDrawable(R.drawable.h_chan_cry)
            .errorMessage(getString(R.string.crash_message))
            .restartButtonText(getString(R.string.crash_restart))
            .closeButtonText(getString(R.string.crash_close))
            .detailsButtonText(getString(R.string.crash_details))
            .reportButtonText(getString(R.string.crash_report))
            .copyButtonText(getString(R.string.crash_copy))
            .restartActivity(MainActivity::class.java)
            .apply()
    }

    override fun onCreate() {
        super.onCreate()
        if (!isMainProcess()) return
        initCrashX()
        ThemeUtils.applyDarkModeFromPreferences(this)
        ProxySelector.setDefault(HProxySelector(settingsStore))
        HProxySelector.rebuildNetwork()
        initFirebase()
        initNotificationChannel()
        // 首帧后再预热：mpv 的 native 装载（约 13MB）不再占用启动关键路径
        MpvRuntime.warmUpOnIdle(applicationContext)

        if (AnimeShaders.copyShaderAssets(applicationContext) <= 0) {
            Log.w(TAG, "Shader 复制失败")
        }
        if (AnimeShaders.copyCertAssets(applicationContext) <= 0) {
            Log.w(TAG, "cert 复制失败")
        }
        val selected = Preferences.fakeLauncherIcon
        switchLauncher(selected)
    }

    private fun initFirebase() {
        val versionCheckTriggered = AtomicBoolean(false)
        fun triggerVersionCheckOnce() {
            if (versionCheckTriggered.compareAndSet(false, true)) {
                appSession.getLatestVersion(delayMillis = 200)
            }
        }

        // google-services.json 缺失或配置无效时，FirebaseApp 没有默认实例或参数无效，
        // 任何 Firebase.* 调用都会抛 IllegalStateException / IllegalArgumentException。
        // 无论初始化成功还是降级跳过，都确保版本检查只触发一次。
        if (!FirebaseGuard.isAvailable(this)) {
            Log.w(TAG, "Firebase 未初始化，跳过上报初始化")
            triggerVersionCheckOnce()
            return
        }

        try {
            initFirebaseOrThrow(::triggerVersionCheckOnce)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Firebase 未初始化，跳过上报初始化: ${e.message}")
            triggerVersionCheckOnce()
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Firebase 配置无效，跳过上报初始化: ${e.message}")
            triggerVersionCheckOnce()
        }
    }

    private fun initFirebaseOrThrow(onRemoteConfigSettled: () -> Unit) {
        // 用于处理 Firebase Analytics 初始化
        Firebase.analytics.setAnalyticsCollectionEnabled(Preferences.isAnalyticsEnabled)
        // 用于处理 Firebase Crashlytics 初始化
        Firebase.crashlytics.apply {
            isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
            setCustomKeys {
                key(
                    FirebaseConstants.APP_LANGUAGE,
                    AppLocale.preferredLanguage.toLanguageTag()
                )
                key(
                    FirebaseConstants.VERSION_SOURCE,
                    BuildConfig.VERSION_SOURCE
                )
            }
            // 网络环境上下文键（站点/镜像/代理/DoH 等），崩溃时用于还原用户网络配置
            HAnalytics.updateNetworkContextKeys()
        }
        // 用于处理 Firebase Remote Config 初始化
        Firebase.remoteConfig.apply {
            setConfigSettingsAsync(remoteConfigSettings {
                minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 0 else 3 * 60 * 60
                fetchTimeoutInSeconds = 10
            })
            setDefaultsAsync(FirebaseConstants.remoteConfigDefaults)
            fetchAndActivate().addOnCompleteListener {
                onRemoteConfigSettled()
            }
        }
        Firebase.database.setPersistenceEnabled(true)
    }

    private fun initNotificationChannel() {
        val nm = NotificationManagerCompat.from(this)

        val hanimeDownloadChannel = NotificationChannelCompat.Builder(
            DOWNLOAD_NOTIFICATION_CHANNEL,
            NotificationManagerCompat.IMPORTANCE_HIGH
        ).setName("Hanime Download").build()
        nm.createNotificationChannel(hanimeDownloadChannel)

        val appUpdateChannel = NotificationChannelCompat.Builder(
            UPDATE_NOTIFICATION_CHANNEL,
            NotificationManagerCompat.IMPORTANCE_HIGH
        ).setName("App Update").build()
        nm.createNotificationChannel(appUpdateChannel)
    }
    fun switchLauncher(alias: String) {
        val pm = packageManager

        val allAliases = listOf(
            "com.yenaly.han1meviewer.LauncherAliasDefault",
            "com.yenaly.han1meviewer.LauncherFakeCalc",
            "com.yenaly.han1meviewer.LauncherFakeCornhub",
            "com.yenaly.han1meviewer.LauncherFakeXxt"
        )

        allAliases.forEach { a ->
            val desired = if (a == alias)
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            val current = pm.getComponentEnabledSetting(ComponentName(this, a))
            // 已处于目标状态时不重复写入：每次冷启动 4 次 PackageManager 写会拖慢启动。
            val unchanged = when (desired) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED ->
                    current == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                        current == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                else -> current == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (unchanged) return@forEach

            pm.setComponentEnabledSetting(
                ComponentName(this, a),
                desired,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}