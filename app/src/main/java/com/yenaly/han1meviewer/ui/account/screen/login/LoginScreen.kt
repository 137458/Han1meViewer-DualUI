package com.yenaly.han1meviewer.ui.account.screen.login

import android.webkit.WebView
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 登录页（独立 Activity）。
 *
 * 页面壳按皮肤分派：HyperOS 用 [HanimeScaffold]，ColorOS 用 [CouiScaffold]。正文（WebView 与
 * 下拉刷新）两皮肤共用，登录生命周期、Cookie 写入与扫码回传都在 Activity 侧，不受壳层影响。
 *
 * 「扫码获取 Cookie」在 HyperOS 下是右下角浮动按钮；COUI 没有 FAB 组件，其 Scaffold 的 FAB 槽位
 * 也不做定位（由宿主自行摆放），因此 ColorOS 下改为顶栏动作按钮，交互语义不变。
 */
@Composable
fun LoginScreen(
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onShowLoginDialog: () -> Unit,
    onOpenQrScanner: () -> Unit,
    webViewFactory: () -> WebView,
) {
    val title = stringResource(R.string.login)
    if (LocalUiSkin.current == UiSkin.COLOROS) {
        CouiScaffold(
            title = title,
            onBack = onBack,
            actions = {
                CouiTopBarAction(
                    iconRes = R.drawable.ic_baseline_scan_24,
                    contentDescription = stringResource(R.string.scan_for_cookies),
                    onClick = onOpenQrScanner,
                )
            },
        ) { paddingValues ->
            LoginWebViewContent(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                webViewFactory = webViewFactory,
                paddingValues = paddingValues,
            )
        }
    } else {
        HanimeScaffold(
            title = title,
            onBack = onBack,
            floatingActionButton = {
                Button(onClick = onOpenQrScanner) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_scan_24),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.scan_for_cookies))
                }
            },
        ) { paddingValues ->
            LoginWebViewContent(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                webViewFactory = webViewFactory,
                paddingValues = paddingValues,
            )
        }
    }
}

/** 登录 WebView 正文：两皮肤共用，内边距由所属页面壳下发。 */
@Composable
private fun LoginWebViewContent(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    webViewFactory: () -> WebView,
    paddingValues: PaddingValues,
) {
    HanimePullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
    ) {
        AndroidView(
            factory = { webViewFactory() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun LoginDialog(
    isLoggingIn: Boolean,
    onDismiss: () -> Unit,
    onLogin: (username: String, password: String) -> Unit,
) {
    TextInputDialog(
        visible = true,
        title = stringResource(R.string.try_login_here),
        fields = listOf(
            TextInputField(
                label = stringResource(R.string.email),
                keyboardType = KeyboardType.Email,
            ),
            TextInputField(
                label = stringResource(R.string.password),
                isPassword = true,
            ),
        ),
        confirmText = stringResource(R.string.login),
        dismissText = stringResource(R.string.cancel),
        enabled = !isLoggingIn,
        confirmEnabled = { it[0].isNotBlank() && it[1].isNotBlank() },
        onDismiss = onDismiss,
        onConfirm = { onLogin(it[0], it[1]) },
    )
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    val context = LocalContext.current
    ComponentPreview {
        LoginScreen(
            isRefreshing = true,
            onBack = {},
            onRefresh = {},
            onShowLoginDialog = {},
            onOpenQrScanner = {},
            webViewFactory = {
                WebView(context).apply {
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginDialogPreview() {
    ComponentPreview {
        LoginDialog(
            isLoggingIn = false,
            onDismiss = {},
            onLogin = { _, _ -> },
        )
    }
}
