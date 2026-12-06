// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.screenshot

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.coui.component.CouiBarItem
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiFloatingBar
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.page.settings.CouiDownloadSettingsContent
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsUiState
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.min

/** 循环轮数：每轮把皮肤切到 [SKIN_ORDER] 里的每一种。 */
private const val ROUNDS = 20

/** 截图落盘目录（相对 app 模块构建目录）。 */
private const val LOOP_DIR = "build/coui-skin-loop"

/** 帧内稳定化参数：3 帧排空 + 500ms 虚拟时钟。 */
private const val SETTLE_FRAMES = 3
private const val SETTLE_MILLIS = 500L

/** 单轮截图最多采样次数。 */
private const val MAX_CAPTURE_ATTEMPTS = 4

/** 组合初始值；与切换后写入的值不同，状态被重置时断言能区分出来。 */
private const val INITIAL_INLINE_TEXT = "初始状态"
private const val INITIAL_FIELD_TEXT = "输入框初始值"

/** 切换前写入的目标值。 */
private const val SET_INLINE_TEXT = "皮肤切换前"
private const val SET_FIELD_TEXT = "皮肤切换前"
private const val SET_SAVEABLE_COUNT = 5

private val SKIN_ORDER = listOf(UiSkin.HYPEROS, UiSkin.COLOROS)

/** 截图必须落盘比对，不能依赖 gradle 的 record/verify 任务开关。 */
private val RECORD_OPTIONS = RoborazziOptions(taskType = RoborazziTaskType.Record)

