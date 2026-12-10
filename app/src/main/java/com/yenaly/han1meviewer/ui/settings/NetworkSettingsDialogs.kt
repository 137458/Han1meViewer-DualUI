package com.yenaly.han1meviewer.ui.settings

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.EMPTY_STRING
import com.yenaly.han1meviewer.logic.network.HanimeNetwork
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.session.logoutAndPersist
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.InfoDialog
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.util.ext.ActivityManager
import com.yenaly.han1meviewer.util.ext.runAfterUiSettles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text

@SuppressLint("LocalContextGetResourceValueCall")
/** 网络设置页的对话框状态；同一时刻只会出现一个。 */
internal sealed interface NetworkDialog {
    data object DomainRestart : NetworkDialog
    data object HostsRestart : NetworkDialog
    data class CustomHostsValidation(val errors: List<String>) : NetworkDialog
    data object CustomMirrorValidation : NetworkDialog
    data object CustomMirrorWarning : NetworkDialog
    data object DohConflict : NetworkDialog
    data object Socks5Warning : NetworkDialog
    data object ApplyDeepLinks : NetworkDialog
}

@Composable
internal fun NetworkSettingsDialogs(
    dialog: NetworkDialog?,
    onDialogChange: (NetworkDialog?) -> Unit,
    context: Context,
    coroutineScope: CoroutineScope,
    pendingDomainValue: String,
    pendingUseCustomMirrorSite: Boolean,
    pendingCustomMirrorSite: String,
    pendingAppendCustomMirrorPath: Boolean,
    onResetPendingDomain: () -> Unit,
    onResetPendingMirror: () -> Unit,
    onHostsRestartConfirm: () -> Unit,
    onHostsRestartCancel: () -> Unit,
    dohConflictTarget: DohConflictTarget,
    pendingDohEnabled: Boolean,
    pendingDohPreset: String,
    pendingDohCustomUrl: String,
    pendingDohBootstrapIps: String,
    pendingDohTimeoutSeconds: Int,
) {
    val actionNotSupport = stringResource(R.string.action_app_open_by_default_settings_not_support)

    ConfirmDialog(
        visible = dialog is NetworkDialog.DomainRestart,
        title = stringResource(R.string.attention),
        message = stringResource(R.string.domain_change_tips).trimIndent(),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        cancelable = false,
        onConfirm = {
            onDialogChange(null)
            // 等设置落盘后再重启进程，否则新域名可能来不及保存
            coroutineScope.launch {
                AppDataStore.settings.update { s ->
                    s.copy(
                        network = s.network.copy(
                            domainName = pendingDomainValue.ifEmpty { s.network.domainName },
                            selectedBaseUrl = pendingDomainValue.ifEmpty { s.network.selectedBaseUrl },
                            useCustomMirrorSite = pendingUseCustomMirrorSite,
                            customMirrorSite = pendingCustomMirrorSite,
                            appendCustomMirrorPath = pendingAppendCustomMirrorPath,
                        )
                    )
                }
                logoutAndPersist()
                coroutineScope.runAfterUiSettles {
                    ActivityManager.restart(killProcess = true)
                }
            }
        },
        onDismiss = { onResetPendingDomain() },
    )

    if (dialog is NetworkDialog.CustomMirrorValidation) {
        InfoDialog(
            visible = true,
            title = stringResource(R.string.attention),
            message = stringResource(R.string.custom_mirror_site_invalid),
            onConfirm = { onDialogChange(null) },
        )
    }

    ConfirmDialog(
        visible = dialog is NetworkDialog.HostsRestart,
        title = stringResource(R.string.attention),
        message = stringResource(R.string.restart_or_not_working, EMPTY_STRING),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        cancelable = false,
        onConfirm = {
            // 先落盘再重启；取消分支不写盘，设置项显示与实际生效状态一致（T-e-30）
            onHostsRestartConfirm()
            onDialogChange(null)
            coroutineScope.runAfterUiSettles {
                ActivityManager.restart(killProcess = true)
            }
        },
        onDismiss = {
            onHostsRestartCancel()
            onDialogChange(null)
        },
    )

    val validationErrors = dialog as? NetworkDialog.CustomHostsValidation
    if (validationErrors != null) {
        InfoDialog(
            visible = true,
            title = stringResource(R.string.attention),
            message = validationErrors.errors.joinToString("\n"),
            onConfirm = { onDialogChange(null) },
        )
    }

    ConfirmDialog(
        visible = dialog is NetworkDialog.CustomMirrorWarning,
        title = stringResource(R.string.attention),
        message = stringResource(R.string.custom_mirror_site_warning),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        cancelable = false,
        onConfirm = {
            onDialogChange(null)
            onDialogChange(NetworkDialog.DomainRestart)
        },
        onDismiss = { onResetPendingMirror() },
    )

    ConfirmDialog(
        visible = dialog is NetworkDialog.DohConflict,
        title = stringResource(R.string.attention),
        message = stringResource(R.string.doh_conflict_message),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        cancelable = false,
        onConfirm = {
            when (dohConflictTarget) {
                DohConflictTarget.EnableDoH -> saveDohSettings(
                    pendingDohEnabled, pendingDohPreset, pendingDohCustomUrl,
                    pendingDohBootstrapIps, pendingDohTimeoutSeconds,
                ) { it.copy(useBuiltInHosts = false) }

                DohConflictTarget.EnableBuiltInHosts -> AppDataStore.settings.set {
                    it.copy(network = it.network.copy(useDoH = false, useBuiltInHosts = true))
                }
            }
            onDialogChange(null)
            HanimeNetwork.rebuildNetwork()
        },
        onDismiss = { onDialogChange(null) },
    )

    if (dialog is NetworkDialog.Socks5Warning) {
        InfoDialog(
            visible = true,
            title = stringResource(R.string.warning),
            message = stringResource(R.string.mpv_socks5_warning),
            onConfirm = { onDialogChange(null) },
        )
    }

    if (dialog is NetworkDialog.ApplyDeepLinks) {
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.apply_deep_links),
            message = null,
            confirmText = stringResource(R.string.go_to_settings),
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onDialogChange(null) },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.apply_deep_links_summary))
                    Text(stringResource(R.string.apply_deep_links_tips))
                    Image(
                        painter = painterResource(R.drawable.apply_deep_links),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            onConfirm = {
                onDialogChange(null)
                try {
                    val intent = Intent().apply {
                        action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS
                        } else {
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                        }
                        addCategory(Intent.CATEGORY_DEFAULT)
                        data = "package:${context.packageName}".toUri()
                        flags = Intent.FLAG_ACTIVITY_NO_HISTORY or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    GlobalToasts.show(actionNotSupport, level = GlobalToasts.ToastLevel.WARNING)
                    e.printStackTrace()
                }
            },
        )
    }
}
