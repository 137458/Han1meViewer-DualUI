package com.yenaly.han1meviewer.ui.player.kernel

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import android.view.Surface
import androidx.core.net.toUri
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.logic.player.MediaMemoryBudget
import com.yenaly.han1meviewer.logic.player.MpvRuntime
import com.yenaly.han1meviewer.logic.player.PlaybackDegradeStep
import com.yenaly.han1meviewer.logic.player.PlaybackStallWatchdog
import com.yenaly.han1meviewer.logic.player.StallSignal
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.constant.USER_AGENT
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.util.ui.AnimeShaders
import com.yenaly.han1meviewer.util.ui.AnimeShaders.getCert
import `is`.xyz.mpv.MPVLib
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * 基于 libmpv 的播放内核。
 *
 * 自旧版 `MpvMediaKernel`（JZVD `JZMediaInterface` 实现）迁移而来，保留其全部能力：
 * - 完整的 mpv 选项配置（渲染器、硬解、插帧、缓存、丢帧、deband、TLS、代理等）；
 * - 用户自定义 mpv 参数（`;` 分隔、`#` 注释）；
 * - Anime4K 超分 shader 动态加载；
 * - 本地文件经 `fd://` 播放（content/file URI → ParcelFileDescriptor detach）；
 * - surface 尺寸同步（`android-surface-size`）。
 *
 * ### 线程模型
 * 所有方法在主线程调用；MPV 事件从 mpv 内部线程回调，经 [mainHandler] 切回主线程。
 */
