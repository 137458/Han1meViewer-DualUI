package com.yenaly.han1meviewer.ui.account.screen.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.dialog.InfoDialog
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.coui.component.CouiButton
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTextField
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 手动输入 / 扫码回填 Cookies 页（独立 Activity）。
 *
 * 页面壳按皮肤分派：HyperOS 用 [HanimeScaffold]，ColorOS 用 [CouiScaffold]。输入框与提交按钮
 * 在 ColorOS 下换成 COUI 组件（[CouiTextField] / [CouiButton]），回传逻辑与长度门槛两皮肤一致。
 */
@Composable
fun ManualInputCookiesScreen(
    onBack: () -> Unit,
    onCookieScanned: (String) -> Unit,
) {
    val title = stringResource(R.string.title_activity_qrcode_scanner)
    if (LocalUiSkin.current == UiSkin.COLOROS) {
        CouiScaffold(title = title, onBack = onBack) { innerPadding ->
            ScanCookieContent(innerPadding, onCookieScanned, colorOs = true)
        }
    } else {
        HanimeScaffold(title = title, onBack = onBack) { innerPadding ->
            ScanCookieContent(innerPadding, onCookieScanned, colorOs = false)
        }
    }
}

@Composable
private fun ScanCookieContent(
    innerPadding: PaddingValues,
    onCookieScanned: (String) -> Unit,
    colorOs: Boolean,
) {
    // 已粘贴的内容要能扛住旋转 / 分屏重建，否则用户得重新去网页复制一遍（T-e-28）
    val scannedText = rememberSaveable { mutableStateOf("") }
    var guideVisible by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
    ) {
        if (guideVisible) {
            CookieGuideDialog { guideVisible = false }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                // 键盘弹出时可视区收缩，交由外层 imePadding 让出高度、内容可滚动到提交按钮（T-e-14）
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            if (colorOs) {
                CouiTextField(
                    value = scannedText.value,
                    onValueChange = { scannedText.value = it },
                    placeholder = stringResource(R.string.cookies_label),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp),
                    singleLine = false,
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 20),
                )
            } else {
                val cookieState = rememberSyncedTextFieldState(scannedText.value) { scannedText.value = it }
                TextField(
                    state = cookieState,
                    label = stringResource(R.string.cookies_label),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 300.dp),
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 20),
                )
            }
            // 提交门槛（>100 字元）此前没有任何说明，短 Cookies 只会让按钮无声灰掉（T-e-28）
            Text(
                text = stringResource(
                    R.string.download_audit_cookie_length_hint,
                    scannedText.value.length,
                ),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            val submit = {
                if (scannedText.value.isNotEmpty() && scannedText.value.length >= 100) {
                    onCookieScanned(scannedText.value)
                }
            }
            if (colorOs) {
                CouiButton(
                    text = stringResource(R.string.confirm),
                    onClick = submit,
                    modifier = Modifier.align(Alignment.End),
                    enabled = scannedText.value.length > 100,
                )
            } else {
                Button(
                    enabled = scannedText.value.length > 100,
                    onClick = submit,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.confirm),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}

@Composable
private fun CookieGuideDialog(onDismiss: () -> Unit) {
    InfoDialog(
        visible = true,
        title = stringResource(R.string.cookies_import_title),
        confirmText = stringResource(R.string.cookies_import_dismiss),
        onConfirm = onDismiss,
        content = {
            Column {
                Text(text = stringResource(R.string.import_cookies_intro))
                Spacer(modifier = Modifier.height(8.dp))
                Image(
                    painter = painterResource(R.drawable.cookies_intro1),
                    contentDescription = stringResource(R.string.cookies_import_desc),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(currentSkinShapes().smallCorner)),
                    contentScale = ContentScale.FillWidth,
                )
            }
        },
    )
}
