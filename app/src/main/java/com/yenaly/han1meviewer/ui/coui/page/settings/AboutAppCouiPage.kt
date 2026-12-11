// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.settings.AboutAppRoute
import com.yenaly.han1meviewer.ui.navigation.settings.LocalSettingsContentPadding
import com.yenaly.han1meviewer.ui.settings.screen.AboutAppScreen

/**
 * 关于页（ColorOS 版）。
 *
 * 走 B 路线：关于页是版本号、开源许可、反馈入口组成的静态长页，内部排版与
 * HyperOS 组件深度耦合（20KB，含多处链接与图标），全量重写只会丢内容；
 * 因此保留 HyperOS 无状态内容，仅把顶栏与页面底色换成 COUI 外壳。
 */
@Composable
fun CouiAboutAppScreen(key: AboutAppRoute) {
    val navigator = rememberCouiNavigator()
    CouiScaffold(
        title = stringResource(R.string.about),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CompositionLocalProvider(LocalSettingsContentPadding provides padding) {
            CouiAboutAppContent()
        }
    }
}

/** 无状态关于页内容：没有可变参数，直接复用 HyperOS 版本。 */
@Composable
fun CouiAboutAppContent(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        AboutAppScreen()
    }
}
