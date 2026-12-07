// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.account

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.HANIME_BASE_URL
import com.yenaly.han1meviewer.logic.model.UserAccount
import com.yenaly.han1meviewer.logic.model.UserAccountAction
import com.yenaly.han1meviewer.logic.model.UserAccountSubmittingState
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.account.viewmodel.UserAccountViewModel
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingRow
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.AccountRoute
import com.yenaly.han1meviewer.ui.navigation.AvatarCropRoute
import com.yenaly.han1meviewer.util.ext.browse
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.net.pickVisualMedia
import kotlinx.coroutines.launch
import java.io.File
import top.yukonga.miuix.kmp.basic.TextField

/**
 * 账号页 ColorOS 入口。
 *
 * 复用 [UserAccountViewModel]；页面结构按 COUI 设置页重排（账号卡片 + 资料分组 + 安全分组），
 * 头像裁剪结果经 [CouiAvatarCropBridge] 回到本页后立即上传。
 */
@Composable
fun CouiAccountScreen(key: AccountRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    val navigator = rememberCouiNavigator()
    val viewModel: UserAccountViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()

    val state by viewModel.accountState.collectAsStateWithLifecycle()
    val submittingState by viewModel.submittingState.collectAsStateWithLifecycle()
    val croppedAvatarPath by CouiAvatarCropBridge.pendingResult.collectAsStateWithLifecycle()

    val modifyFailed = stringResource(R.string.modify_failed)
    val modifySuccess = stringResource(R.string.modify_success)

    LaunchedEffect(Unit) { viewModel.loadAccount() }

    LaunchedEffect(croppedAvatarPath) {
        val path = croppedAvatarPath ?: return@LaunchedEffect
        viewModel.updateAvatar(File(path))
        CouiAvatarCropBridge.consume()
    }

    LaunchedEffect(viewModel, modifyFailed, modifySuccess) {
        viewModel.actionFlow.collect { event ->
            when (event.state) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Error -> GlobalToasts.show(
                    event.state.throwable.message ?: modifyFailed,
                    level = GlobalToasts.ToastLevel.ERROR,
                )

                is PageState.Success -> {
                    when (event.action) {
                        UserAccountAction.ProfileUpdated,
                        UserAccountAction.AvatarUpdated -> activity?.viewModel?.getHomePage()

                        UserAccountAction.PasswordUpdated -> Unit
                    }
                    GlobalToasts.show(modifySuccess, level = GlobalToasts.ToastLevel.SUCCESS)
                }

                PageState.Loading -> Unit
            }
        }
    }

    val onPickAvatar: () -> Unit = {
        scope.launch {
            val pickedUri = context.pickVisualMedia(ActivityResultContracts.PickVisualMedia.ImageOnly)
            if (pickedUri != null) {
                navigator?.navigateSafely(AvatarCropRoute(pickedUri.toString()))
            }
        }
    }

    CouiScaffold(
        title = stringResource(R.string.my_account),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiPageStateHost(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            emptyHint = stringResource(R.string.not_logged_in_currently),
            loadingMessage = stringResource(R.string.loading),
            onRetry = { viewModel.loadAccount(forceReload = true) },
        ) { account ->
            CouiAccountContent(
                account = account,
                submittingState = submittingState,
                onUpdateProfile = viewModel::updateProfile,
                onUpdatePassword = viewModel::updatePassword,
                onPickAvatar = onPickAvatar,
                onLogout = { activity?.requestLogout(closeCurrentPageOnConfirm = true) },
            )
        }
    }
}

/** 密码掩码：逐字替换为圆点，长度不变。 */
private val CouiPasswordMask = OutputTransformation {
    for (index in 0 until length) {
        replace(index, index + 1, "•")
    }
}

/**
 * 账号页无状态内容：账号卡片 + 资料编辑 + 修改密码 + 退出登录。
 *
 * 文本输入沿用 Miuix TextField（COUI-Kit 无通用输入框组件），其余容器与文案均走 COUI。
 *
 * @param account 账号信息
 * @param submittingState 提交状态（决定按钮可用性与文案）
 * @param onUpdateProfile 更新用户名
 * @param onUpdatePassword 更新密码（旧、新、确认）
 * @param onPickAvatar 选择新头像（进入裁剪）
 * @param onLogout 退出登录
 */
