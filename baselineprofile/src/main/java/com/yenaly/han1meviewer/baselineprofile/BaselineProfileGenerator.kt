package com.yenaly.han1meviewer.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 生成 Han1meViewer 的 Baseline Profile：应用启动 + 首页列表滚动。
 *
 * 结果由 `:app:generateBaselineProfile` 写入
 * `app/src/main/generated/baselineProfiles/baseline-prof.txt`，
 * 随 release 包分发给 ART 做 AOT 预编译。
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupAndHomeScroll() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()

        val width = device.displayWidth
        val height = device.displayHeight
        repeat(3) {
            device.swipe(
                width / 2,
                height * 7 / 10,
                width / 2,
                height * 3 / 10,
                20,
            )
            device.waitForIdle()
        }
    }

    private companion object {
        const val TARGET_PACKAGE = "com.yenaly.han1meviewer"
    }
}