/**
 * P4H-2：20 次皮肤热切换自动化回归（JVM 截图，不接设备）。
 *
 * 三条断言：20 轮切换不崩且每轮皮肤确实传播到组合树；同类皮肤各轮截图与第 1 轮逐字节相同
 * （无残色/残留状态）；跨 20 次切换后 `remember` / `rememberSaveable` / `TextFieldState`
 * 仍保留切换前写入的值（状态未丢失）。
 *
 * ## 为什么固定 sdk 33 而不是 34
 *
 * COUI-Kit 从 API 34 起走玻璃/浮动材质分支（`ChipTabRow`、`NavigationBar`、`TopAppBarButton`），
 * 这些分支由 `android.graphics.RuntimeShader` 的 `layout(color)` 着色器驱动：lib-coui 的
 * `CouiFloatingShader`、`CouiMetaballRenderer`、`CouiMaterial`、`CouiGradientBlur` 都声明
 * `layout(color) uniform half4 ...`，而 `CouiScaffold` 的顶栏在 API 33 起也会创建同样的着色器。
 * Robolectric 的 Skia 后端不接受该布局限定符（本仓库 `ScreenshotTestHelper` /
 * `SkinScreenshotHarness` 已因同一限制在截图环境关闭 Miuix squircle），着色器在构造期即抛
 * `IllegalArgumentException: 'color' is not a valid layout qualifier`，因此 sdk 34 的玻璃分支
 * 在 JVM 截图里无法渲染。
 *
 * 本用例固定在 sdk 33：`CouiChipRow` 与 `CouiFloatingBar` 走主源码内的实心胶囊降级分支
 * （`CouiChipRowFlat` / `CouiFloatingBarFlat`，也是 API &lt; 34 真机路径），皮肤令牌、
 * 组合树与截图链路全部是真实业务代码，没有测试专用分支。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class CouiSkinSwitchLoopTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
        composeRule.mainClock.autoAdvance = false
    }

    /** 断言 1：20 轮 HYPEROS / COLOROS 交替热切换不崩，且每轮皮肤都传播到组合树并真的完成绘制。 */
    @Test
    fun hot_switch_20_rounds_renders_without_crash() {
        runSkinLoop(captureEachRound = true) { round, skin, bytes ->
            assertTrue(
                "第 $round 轮 ${skin.key} 截图没有产出像素（$LOOP_DIR 下的文件为空）",
                bytes.isNotEmpty(),
            )
        }
    }

    /** 断言 2：同类皮肤第 2..20 轮截图与第 1 轮逐字节相同（无残色、无残留状态）。 */
    @Test
    fun each_round_matches_first_round_per_skin() {
        val baselines = mutableMapOf<UiSkin, ByteArray>()
        runSkinLoop(captureEachRound = true) { round, skin, bytes ->
            val baseline = baselines[skin]
            if (baseline == null) {
                baselines[skin] = bytes
            } else {
                val diff = firstDifferenceIndex(baseline, bytes)
                assertArrayEquals(
                    "第 $round 轮 ${skin.key} 截图与第 1 轮不一致" +
                        "（首个差异下标 $diff，基线 ${baseline.size} 字节 / 本轮 ${bytes.size} 字节）",
                    baseline,
                    bytes,
                )
            }
        }
        assertEquals("两种皮肤都应有基线截图", SKIN_ORDER.toSet(), baselines.keys)
    }

    /** 断言 3：20 次切换后，组合内持有的状态仍等于切换前写入的值。 */
    @Test
    fun state_survives_20_hot_switches() {
        val probe = runSkinLoop(captureEachRound = false) { _, _, _ -> }
        assertEquals(
            "跨 20 次切换后 remember { mutableStateOf } 被重置",
            SET_INLINE_TEXT,
            probe.inlineText.requireProbe("inlineText").value,
        )
        assertEquals(
            "跨 20 次切换后 rememberSaveable 计数被重置",
            SET_SAVEABLE_COUNT,
            probe.saveableCount.requireProbe("saveableCount").intValue,
        )
        assertEquals(
            "跨 20 次切换后 TextFieldState 文本被重置",
            SET_FIELD_TEXT,
            probe.textFieldState.requireProbe("textFieldState").text.toString(),
        )
    }

    /**
     * 装载一次组合，写入探针初值后循环 [ROUNDS] 轮，每轮依次切到 [SKIN_ORDER] 里的每种皮肤。
     *
     * 每轮切换后都断言 `LocalUiSkin` 的新值确实传到了内容树（[SkinLoopProbe.observedSkin]），
     * 这是"切换生效"的业务断言，而不是"没抛异常"。
     */
    private fun runSkinLoop(
        captureEachRound: Boolean,
        onRoundCaptured: (round: Int, skin: UiSkin, bytes: ByteArray) -> Unit,
    ): SkinLoopProbe {
        val probe = SkinLoopProbe()
        val skinState = mutableStateOf(UiSkin.HYPEROS)
        composeRule.setContent {
            SkinHarness(skin = skinState.value) {
                SkinSwitchLoopContent(probe)
            }
        }
        settle()
        applyProbeValues(probe)
        settle()

        for (round in 1..ROUNDS) {
            for (skin in SKIN_ORDER) {
                skinState.value = skin
                settle()
                assertEquals(
                    "第 $round 轮切到 ${skin.key} 后没有传播到组合树",
                    skin,
                    probe.observedSkin,
                )
                val bytes = if (captureEachRound) captureStable(round, skin) else ByteArray(0)
                onRoundCaptured(round, skin, bytes)
            }
        }
        return probe
    }

    /** 把探针状态改成"切换前"的目标值；若状态被重置，上面的断言会看到组合初值。 */
    private fun applyProbeValues(probe: SkinLoopProbe) {
        probe.inlineText.requireProbe("inlineText").value = SET_INLINE_TEXT
        probe.saveableCount.requireProbe("saveableCount").intValue = SET_SAVEABLE_COUNT
        probe.textFieldState.requireProbe("textFieldState").edit { replace(0, length, SET_FIELD_TEXT) }
    }

    /**
     * 连续采样直到两次截图逐字节相同，再返回收敛后的字节。
     *
     * 帧内收敛只保证"这一轮画面已经稳定"；真正的残色/残留状态是**轮次之间**的差异，
     * 收敛后的画面与第 1 轮不同时断言仍会失败，不会被稳定化掩盖。
     */
    private fun captureStable(round: Int, skin: UiSkin): ByteArray {
        val directory = File(LOOP_DIR).apply { mkdirs() }
        val target = File(directory, "%02d-%s.png".format(round, skin.key))
        var previous: ByteArray? = null
        repeat(MAX_CAPTURE_ATTEMPTS) {
            settle()
            composeRule.onRoot().captureRoboImage(file = target, roborazziOptions = RECORD_OPTIONS)
            val bytes = target.readBytes()
            if (previous != null && bytes.contentEquals(previous)) return bytes
            previous = bytes
        }
        error("第 $round 轮 ${skin.key} 截图在 $MAX_CAPTURE_ATTEMPTS 次采样后仍未收敛：${target.path}")
    }

    /**
     * 手动虚拟时钟下的稳定化：排空主线程队列 + 走帧，再把虚拟时钟推过常见短动画。
     *
     * 与 [ScreenshotTestHelper] 内的同名逻辑等价（那里是 private）；本用例的代表屏不含
     * 无限动画（加载态的环形指示器是无限动画，故未选入代表屏），固定帧数即可收敛。
     */
    private fun settle() {
        repeat(SETTLE_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
            shadowOf(Looper.getMainLooper()).idle()
        }
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeRule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun firstDifferenceIndex(expected: ByteArray, actual: ByteArray): Int {
        val limit = min(expected.size, actual.size)
        for (index in 0 until limit) {
            if (expected[index] != actual[index]) return index
        }
        return if (expected.size == actual.size) -1 else limit
    }
}

