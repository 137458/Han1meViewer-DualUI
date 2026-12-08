package com.yenaly.han1meviewer.ui.account.screen

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.HANIME_BASE_URL
import com.yenaly.han1meviewer.logic.model.UserAccount
import com.yenaly.han1meviewer.logic.model.UserAccountAction
import com.yenaly.han1meviewer.logic.model.UserAccountSubmittingState
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.text.PasswordOutputMask
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.account.viewmodel.UserAccountViewModel
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.yenaly.han1meviewer.util.ext.browse
import com.yenaly.han1meviewer.util.net.pickVisualMedia
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AccountScreen(
    viewModel: UserAccountViewModel,
    onBack: () -> Unit,
    onOpenAvatarCrop: (String) -> Unit,
    pendingAvatarCropResult: String?,
    onAvatarCropResultConsumed: () -> Unit,
    onRefreshHome: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.accountState.collectAsStateWithLifecycle()
    val submittingState by viewModel.submittingState.collectAsStateWithLifecycle()
    val modifyFailed = stringResource(R.string.modify_failed)
    val modifySuccess = stringResource(R.string.modify_success)
    LaunchedEffect(Unit) {
        viewModel.loadAccount()
    }

    LaunchedEffect(pendingAvatarCropResult) {
        val filePath = pendingAvatarCropResult ?: return@LaunchedEffect
        viewModel.updateAvatar(File(filePath))
        onAvatarCropResultConsumed()
    }

    LaunchedEffect(viewModel) {

        viewModel.actionFlow.collect { event ->
            when (event.state) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Error -> {
                    GlobalToasts.show(event.state.throwable.message ?: modifyFailed, level = GlobalToasts.ToastLevel.ERROR)
                }

                is PageState.Success -> {
                    when (event.action) {
                        UserAccountAction.ProfileUpdated,
                        UserAccountAction.AvatarUpdated -> onRefreshHome()
                        UserAccountAction.PasswordUpdated -> Unit
                    }
                    val message = when (event.action) {
                        UserAccountAction.ProfileUpdated -> modifySuccess
                        UserAccountAction.PasswordUpdated -> modifySuccess
                        UserAccountAction.AvatarUpdated -> modifySuccess
                    }
                    GlobalToasts.show(message, level = GlobalToasts.ToastLevel.SUCCESS)
                }

                PageState.Loading -> Unit
            }
        }
    }

    HanimeScaffold(
        title = stringResource(R.string.my_account),
        onBack = onBack,
    ) { paddingValues ->
        val loadingHint = rememberRandomLoadingHint()
        PageContent(
            isLoading = state is PageState.Loading,
            isError = state is PageState.Error,
            isEmpty = state !is PageState.Success,
            onRetry = { viewModel.loadAccount(forceReload = true) },
            loadingMessage = loadingHint,
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    ErrorContent(
                        title = stringResource(R.string.load_failed_retry),
                        onRetry = { viewModel.loadAccount(forceReload = true) },
                    )
                }
            },
        ) {
            val account = (state as? PageState.Success)?.info ?: return@PageContent
            AccountContent(
                account = account,
                submittingState = submittingState,
                contentPadding = paddingValues,
                onUpdateProfile = viewModel::updateProfile,
                onUpdatePassword = viewModel::updatePassword,
                onPickAvatar = {
                    val pickedUri = context.pickVisualMedia(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    if (pickedUri != null) {
                        onOpenAvatarCrop(pickedUri.toString())
                    }
                },
                onLogout = onLogout,
            )
        }
    }
}

