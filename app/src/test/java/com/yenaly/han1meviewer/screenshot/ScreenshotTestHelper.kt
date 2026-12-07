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
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.skin.UiSkin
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

    /**
     * 加载态截图专用的比对选项：已由调用方传入固定 loadingMessage，收紧为 0% 严格像素比对。
     */
    private val loadingStateOptions = RoborazziOptions()

    private const val MAX_SETTLE_ROUNDS = 6

    @Volatile
    private var imageLoaderInitialized = false

    fun initTestEnvironment() {
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
        AppDataStore.resetForTesting()
        GlobalDialogs.queue.value.map { it.id }.forEach(GlobalDialogs::dismiss)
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

    /** 在每个截图用例结束后取消 AppDataStore 协程并清空全局弹窗队列，防止跨用例泄漏到过期 Looper。 */
    fun tearDownTestEnvironment() {
        GlobalDialogs.queue.value.map { it.id }.forEach(GlobalDialogs::dismiss)
        AppDataStore.resetForTesting()
    }

    /**
     * 在手动虚拟时钟（`mainClock.autoAdvance = false`）下稳定化界面：
     * 排空主线程 Looper、推进初始构图帧并快进虚拟时钟，替代原 `Thread.sleep(15)` 忙等，
     * 结合 Unconfined Coil 调度器与关闭默认逐项动画的列表，确定性收敛到终态。
     */
    internal fun ComposeContentTestRule.settleAnimations(advanceMillis: Long = 350L) {
        shadowOf(Looper.getMainLooper()).idle()
        repeat(3) {
            mainClock.advanceTimeByFrame()
            shadowOf(Looper.getMainLooper()).idle()
        }
        mainClock.advanceTimeBy(advanceMillis)
        shadowOf(Looper.getMainLooper()).idle()
        waitForIdle()
    }

    /**
     * 双拍采样直到连续两次探测截图逐字节相同，才把稳定性当作已达成。
     *
     * 单靠固定帧数推进无法保证异步绘制已经收敛；连续两拍相同说明当前画面已稳定，
     * 避免同一份代码在 record 与 verify 之间出现间歇性像素差异。
     */
    internal fun ComposeContentTestRule.captureUntilStable(
        node: SemanticsNodeInteraction,
        probeFileName: String = "settle-probe.png",
        advanceMillis: Long = 350L,
    ) {
        val probeDir = File("build/roborazzi-probe").apply { mkdirs() }
        val probe = File(probeDir, probeFileName)
        var previousDigest: String? = null
        settleAnimations(advanceMillis = advanceMillis)
        repeat(MAX_SETTLE_ROUNDS) {
            node.captureRoboImage(file = probe, roborazziOptions = probeOptions)
            val digest = sha256(probe.readBytes())
            if (digest == previousDigest) return
            previousDigest = digest
            settleAnimations(advanceMillis = advanceMillis)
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

    fun ComposeContentTestRule.captureCouiScreen(name: String) {
        val node = onRoot()
        captureUntilStable(node, probeFileName = "coui-settle-probe.png")
        node.captureRoboImage(
            filePath = "src/test/snapshots/images/coui_screen_$name.png",
            roborazziOptions = roborazziOptions,
        )
    }

    /**
     * 在固定虚拟时刻单拍一次截图，不做「两拍相同」的稳定性采样。
     *
     * 用于含无限循环动画的页面（加载态的 SittingCatLoadingAnimation、下拉刷新指示器）：
     * 这类画面永远不会「两拍相同」，[captureUntilStable] 会耗尽重试轮次后报错。
     * 本方法的推进步数固定、虚拟时钟可控，动画相位因此可复现；文案由调用方固定传入，
     * 使用 [loadingStateOptions] 进行 0% 阈值严格比对。
     */
    fun ComposeContentTestRule.captureScreenSettled(name: String) {
        settleAnimations()
        onRoot().captureRoboImage(
            filePath = "src/test/snapshots/images/screen_$name.png",
            roborazziOptions = loadingStateOptions,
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
internal fun PreviewScaffold(
    darkTheme: Boolean = false,
    uiSkin: UiSkin = UiSkin.HYPEROS,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSquircleEnabled provides false) {
        ComponentPreview(darkTheme = darkTheme, uiSkin = uiSkin, content = content)
    }
}
