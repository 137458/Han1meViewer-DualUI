package com.yenaly.han1meviewer.logic.player

import android.content.Context
import android.os.Looper
import android.util.Log
import `is`.xyz.mpv.MPVLib

/**
 * 进程级 mpv 运行时初始化。
 *
 * [MPVLib] 的静态初始化块会 `System.loadLibrary` 载入 libmpv 与 ffmpeg 全家
 * （arm64 合计约 13MB），随后 [MPVLib.create] / [MPVLib.init] 建立播放上下文。
 * 这段成本原先固定在 [com.yenaly.han1meviewer.app.HanimeApplication.onCreate]
 * 的主线程上，冷启动必须为它买单。
 *
 * 现在改为消息队列空闲后预热，播放器真正使用前再 [ensureInitialized] 兜底：
 * 首帧不再等待 mpv 装载，同时保留「极快进入播放页」路径的正确性。
 */
object MpvRuntime {

    private const val TAG = "MpvRuntime"

    private var initialized = false

    /**
     * 幂等初始化；未初始化时在当前线程同步完成。
     *
     * 只在主线程（Application idle 预热或播放内核 [prepare]）调用，
     * 因此 native 侧线程模型与旧行为完全一致。
     */
    @Synchronized
    fun ensureInitialized(context: Context) {
        if (initialized) return
        val appContext = context.applicationContext
        MPVLib.create(appContext)
        MPVLib.init()
        initialized = true
        Log.i(TAG, "MPVLib 初始化完成")
    }

    /**
     * 启动首帧后利用主线程空闲时段预热。
     *
     * Application 阶段只注册 IdleHandler，不触碰 [MPVLib]，
     * 因此不会提前触发 native 库装载。
     */
    fun warmUpOnIdle(context: Context) {
        val appContext = context.applicationContext
        Looper.getMainLooper().queue.addIdleHandler {
            ensureInitialized(appContext)
            false
        }
    }
}
