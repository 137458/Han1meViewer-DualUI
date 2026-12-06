package com.yenaly.han1meviewer.screenshot

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import kotlinx.coroutines.Dispatchers
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled

internal object ScreenshotTestHelper {
    private val roborazziOptions = RoborazziOptions()

    /** 只用于稳定化探测截图：不比对、不记录，直接写文件。 */
    private val probeOptions = RoborazziOptions(taskType = RoborazziTaskType.Record)

    private const val MAX_SETTLE_ROUNDS = 6

    @Volatile
    private var imageLoaderInitialized = false

    fun initTestEnvironment() {
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
        val context: Context = ApplicationProvider.getApplicationContext<Application>()
        AppDataStore.init(context)
        if (!imageLoaderInitialized) {
            imageLoaderInitialized = true
            SingletonImageLoader.setSafe { ctx ->
                ImageLoader.Builder(ctx)
                    // 手动虚拟时钟下，默认调度器会让「拦截器结果落到 painter」与 advanceTimeBy 抢跑，
                    // 截图可能停在 crossfade 的极小进度上。Unconfined 让加载在同一条调用栈上直接完成，
                    // 使淡入的起点落在一个确定的帧上。
                    .coroutineContext(Dispatchers.Unconfined)
                    .interceptorCoroutineContext(Dispatchers.Unconfined)
                    .components {
                        add(
                            Interceptor { chain ->
                                val req = chain.request
                                val data = req.data.toString()
                                if (data.startsWith("http")) {
                                    SuccessResult(
                                        image = ColorImage(
                                            color = 0xFFDAD5DD.toInt(),
                                            width = 320,
                                            height = 180,
                                        ),
                                        request = req,
                                        dataSource = DataSource.MEMORY,
                                    )
                                } else {
                                    chain.proceed()
                                }
                            },
                        )
                    }
                    .build()
            }
        }
    }

    /**
     * Coil 的图片加载是异步的，而测试用的是手动虚拟时钟（mainClock.autoAdvance = false）：
     * 结果回调晚于 advanceTimeBy 时，截图会落在 crossfade 的极小进度上（实测 alpha 0.005~0.008，
     * 表现为整片封面区域 ±1~2 的通道抖动）。这里先反复「排空主线程队列 + 走一帧 + 真实等待」，
     * 让内存拦截器的结果真正落到 painter 上，再把虚拟时钟推过 100ms 淡入，收敛到终态。
     */
    private fun ComposeContentTestRule.settleAnimations() {
        repeat(20) {
            shadowOf(Looper.getMainLooper()).idle()
            mainClock.advanceTimeByFrame()
            waitForIdle()
            Thread.sleep(15)
        }
        mainClock.advanceTimeBy(300)
        waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    /**
     * 双拍采样直到连续两次探测截图逐字节相同，才把稳定性当作已达成。
     *
     * 单靠固定帧数推进无法保证 Coil 的异步结果已经落到 painter 上；连续两拍相同说明
     * 当前画面已收敛（crossfade 已完成或仍停留在同一帧），此时再拍基线就不会出现
     * 「同一份代码两次门禁一张一张」的间歇性差异。
     */
    private fun ComposeContentTestRule.captureUntilStable(node: SemanticsNodeInteraction) {
        val probeDir = File("build/roborazzi-probe").apply { mkdirs() }
        val probe = File(probeDir, "settle-probe.png")
        var previousDigest: String? = null
        settleAnimations()
        repeat(MAX_SETTLE_ROUNDS) {
            node.captureRoboImage(file = probe, roborazziOptions = probeOptions)
            val digest = sha256(probe.readBytes())
            if (digest == previousDigest) return
            previousDigest = digest
            settleAnimations()
        }
        error("截图在 $MAX_SETTLE_ROUNDS 轮推进后仍未稳定：Coil 异步加载与虚拟时钟的竞态没有收敛")
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun ComposeContentTestRule.captureComponent(name: String, inDialog: Boolean = false) {
        val node = if (inDialog) onAllNodes(isDialog()).onFirst() else onRoot()
        captureUntilStable(node)
        node.captureRoboImage(
            filePath = "src/test/snapshots/images/component_$name.png",
            roborazziOptions = roborazziOptions,
        )
    }

    fun ComposeContentTestRule.captureScreen(name: String) {
        val node = onRoot()
        captureUntilStable(node)
        node.captureRoboImage(
            filePath = "src/test/snapshots/images/screen_$name.png",
            roborazziOptions = roborazziOptions,
        )
    }
}

/**
 * 截图与预览用的根容器。
 *
 * Robolectric 的 Skia 版不支持 Miuix squircle 使用的 AGSL `RuntimeShader`，绘制阶段会抛
 * `IllegalArgumentException: 'color' is not a valid layout qualifier`（真机不受影响）。
 * 这里关掉 squircle，让所有圆角回落为等值的 `RoundedCornerShape` 渲染；
 * 只为截图布局回归服务，生产运行仍走 squircle。
 */
@Composable
internal fun PreviewScaffold(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSquircleEnabled provides false) {
        ComponentPreview(content)
    }
}