@Composable
private fun AccountContent(
    account: UserAccount,
    submittingState: UserAccountSubmittingState,
    contentPadding: PaddingValues,
    onUpdateProfile: (String) -> Unit,
    onUpdatePassword: (String, String, String) -> Unit,
    onPickAvatar: suspend () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var name by rememberSaveable(account.username) { mutableStateOf(account.username) }
    var email by rememberSaveable(account.email) { mutableStateOf(account.email) }

    var oldPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var newPasswordConfirm by rememberSaveable { mutableStateOf("") }

    var oldPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var newPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    val isUpdatingProfile = submittingState == UserAccountSubmittingState.UpdatingProfile
    val isUpdatingPassword = submittingState == UserAccountSubmittingState.UpdatingPassword
    val isUpdatingAvatar = submittingState == UserAccountSubmittingState.UpdatingAvatar
    val isSubmitting = submittingState != UserAccountSubmittingState.Idle
    val passwordNotMatch = stringResource(R.string.password_not_match)

    val nameState = rememberSyncedTextFieldState(name) { name = it }
    val emailState = rememberSyncedTextFieldState(email) { email = it }
    val oldPasswordState = rememberSyncedTextFieldState(oldPassword) { oldPassword = it }
    val newPasswordState = rememberSyncedTextFieldState(newPassword) { newPassword = it }
    val newPasswordConfirmState =
        rememberSyncedTextFieldState(newPasswordConfirm) { newPasswordConfirm = it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Card(
            cornerRadius = 28.dp,
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.surfaceContainerHigh,
                contentColor = MiuixTheme.colorScheme.onSurfaceContainerHigh,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val defaultPlaceholder = painterResource(R.drawable.bg_default_header)
                    AsyncImage(
                        model = account.avatarUrl,
                        contentDescription = account.username,
                        modifier = Modifier
                            .size(108.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .border(2.dp, MiuixTheme.colorScheme.primaryContainer, CircleShape),
                        contentScale = ContentScale.Crop,
                        placeholder = defaultPlaceholder,
                        error = defaultPlaceholder,
                        fallback = defaultPlaceholder,
                    )

                    HanimeIconButton(
                        onClick = { scope.launch { onPickAvatar() } },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp),
                        backgroundColor = MiuixTheme.colorScheme.primaryContainer,
                    ) {
                        if (isUpdatingAvatar) {
                            CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_edit_24),
                                contentDescription = stringResource(R.string.change_avatar),
                                modifier = Modifier.size(18.dp),
                                tint = MiuixTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = account.username,
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(currentSkinShapes().smallCorner),
                    color = MiuixTheme.colorScheme.secondaryContainer,
                    contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = "@${account.userId}",
                        style = MiuixTheme.textStyles.footnote1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.account_stats_summary, account.subscriberCount, account.videoCount),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                if (!account.joinedLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = account.joinedLabel,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        Card(
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.edit_profile),
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface
                )

                TextField(
                    state = nameState,
                    label = stringResource(R.string.username),
                    useLabelAsPlaceholder = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                )

                // 2026-11 網站改版後 email 為唯讀欄位，編輯狀態與網站同步
                TextField(
                    state = emailState,
                    label = stringResource(R.string.email),
                    useLabelAsPlaceholder = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    enabled = account.emailEditable,
                )

                Button(
                    onClick = { onUpdateProfile(name.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting && name.isNotBlank() && email.isNotBlank(),
                ) {
                    if (isUpdatingProfile) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 8.dp),
                            size = 18.dp,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(R.string.updating),
                            style = MiuixTheme.textStyles.button,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.update_profile),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }

        Card(
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.change_password),
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface
                )

                TextField(
                    state = oldPasswordState,
                    label = stringResource(R.string.old_password),
                    useLabelAsPlaceholder = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    trailingIcon = {
                        HanimeIconButton(onClick = { oldPasswordVisible = !oldPasswordVisible }) {
                            Icon(
                                imageVector = if (oldPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = stringResource(
                                    if (oldPasswordVisible) R.string.hide_password else R.string.show_password
                                ),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    outputTransformation = if (oldPasswordVisible) null else PasswordOutputMask,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )

                TextField(
                    state = newPasswordState,
                    label = stringResource(R.string.new_password),
                    useLabelAsPlaceholder = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    trailingIcon = {
                        HanimeIconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                            Icon(
                                imageVector = if (newPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = stringResource(
                                    if (newPasswordVisible) R.string.hide_password else R.string.show_password
                                ),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    outputTransformation = if (newPasswordVisible) null else PasswordOutputMask,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )

                TextField(
                    state = newPasswordConfirmState,
                    label = stringResource(R.string.confirm_new_password),
                    useLabelAsPlaceholder = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    trailingIcon = {
                        HanimeIconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = stringResource(
                                    if (confirmPasswordVisible) R.string.hide_password else R.string.show_password
                                ),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    outputTransformation = if (confirmPasswordVisible) null else PasswordOutputMask,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clip(RoundedCornerShape(currentSkinShapes().smallCorner))
                        .clickable { context.browse("${HANIME_BASE_URL}password/reset") }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.forgot_password),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }

                Button(
                    onClick = {
                        if (newPassword != newPasswordConfirm) {
                            GlobalToasts.show(passwordNotMatch, level = GlobalToasts.ToastLevel.WARNING)
                        } else {
                            onUpdatePassword(oldPassword, newPassword, newPasswordConfirm)
                            oldPassword = ""
                            newPassword = ""
                            newPasswordConfirm = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting && oldPassword.isNotBlank() && newPassword.isNotBlank() && newPasswordConfirm.isNotBlank(),
                ) {
                    if (isUpdatingPassword) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 8.dp),
                            size = 18.dp,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(R.string.changing),
                            style = MiuixTheme.textStyles.button,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.change_password),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                color = MiuixTheme.colorScheme.errorContainer,
                contentColor = MiuixTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.logout),
                style = MiuixTheme.textStyles.button,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun AccountScreenPreview() {
    ComponentPreview {
        AccountContent(
            account = UserAccount(
                csrfToken = "token",
                avatarUrl = "https://picsum.photos/200",
                username = "你的名字",
                email = "username@gmail.com",
                userId = "987654",
                joinedLabel = "加入於 1年前",
                subscriberCount = 0,
                videoCount = 9,
                emailEditable = false,
            ),
            contentPadding = PaddingValues(),
            onUpdateProfile = { },
            onUpdatePassword = { _, _, _ -> },
            onPickAvatar = {},
            onLogout = {},
            submittingState = UserAccountSubmittingState.Idle,
        )
    }
}