@Composable
fun CouiAccountContent(
    account: UserAccount,
    submittingState: UserAccountSubmittingState,
    onUpdateProfile: (String) -> Unit,
    onUpdatePassword: (String, String, String) -> Unit,
    onPickAvatar: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = CouiTheme.colorScheme
    val scrollState = rememberScrollState()

    val nameState = rememberTextFieldState(initialText = account.username)
    LaunchedEffect(account.username) {
        if (nameState.text.toString() != account.username) {
            nameState.setTextAndPlaceCursorAtEnd(account.username)
        }
    }
    var nameEditing by rememberSaveable { mutableStateOf(false) }
    var passwordOpen by rememberSaveable { mutableStateOf(false) }
    val oldPasswordState = rememberTextFieldState()
    val newPasswordState = rememberTextFieldState()
    val newPasswordConfirmState = rememberTextFieldState()

    val isUpdatingProfile = submittingState == UserAccountSubmittingState.UpdatingProfile
    val isUpdatingPassword = submittingState == UserAccountSubmittingState.UpdatingPassword
    val isUpdatingAvatar = submittingState == UserAccountSubmittingState.UpdatingAvatar
    val isSubmitting = submittingState != UserAccountSubmittingState.Idle
    val passwordNotMatch = stringResource(R.string.password_not_match)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = CouiDimens.Space16),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
    ) {
        CouiCard(modifier = Modifier.fillMaxWidth().padding(top = CouiDimens.Space8)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    AsyncImage(
                        model = account.avatarUrl,
                        contentDescription = account.username,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.bg_default_header),
                        fallback = painterResource(R.drawable.bg_default_header),
                        error = painterResource(R.drawable.bg_default_header),
                    )
                    if (isUpdatingAvatar) {
                        CouiTag(text = stringResource(R.string.updating), selected = false)
                    } else {
                        CouiTag(
                            text = stringResource(R.string.change_avatar),
                            selected = true,
                            onClick = onPickAvatar,
                        )
                    }
                }
                Spacer(Modifier.height(CouiDimens.Space12))
                Text(
                    text = account.username,
                    kind = CouiTextKind.ItemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(CouiDimens.Space4))
                Text(
                    text = "@" + account.userId,
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.accent,
                )
                Spacer(Modifier.height(CouiDimens.Space6))
                Text(
                    text = stringResource(
                        R.string.account_stats_summary,
                        account.subscriberCount,
                        account.videoCount,
                    ),
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                )
                if (!account.joinedLabel.isNullOrBlank()) {
                    Spacer(Modifier.height(CouiDimens.Space2))
                    Text(
                        text = account.joinedLabel,
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }

        CouiSettingGroup(title = stringResource(R.string.edit_profile)) {
            CouiSettingRow(
                title = stringResource(R.string.username),
                summary = account.username,
                onClick = { nameEditing = !nameEditing },
            )
            if (nameEditing) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space8),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                ) {
                    TextField(
                        state = nameState,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.username),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                        CouiTag(
                            text = if (isUpdatingProfile) {
                                stringResource(R.string.updating)
                            } else {
                                stringResource(R.string.update_profile)
                            },
                            selected = true,
                            onClick = if (!isSubmitting && nameState.text.isNotBlank()) {
                                {
                                    onUpdateProfile(nameState.text.toString().trim())
                                    nameEditing = false
                                }
                            } else {
                                null
                            },
                        )
                        CouiTag(
                            text = stringResource(R.string.cancel),
                            selected = false,
                            onClick = {
                                nameState.setTextAndPlaceCursorAtEnd(account.username)
                                nameEditing = false
                            },
                        )
                    }
                }
            }
            CouiSettingRow(
                title = stringResource(R.string.email),
                summary = account.email,
            )
            CouiSettingRow(
                title = stringResource(R.string.forgot_password),
                onClick = { context.browse(HANIME_BASE_URL + "password/reset") },
            )
        }

        CouiSettingGroup(title = stringResource(R.string.change_password)) {
            CouiSettingRow(
                title = stringResource(R.string.change_password),
                summary = if (passwordOpen) {
                    stringResource(R.string.close)
                } else {
                    stringResource(R.string.old_password)
                },
                onClick = { passwordOpen = !passwordOpen },
            )
            if (passwordOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space8),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                ) {
                    val passwordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password)
                    TextField(
                        state = oldPasswordState,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.old_password),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        outputTransformation = CouiPasswordMask,
                        keyboardOptions = passwordKeyboard,
                    )
                    TextField(
                        state = newPasswordState,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.new_password),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        outputTransformation = CouiPasswordMask,
                        keyboardOptions = passwordKeyboard,
                    )
                    TextField(
                        state = newPasswordConfirmState,
                        modifier = Modifier.fillMaxWidth(),
                        label = stringResource(R.string.confirm_new_password),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        outputTransformation = CouiPasswordMask,
                        keyboardOptions = passwordKeyboard,
                    )
                    val oldPassword = oldPasswordState.text.toString()
                    val newPassword = newPasswordState.text.toString()
                    val newPasswordConfirm = newPasswordConfirmState.text.toString()
                    CouiTag(
                        text = if (isUpdatingPassword) {
                            stringResource(R.string.changing)
                        } else {
                            stringResource(R.string.change_password)
                        },
                        selected = true,
                        onClick = if (
                            !isSubmitting &&
                            oldPassword.isNotBlank() &&
                            newPassword.isNotBlank() &&
                            newPasswordConfirm.isNotBlank()
                        ) {
                            {
                                if (newPassword != newPasswordConfirm) {
                                    GlobalToasts.show(
                                        passwordNotMatch,
                                        level = GlobalToasts.ToastLevel.WARNING,
                                    )
                                } else {
                                    onUpdatePassword(oldPassword, newPassword, newPasswordConfirm)
                                    oldPasswordState.clearText()
                                    newPasswordState.clearText()
                                    newPasswordConfirmState.clearText()
                                    passwordOpen = false
                                }
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        }

        CouiSettingGroup {
            CouiSettingRow(
                title = stringResource(R.string.logout),
                onClick = onLogout,
            )
        }

        Spacer(Modifier.height(CouiDimens.Space16))
    }
}