/** 从组合内取回的状态引用；全部由 [SkinSwitchLoopContent] 在首次组合时写入。 */
private class SkinLoopProbe {
    var inlineText: MutableState<String>? = null
    var saveableCount: MutableIntState? = null
    var textFieldState: TextFieldState? = null
    var observedSkin: UiSkin? = null
}

private fun <T : Any> T?.requireProbe(name: String): T =
    checkNotNull(this) { "探针 $name 未在组合时写入：内容树可能根本没有构图" }

/**
 * 每次皮肤切换都参与重组的代表屏：皮肤探针 + 分类栏 + 卡片 + 三态宿主 + 真实页面 + 悬浮条，
 * 另带三个跨切换存活的状态。
 *
 * 皮肤探针直接读 [LocalUiSkin]：两套皮肤的胶囊文案因此不同，切换若没有真正传播到组合树，
 * 截图比对也不会暴露问题——这里让"切换生效"同时能被截图佐证。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SkinSwitchLoopContent(probe: SkinLoopProbe) {
    val skin = LocalUiSkin.current
    val inlineText = remember { mutableStateOf(INITIAL_INLINE_TEXT) }
    val saveableCount = rememberSaveable { mutableIntStateOf(0) }
    val fieldState = remember { TextFieldState(INITIAL_FIELD_TEXT) }
    SideEffect {
        probe.inlineText = inlineText
        probe.saveableCount = saveableCount
        probe.textFieldState = fieldState
        probe.observedSkin = skin
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiTag(
                text = if (skin == UiSkin.HYPEROS) "HYPEROS 皮肤" else "COLOROS 皮肤",
                selected = true,
            )
            Spacer(Modifier.width(8.dp))
            CouiTag(text = "状态探针")
        }

        CouiChipRow(
            items = listOf("最近更新", "热门排行", "我的收藏"),
            selectedIndex = 1,
            onSelect = {},
            modifier = Modifier.fillMaxWidth(),
        )

        CouiCard(modifier = Modifier.fillMaxWidth()) {
            Text(text = "皮肤热切换循环用例", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "20 轮 HYPEROS / COLOROS 交替渲染",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                state = fieldState,
                modifier = Modifier.weight(1f).height(36.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "计数 ${saveableCount.intValue}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.width(8.dp))
            Text(text = inlineText.value, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(4.dp))

        // 三态宿主：内容 / 空 / 错误。
        // 加载态（CouiLoadingState）带无限循环动画，跨轮次无法逐字节复现，故不作为代表屏。
        Row(
            modifier = Modifier.fillMaxWidth().height(112.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                CouiPageStateHost<Int>(
                    state = PageState.Success(1),
                    emptyHint = "空态",
                    content = {
                        CouiCard(modifier = Modifier.fillMaxWidth()) {
                            Text(text = "内容态", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                CouiPageStateHost<Int>(
                    state = PageState.Empty,
                    emptyHint = "空态",
                    content = {},
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                CouiPageStateHost<Int>(
                    state = PageState.Error(RuntimeException("加载失败")),
                    emptyHint = "空态",
                    content = {},
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // 真实页面：ColorOS 下载设置内容。无状态入口，固定 UiState 保证跨轮次确定。
        Box(Modifier.weight(1f).fillMaxWidth()) {
            CouiDownloadSettingsContent(
                state = DownloadSettingsUiState(
                    downloadPathSummary = "内部存储/Download",
                    downloadCountLimit = 3,
                    downloadCountLimitSummary = "3 个",
                    downloadSpeedLimitIndex = 2,
                    downloadSpeedLimitSummary = "不限速",
                    downloadAutoGroup = true,
                    collapseDownloadedGroup = false,
                ),
                maxDownloadCountLimit = 5,
                maxDownloadSpeedLimitIndex = 3,
                onOpenDownloadPath = {},
                onRestoreDefaultPath = {},
                onImportDownloadedFiles = {},
                onDownloadCountLimitChange = {},
                onDownloadSpeedLimitChange = {},
                onDownloadAutoGroupChange = {},
                onCollapseDownloadedGroupChange = {},
            )
        }

        CouiFloatingBar(
            items = listOf(
                CouiBarItem(key = "home", label = "首页", icon = Icons.Rounded.Home),
                CouiBarItem(key = "search", label = "搜索", icon = Icons.Rounded.Search),
                CouiBarItem(key = "settings", label = "设置", icon = Icons.Rounded.Settings),
            ),
            selectedKey = "home",
            onSelect = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