class MpvKernel(
    private val context: Context,
) : PlayerKernel {

    companion object {
        private const val TAG = "MpvKernel"

        /** END_FILE 位置启发式的容差（秒）：距结尾不足该值视为自然播完。 */
        private const val END_OF_FILE_TOLERANCE_SEC = 2.0

        /** 卡顿看门狗采样周期（ms）。 */
        private const val STALL_POLL_INTERVAL_MS = 1_000L

        /**
         * 进程级 [MPVLib] 的当前持有代次：MPVLib 是静态单例，多页内核共存时
         * 只有最新持有者的 [release] 才允许执行全局破坏命令（`vo=null` 等），
         * 否则会毒化正在使用的页面（画面死掉、只剩声音）。
         */
        private val mpvGeneration = AtomicLong(0)

        /** 尚未 release 的内核实例；新内核 claim 时通知旧内核"退位"。 */
        private val liveKernels = Collections.synchronizedList(arrayListOf<MpvKernel>())

        /** mpv 控制线程：同步属性写在核心繁忙时会阻塞（足以 ANR），统一串行移出主线程。 */
        private val mpvControlThread = Executors.newSingleThreadExecutor { r ->
            Thread(r, "mpv-control").apply { priority = Thread.NORM_PRIORITY + 1 }
        }
    }

    init {
        liveKernels.add(this)
    }

    /** 本内核持有全局 mpv 的代次；0 表示从未使用过（release 跳过全局命令）。 */
    private var myGeneration = 0L

    /** 本内核是否已真正下发过 loadfile（占用全局播放器）。 */
    private var hasIssuedLoad = false

    /** 是否已被更新代次的内核取代（取代后不再接收全局事件）。 */
    private var superseded = false

    /** 声明本内核接管全局 mpv（prepare 时调用；仅挂 surface 不算占用）。 */
    private fun claimMpvOwnership() {
        myGeneration = mpvGeneration.incrementAndGet()
        // 退位通知：更早的内核摘掉 observer，避免把新内核的事件误当自己的
        synchronized(liveKernels) {
            for (k in liveKernels) {
                if (k !== this && k.myGeneration < myGeneration) k.onSuperseded()
            }
        }
    }

    /** 被更新内核取代：停止接收全局事件（幂等）。 */
    private fun onSuperseded() {
        if (superseded) return
        superseded = true
        MPVLib.removeObserver(mpvEventObserver)
    }

    /** 释放时是否该执行全局破坏命令：最新持有者且确实下发过 loadfile。 */
    private val shouldTearDownGlobalMpv: Boolean
        get() = hasIssuedLoad && myGeneration > 0 && myGeneration == mpvGeneration.get()

    override val type = KernelType.MpvPlayer

    override var listener: KernelListener? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    /** [prepare] 之前 setSurface 缓存的 surface，loadfile 后挂载。 */
    private var pendingSurface: Surface? = null

    /** 当前已 attach 的 surface。 */
    private var currentSurface: Surface? = null

    /** surface 未就绪时延迟加载的文件路径与请求。 */
    private var pendingPath: String? = null
    private var pendingRequest: MediaRequest? = null

    private val certFile = getCert(context)

    /** 设备 Java 堆上限（MB），内存护栏分档用；未知时按低档处理。 */
    private val memoryClassMb: Int = context.getSystemService(ActivityManager::class.java)
        ?.memoryClass
        ?.takeIf { it > 0 }
        ?: 256

    /** mpv 事件观察者回调里持续刷新的缓存值（mpv 事件线程写，主线程读）。 */
    @Volatile
    private var mpvTimePos = 0.0

    @Volatile
    private var mpvCacheDuration = 0.0

    @Volatile
    private var mpvDuration = 0.0

    /**
     * 内核 pause 属性最新值（事件线程写，主线程读）。语义是「核心处于暂停」
     * （用户暂停、预加载暂停加载都算）。事件分类用它而非同步 getProperty——
     * 同步读在 vo 重配风暴时会阻塞主线程到 ANR。
     */
    @Volatile
    private var corePaused = false

    // ---------------- 卡顿看门狗与自动降级 ----------------
    //
    // mpv 配置了 cache-pause=no（不因缓存耗尽暂停），缓存耗尽/断网时
    // paused-for-cache 不会置位、time-pos 停走但没有任何事件可映射——
    // UI 会停留在「播放中」。判定逻辑抽到可离线单测的 PlaybackStallWatchdog：
    // 非用户暂停且 time-pos 连续 3s 不前进、解复用缓存近空 → onBuffering；
    // 恢复前进 → onPlaying；20s 窗口内净前进不足 0.5s → 判死并上报 ERROR。
    //
    // 同一内核实例内反复卡顿时按档位降级（PlaybackDegradeStep）：第 2 次关掉
    // Anime4K 超分（GPU shader 是最贵的一环），第 4 次把解复用缓存压到低档
    // 并通知宿主考虑降清晰度。降级单调不回落，换源会重建内核实例。

    private val stallWatchdog = PlaybackStallWatchdog()

    /** 用户当前请求的超分档位；降级会把它改写成 0，避免换文件后又自动开回来。 */
    private var requestedSuperResolutionIndex = 0

    private val watchdogLoop = object : Runnable {
        override fun run() {
            if (!fileActive) return
            val verdict = stallWatchdog.sample(
                nowMs = SystemClock.elapsedRealtime(),
                positionMs = (mpvTimePos * 1000).toLong(),
                cacheMs = (mpvCacheDuration * 1000).toLong(),
                paused = corePaused,
                playing = !corePaused,
            )
            when (verdict.signal) {
                StallSignal.BUFFERING -> {
                    Log.w(TAG, "playback stalled (no advance, cache empty), report BUFFERING")
                    listener?.onBuffering()
                }

                StallSignal.RECOVERED -> {
                    Log.i(TAG, "playback resumed after stall")
                    listener?.onPlaying()
                }

                StallSignal.STALLED_ERROR -> {
                    fileActive = false
                    Log.e(TAG, "playback dead: no net advance in stalled window, report ERROR")
                    stopStallWatchdog()
                    listener?.onError(IllegalStateException("playback stalled"))
                    return
                }

                StallSignal.NONE -> Unit
            }
            applyDegrade(verdict.degrade)
            mainHandler.postDelayed(this, STALL_POLL_INTERVAL_MS)
        }
    }

    /** 落地内核侧降级（关超分 / 压缓存），随后把档位交给宿主。 */
    private fun applyDegrade(step: PlaybackDegradeStep) {
        when (step) {
            PlaybackDegradeStep.NONE -> return

            PlaybackDegradeStep.DISABLE_SUPER_RESOLUTION -> {
                if (requestedSuperResolutionIndex != 0) {
                    Log.w(TAG, "degrade: disable super resolution after repeated stalls")
                    setSuperResolution(0)
                }
            }

            PlaybackDegradeStep.SHRINK_CACHE -> {
                Log.w(TAG, "degrade: shrink demuxer cache after repeated stalls")
                val bytes = MediaMemoryBudget.mpvDegradedDemuxerMaxBytes()
                // 同步写属性在核心繁忙时会阻塞到 ANR，统一走控制线程；
                // 运行期修改需使用 setPropertyString（setOptionString 仅用于初始化阶段）
                mpvControlThread.execute {
                    MPVLib.setPropertyString("demuxer-max-bytes", bytes.toString())
                }
            }
        }
        listener?.onPlaybackDegraded(step)
    }

    private fun startStallWatchdog() {
        mainHandler.removeCallbacks(watchdogLoop)
        stallWatchdog.reset(SystemClock.elapsedRealtime(), (mpvTimePos * 1000).toLong())
        mainHandler.postDelayed(watchdogLoop, STALL_POLL_INTERVAL_MS)
    }

    private fun stopStallWatchdog() {
        mainHandler.removeCallbacks(watchdogLoop)
    }

    // ---------------- 准备超时 ----------------
    //
    // mpv 对打不开的流可能无限重连（用户自定义 reconnect 参数、较长
    // network-timeout 等），FILE_LOADED 永远不来，UI 停留在 PREPARING 转圈。
    // network-timeout + 15s 仍未加载完成即报错。

    private val prepareTimeout = Runnable {
        if (pendingLoad) {
            pendingLoad = false
            Log.e(TAG, "prepare timeout, report ERROR")
            listener?.onError(IllegalStateException("prepare timeout"))
        }
    }

    private fun schedulePrepareTimeout() {
        cancelPrepareTimeout()
        val timeoutMs = Preferences.mpvNetworkTimeout.coerceAtLeast(10) * 1000L + 15_000L
        mainHandler.postDelayed(prepareTimeout, timeoutMs)
    }

    private fun cancelPrepareTimeout() {
        mainHandler.removeCallbacks(prepareTimeout)
    }

    /** 本地文件播放用的 PFD（fd://）。 */
    private var currentPfd: ParcelFileDescriptor? = null
    private var detachFd: Int? = null
    private var pfdFilePath = false

    /** 上报过尺寸的缓存（video-params 观察回调用）。 */
    private var reportedVideoWidth = 0
    private var reportedVideoHeight = 0
    private var lastReportedSizeW = 0
    private var lastReportedSizeH = 0

    /**
     * END_FILE 归类用的加载状态（mpv 事件线程写，主线程读）：
     * - [pendingLoad]：START_FILE 后、FILE_LOADED 前——期间 END_FILE = 本次加载失败；
     * - [fileActive]：FILE_LOADED 后——END_FILE = 正常播完；
     * - 两者皆否：[release] 里 `loadfile ""` 产生的伪 END_FILE，忽略——
     *   mpv 事件异步，它可能在下一个内核 addObserver 之后才送达。
     */
    @Volatile
    private var pendingLoad = false

    @Volatile
    private var fileActive = false

    override val videoWidth: Int
        get() = MPVLib.getPropertyInt("video-params/w") ?: 0

    override val videoHeight: Int
        get() = MPVLib.getPropertyInt("video-params/h") ?: 0

    /** mpv 选项，随用户设置（[Preferences]）构建。 */
    private val mpvOptions: Map<String, String>
        get() = buildMap {
            // 视频输出驱动：GPU 渲染（支持 GLSL 滤镜/Anime4K/插帧）
            if (Preferences.enableGPUNextRenderer) {
                put("vo", "gpu-next")
            } else {
                put("vo", "gpu")
            }

            // 预设模式：fast（性能优先，画质略低；可改为 gpu-hq 追求高画质）
            put("profile", when (Preferences.mpvProfile) {
                "gpu-hq" -> "gpu-hq"
                "fast" -> "fast"
                else -> "default"
            })

            // 解码方式：选择合适的解码器（mediacodec/mediacodec-copy）
            put("hwdec", when (Preferences.mpvHwdec) {
                "Auto" -> "auto"
                "HW" -> "mediacodec-copy"
                "HW+" -> "mediacodec"
                "Vulkan" -> "vulkan-copy"
                "vulkan+" -> "vulkan"
                "SW" -> "no"
                else -> "auto"
            })

            // 日志等级：fatal → error → warn → info → status → verbose → debug → trace
            put("msg-level", "all=" + if (BuildConfig.DEBUG) "debug" else "warn")

            // 插帧设置
            if (Preferences.mpvInterpolation) {
                put("interpolation", "yes")       // 启用插帧
                put("tscale", "oversample")       // 时间插值算法
                put("video-sync", "display-resample") // 同步刷新率
            }

            // 缓存与性能（秒数/线程数/缓存字节都过一遍内存护栏，低档机型不沿用默认值）
            put("cache", "yes")                   // 启用解复用缓存
            put(
                "cache-secs",
                MediaMemoryBudget.mpvCacheSecs(Preferences.mpvCacheSecs, memoryClassMb).toString(),
            ) // 预缓存秒数
            put(
                "demuxer-max-bytes",
                MediaMemoryBudget.mpvDemuxerMaxBytes(memoryClassMb).toString(),
            ) // 解复用缓存上限
            put(
                "vd-lavc-threads",
                MediaMemoryBudget.mpvDecodeThreads(
                    Runtime.getRuntime().availableProcessors(),
                    memoryClassMb,
                ).toString(),
            )
            if (Preferences.mpvFramedrop) {
                put("framedrop", "vo")            // GPU 繁忙时允许丢帧（保持音画同步，避免卡顿）
            } else {
                put("framedrop", "no")
            }

            put("deband", if (Preferences.mpvDeband) "yes" else "no") // 去色带
            put("cache-pause", "no")              // 缓存时是否暂停播放
            put("network-timeout", Preferences.mpvNetworkTimeout.toString()) // 请求超时

            put("tls-ca-file", certFile)          // 为播放器指定根证书文件，解决 tls-verify 播放失败问题
            put("tls-verify", if (Preferences.mpvTlsVerify) "no" else "yes")

            // 单独为 MPV 播放器配置代理，因为它不走 ProxySelector，也不支持 socks 代理
            val proxyIp = Preferences.proxyIp
            val proxyPort = Preferences.proxyPort
            if (proxyIp.isNotBlank() && proxyPort != -1) {
                val proxyUrl = "$proxyIp:$proxyPort"
                if (Preferences.proxyType == HProxySelector.TYPE_HTTP) {
                    put("http-proxy", "http://$proxyUrl")
                }
            }
            put("user-agent", USER_AGENT)
        }

    /** mpv 需要持续观察的属性。 */
    private val observedProperties = listOf(
        "time-pos" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,        // 当前播放时间（秒，带小数）
        "duration" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,        // 视频总时长（秒）
        "pause" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,             // 是否暂停
        "playback-active" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,   // 播放是否处于活动状态
        "video-params/w" to MPVLib.mpvFormat.MPV_FORMAT_INT64,   // 视频宽度（像素）
        "video-params/h" to MPVLib.mpvFormat.MPV_FORMAT_INT64,   // 视频高度（像素）
        "demuxer-cache-duration" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,
        "paused-for-cache" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,  // 缓存耗尽暂停（→ BUFFERING）
    )

    /** 解析用户自定义 mpv 参数（`;` 分隔、`#` 注释、`key,value` 形式）。 */
    private fun parseCustomMpvParams(): LinkedHashMap<String, String> {
        val map = linkedMapOf<String, String>()
        Preferences.customMpvParams.split(";").forEach { entry ->
            val trimmedEntry = entry.trim()
            if (trimmedEntry.isEmpty() || trimmedEntry.startsWith("#")) return@forEach
            val parts = trimmedEntry.split(",", limit = 2)
            if (parts.size == 2) {
                val key = parts[0].trim()
                val value = parts[1].trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    map[key] = value
                }
            }
        }
        return map
    }

    private fun init() {
        // 启动时的 mpv 预热是 idle 异步的，极快进入播放页时在这里兜底
        MpvRuntime.ensureInitialized(context)
        mpvOptions.forEach { (key, value) ->
            Log.i("MPV_config", "$key,$value")
            MPVLib.setOptionString(key, value)
        }
        try {
            parseCustomMpvParams().forEach { (key, value) ->
                Log.i("MPV_config", "custom: $key,$value")
                MPVLib.setOptionString(key, value)
            }
        } catch (e: Exception) {
            GlobalToasts.show(e.message.orEmpty(), level = GlobalToasts.ToastLevel.ERROR)
        }
        observedProperties.forEach { (name, type) ->
            MPVLib.observeProperty(name, type)
        }
        MPVLib.addObserver(mpvEventObserver)
    }

    /** 网络地址直接播放；本地 file/content URI 转 `fd://`。 */
    private fun prepareUri(uri: Uri): String? {
        return when (uri.scheme) {
            "http", "https" -> uri.toString()

            "file", "content" -> {
                try {
                    currentPfd = context.contentResolver.openFileDescriptor(uri, "r")
                    detachFd = currentPfd?.detachFd()
                    Log.d(TAG, "Detached FD = $detachFd")
                    pfdFilePath = true
                    if (detachFd != null) "fd://$detachFd" else null
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }

            else -> null
        }
    }

    /** 释放本地文件播放占用的 PFD。 */
    private fun releaseCurrentPfd(from: String? = null) {
        if (!pfdFilePath) return
        try {
            currentPfd?.let {
                Log.i(TAG, "Closing currentPfd: $it")
                it.close()
            }
            detachFd?.let { fd ->
                Log.i(TAG, "Closing detachFd: $fd")
                try {
                    ParcelFileDescriptor.adoptFd(fd).close()
                } catch (e: Exception) {
                    Log.w(TAG, "detachFd $fd already closed or invalid", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing PFD", e)
        } finally {
            currentPfd = null
            detachFd = null
            mainHandler.postDelayed({
                Log.i(TAG, "${from ?: "releaseCurrentPfd"} completed. PFD cleared.")
            }, 200)
        }
    }

    override fun prepare(request: MediaRequest) {
        claimMpvOwnership()
        init()
        if (request.url.isEmpty()) {
            Log.e(TAG, "视频链接为空")
            return
        }
        Log.i(TAG, "URL Link = ${request.url}")
        MPVLib.setOptionString("force-window", "yes")

        val path = prepareUri(request.url.toUri()) ?: return
        if (currentSurface != null) {
            loadFile(path, request)
        } else {
            // surface 未就绪：延迟到 setSurface 后再 loadfile，
            // 否则 vo 初始化会因 WinID 无效直接原生崩溃（原版 JZVD 靠
            // 「surface available 后才 prepare」的时序保证这一点）。
            pendingPath = path
            pendingRequest = request
        }
        listener?.onPreparing()
    }

    private fun loadFile(path: String, request: MediaRequest) {
        hasIssuedLoad = true
        // pause 属性跨 loadfile 保留：正常起播须显式恢复，预加载（startPaused）保持暂停
        corePaused = request.startPaused
        MPVLib.setPropertyBoolean("pause", request.startPaused)
        // --start 每次加载都生效、跨 loadfile 残留：无起播位置必须显式清除，
        // 否则新视频会被 seek 到上一个视频的位置（超时长则无法播放）
        if (request.startPositionMs > 0) {
            MPVLib.setOptionString("start", (request.startPositionMs / 1000.0).toString())
        } else {
            MPVLib.setOptionString("start", "none")
        }
        MPVLib.setPropertyDouble("speed", request.speed.toDouble())
        schedulePrepareTimeout()
        MPVLib.command(arrayOf("loadfile", path))
        // loop-file 同样跨 loadfile 残留，随每次加载重置
        setLooping(request.looping)
    }

    override fun start() {
        corePaused = false
        MPVLib.setPropertyBoolean("pause", false)
        // 已加载文件解除暂停不发 PLAYBACK_RESTART，须主动上报 onPlaying，
        // 否则 UI 停在 BUFFERING 转圈（控制器侧幂等）
        if (fileActive) listener?.onPlaying()
    }

    override fun pause() {
        corePaused = true
        MPVLib.setPropertyBoolean("pause", true)
    }

    override fun seekTo(positionMs: Long) {
        Log.i(TAG, "seekTo: ${positionMs / 1000.0}")
        MPVLib.command(arrayOf("seek", (positionMs / 1000.0).toString(), "absolute", "exact"))
    }

    override fun setSpeed(speed: Float) {
        MPVLib.setPropertyDouble("speed", speed.toDouble())
    }

    override fun setLooping(looping: Boolean) {
        MPVLib.setPropertyString("loop-file", if (looping) "inf" else "no")
    }

    override fun setSurface(surface: Surface?) {
        currentSurface = surface
        if (surface != null) {
            MPVLib.attachSurface(surface)
            // surface 迟到：补上被延迟的 loadfile
            val path = pendingPath
            val request = pendingRequest
            if (path != null && request != null) {
                pendingPath = null
                pendingRequest = null
                loadFile(path, request)
            }
        } else {
            MPVLib.detachSurface()
        }
    }

    override fun onSurfaceSizeChanged(width: Int, height: Int) {
        Log.d(TAG, "onSurfaceSizeChanged ${width}x$height")
        // vo 渲染提示，允许延迟；同步写在核心繁忙时会阻塞到 ANR，移出主线程
        mpvControlThread.execute {
            MPVLib.setPropertyString("android-surface-size", "${width}x$height")
        }
    }

    override val isPlaying: Boolean
        // 读事件线程维护的 pause 属性缓存（corePaused），不再在主线程同步读 JNI 属性：
        // vo 重配风暴期间同步读会阻塞主线程到 ANR。pause 属性的写入点（loadFile /
        // start / pause）同步更新缓存，事件回调再兜一次，判据与同步读等价。
        get() = !corePaused

    // 位置与时长走观察者缓存（事件线程直写）：进度 ticker 每 100ms 在主线程读，
    // 同步 JNI 属性读取在 vo 重配风暴时会阻塞核心导致 ANR
    override val currentPositionMs: Long
        get() = (mpvTimePos * 1000).toLong()

    override val durationMs: Long
        get() = (mpvDuration * 1000).toLong()

    private fun clearSuperResolution() {
        MPVLib.command(arrayOf("change-list", "glsl-shaders", "clr", ""))
    }

    override fun setSuperResolution(index: Int) {
        requestedSuperResolutionIndex = index
        if (index != 0) {
            val cmd = arrayOf(
                "change-list", "glsl-shaders", "set",
                AnimeShaders.getShader(context, index),
            )
            MPVLib.command(cmd)
        } else {
            clearSuperResolution()
        }
    }

    override fun release() {
        stopStallWatchdog()
        cancelPrepareTimeout()
        fileActive = false
        pendingLoad = false
        // 仅最新持有者且下发过 loadfile 才执行全局破坏命令，避免毒化
        // 其他页面的播放（vo=null 纯音频等）；自身资源始终清理
        if (shouldTearDownGlobalMpv) {
            clearSuperResolution()
            MPVLib.setPropertyBoolean("pause", true)
            MPVLib.command(arrayOf("loadfile", "", "replace"))
            MPVLib.setPropertyString("vo", "null")
            MPVLib.setOptionString("force-window", "no")
            MPVLib.detachSurface()
        } else {
            Log.i(TAG, "release: skip global teardown (gen=$myGeneration, loaded=$hasIssuedLoad)")
        }
        synchronized(liveKernels) { liveKernels.remove(this) }
        if (!superseded) {
            MPVLib.removeObserver(mpvEventObserver)
        }
        mainHandler.postDelayed({ releaseCurrentPfd("mpv-release") }, 200)
        currentSurface = null
        pendingSurface = null
        pendingPath = null
        pendingRequest = null
        listener = null
    }

    private val mpvEventObserver = object : MPVLib.EventObserver {

        override fun eventProperty(property: String) = Unit

        override fun eventProperty(property: String, value: Long) {
            // video-params/w|h（INT64）：两值都就绪且变化时上报尺寸，
            // 供播放器高度自适应与 isPortraitVideo（全屏方向锁定）使用
            when (property) {
                "video-params/w" -> reportedVideoWidth = value.toInt()
                "video-params/h" -> reportedVideoHeight = value.toInt()
            }
            val w = reportedVideoWidth
            val h = reportedVideoHeight
            if (w > 0 && h > 0 && (w != lastReportedSizeW || h != lastReportedSizeH)) {
                lastReportedSizeW = w
                lastReportedSizeH = h
                mainHandler.post { listener?.onVideoSizeChanged(w, h) }
            }
        }

        override fun eventProperty(property: String, value: Boolean) {
            when (property) {
                // 事件线程直写缓存（禁止主线程同步读属性，见 corePaused 注释）
                "pause" -> corePaused = value

                // 缓存恢复需核对未暂停：预加载暂停加载时缓存就绪也会置 false，
                // 不能据此上报 onPlaying（cache-pause=no 时不触发）
                "paused-for-cache" -> mainHandler.post {
                    if (value) {
                        listener?.onBuffering()
                    } else if (!corePaused) {
                        listener?.onPlaying()
                    }
                }
            }
        }

        override fun eventProperty(property: String, value: String) = Unit

        // tag 版 MPVLib 接口新增的重载（本应用不观察 MPVNode 属性）
        override fun eventProperty(property: String, value: `is`.xyz.mpv.MPVNode) = Unit

        override fun eventProperty(property: String, value: Double) {
            when (property) {
                // 看门狗自己按 STALL_POLL_INTERVAL_MS 采样 mpvTimePos 比对是否前进，
                // 事件线程只更新缓存值，不做跨线程状态写入
                "time-pos" -> mpvTimePos = value
                "demuxer-cache-duration" -> mpvCacheDuration = value
                "duration" -> mpvDuration = value
            }
            if (mpvDuration > 0) {
                val bufferedTime = (mpvTimePos + mpvCacheDuration).coerceAtMost(mpvDuration)
                val bufferPercent = ((bufferedTime / mpvDuration) * 100).toInt()
                mainHandler.post { listener?.onBufferedUpdate(bufferPercent) }
            }
        }

        override fun event(eventId: Int) {
            mainHandler.post {
                when (eventId) {
                    MPVLib.mpvEventId.MPV_EVENT_START_FILE -> {
                        // 文件开始加载
                        mpvTimePos = 0.0
                        mpvCacheDuration = 0.0
                        mpvDuration = 0.0
                        pendingLoad = true
                        fileActive = false
                        stopStallWatchdog()
                        listener?.onPreparing()
                    }

                    MPVLib.mpvEventId.MPV_EVENT_FILE_LOADED -> {
                        // 文件加载成功（起播位置与倍速已在 loadFile 应用）
                        pendingLoad = false
                        fileActive = true
                        cancelPrepareTimeout()
                        startStallWatchdog()
                        listener?.onPrepared()
                    }

                    MPVLib.mpvEventId.MPV_EVENT_PLAYBACK_RESTART -> {
                        // 暂停态也会发 RESTART（预加载初始化、暂停 seek、vo 重配）：
                        // 暂停中视为就绪，只有真正在播才上报 onPlaying
                        if (corePaused) {
                            listener?.onPrepared()
                        } else {
                            // 播放（重新）开始
                            listener?.onPlaying()
                        }
                    }

                    MPVLib.mpvEventId.MPV_EVENT_END_FILE -> {
                        stopStallWatchdog()
                        cancelPrepareTimeout()
                        when {
                            // 本次加载未走完 FILE_LOADED：加载失败（网络错误等）
                            pendingLoad -> {
                                pendingLoad = false
                                releaseCurrentPfd("MPV_EVENT_END_FILE(error)")
                                listener?.onError(null)
                            }

                            fileActive -> {
                                fileActive = false
                                // 位置启发式区分「自然播完」与「中途断流」：
                                // mpv 的 END_FILE 不携带原因（观察者只给事件 ID），
                                // 断网/读流失败也会走这里——距结尾还很远即视为错误。
                                val reachedEnd = mpvDuration <= 0.0 ||
                                        mpvTimePos >= mpvDuration - END_OF_FILE_TOLERANCE_SEC
                                if (reachedEnd) {
                                    releaseCurrentPfd("MPV_EVENT_END_FILE")
                                    listener?.onCompleted()
                                } else {
                                    Log.e(
                                        TAG,
                                        "stream ended at ${mpvTimePos}s / ${mpvDuration}s, treat as error",
                                    )
                                    releaseCurrentPfd("MPV_EVENT_END_FILE(interrupted)")
                                    listener?.onError(null)
                                }
                            }

                            // 两者皆否：release() 里 loadfile "" 的伪事件
                            // （异步送达可能晚于下一个内核的 addObserver），忽略
                            else -> Log.i(TAG, "ignore stale END_FILE (no active load)")
                        }
                    }

                    MPVLib.mpvEventId.MPV_EVENT_SHUTDOWN -> {
                        Log.e(TAG, "event: $eventId")
                    }
                }
            }
        }
    }
}
