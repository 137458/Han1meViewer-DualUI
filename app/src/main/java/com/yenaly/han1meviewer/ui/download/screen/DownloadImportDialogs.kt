package com.yenaly.han1meviewer.ui.download.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.rememberDismissProofShow
import com.yenaly.han1meviewer.ui.coui.component.CouiLoadingDialog
import com.yenaly.han1meviewer.ui.download.viewmodel.DownloadViewModel
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.util.file.SafFileManager
import com.yenaly.han1meviewer.util.file.SafFileManager.ImportFailureReason
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 导入已下载影片的不可取消进度弹窗，HyperOS 与 COUI 页面共用。
 *
 * 窗口按皮肤分派：HyperOS 用 Miuix [WindowDialog]（确定进度条 + 文件名），ColorOS 用 COUI
 * [CouiLoadingDialog]。库的加载弹窗只有转圈与单行文案，没有确定进度形态，因此 ColorOS 分支把
 * 计数与百分比折进提示行，两个分支的进度口径一致（T-F-14）。
 */
@Composable
fun DownloadImportProgressDialog(progress: DownloadViewModel.ImportState.Running) {
    val percent = if (progress.total > 0) progress.imported * 100 / progress.total else 0
    val progressText = stringResource(R.string.import_progress_format)
        .format(progress.imported, progress.total, percent)

    if (LocalUiSkin.current == UiSkin.COLOROS) {
        // 不可取消：不下发 onDismissRequest，返回键与外部点击都不会关闭窗口
        CouiLoadingDialog(visible = true, message = progressText)
        return
    }

    val show = rememberDismissProofShow()
    WindowDialog(
        show = show.value,
        title = stringResource(R.string.read_download_dir_title),
        // 不可取消：拒绝返回手势时先隐藏再显示，让库重置手势进度（T-00-P0）
        onDismissRequest = { show.value = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(R.string.reading_download_dir))
            progress.currentName?.let { name ->
                Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LinearProgressIndicator(
                progress = {
                    if (progress.total > 0) progress.imported.toFloat() / progress.total else 0f
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(text = progressText)
        }
    }
}

/** 导入结果明细弹窗，HyperOS 与 COUI 页面共用同一内容布局。 */
@Composable
fun DownloadImportResultDialog(
    result: SafFileManager.ImportResult,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.import_result_title),
        message = null,
        confirmText = stringResource(R.string.ok),
        dismissText = null,
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        cancelable = true,
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(stringResource(R.string.import_success_count, result.successCount))
                if (result.failureCount > 0) {
                    Text(stringResource(R.string.import_fail_count, result.failureCount))
                    for (failure in result.failures) {
                        val reasonText = when (failure.reason) {
                            ImportFailureReason.INVALID_FOLDER_NAME ->
                                stringResource(R.string.import_fail_reason_invalid_name)

                            ImportFailureReason.MISSING_INFO_JSON ->
                                stringResource(R.string.import_fail_reason_missing_info)

                            ImportFailureReason.IMPORT_EXCEPTION ->
                                stringResource(R.string.import_fail_reason_exception)
                        }
                        Text("• ${failure.name}（$reasonText）")
                    }
                    Text(stringResource(R.string.import_fail_suggestion))
                }
            }
        },
    )
}
