package com.yenaly.han1meviewer.ui.account.screen.login

import android.webkit.WebView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Cloudflare 验证页（独立 Activity）。
 *
 * 页面壳按皮肤分派：HyperOS 用 [HanimeScaffold]，ColorOS 用 [CouiScaffold]。WebView 正文与
 * 进度条 / 提示卡两皮肤共用，验证流程与 Cookie 写回都在 Activity 侧，不受壳层影响。
 */
@Composable
fun CloudflareScreen(
    progress: Int,
    tipText: String,
    onClose: () -> Unit,
    webViewFactory: () -> WebView,
) {
    val title = stringResource(R.string.complete_cloudflare_verification)
    if (LocalUiSkin.current == UiSkin.COLOROS) {
        CouiScaffold(title = title, onBack = onClose) { paddingValues ->
            CloudflareWebViewContent(
                progress = progress,
                tipText = tipText,
                webViewFactory = webViewFactory,
                paddingValues = paddingValues,
            )
        }
    } else {
        HanimeScaffold(title = title, onBack = onClose) { paddingValues ->
            CloudflareWebViewContent(
                progress = progress,
                tipText = tipText,
                webViewFactory = webViewFactory,
                paddingValues = paddingValues,
            )
        }
    }
}

/** 验证 WebView 正文：两皮肤共用，内边距由所属页面壳下发。 */
@Composable
private fun CloudflareWebViewContent(
    progress: Int,
    tipText: String,
    webViewFactory: () -> WebView,
    paddingValues: PaddingValues,
) {
    // WebView 没有 contentPadding，内容根直接承接页面壳的内边距：顶部让出状态栏与
    // 顶栏，底部让出导航栏 / 手势条，底部提示卡才不会落进去。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
    ) {
        AndroidView(
            factory = { webViewFactory() },
            modifier = Modifier.fillMaxSize(),
        )

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            )
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            insideMargin = PaddingValues(12.dp),
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.errorContainer,
                contentColor = MiuixTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Text(
                text = tipText,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CloudflareScreenPreview() {
    val context = LocalContext.current
    ComponentPreview {
        CloudflareScreen(
            progress = 40,
            tipText = "提示文本",
            onClose = {},
            webViewFactory = {
                WebView(context).apply {
                }
            },
        )
    }
}
