package com.yenaly.han1meviewer.ui.account.screen

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.UserAccountAction
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.account.viewmodel.UserAccountViewModel
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.util.net.pickVisualMedia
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
    // 密码修改成功后递增，账密输入框据此清空（T-e-26）
    var passwordUpdatedSignal by remember { mutableStateOf(0) }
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
                        UserAccountAction.PasswordUpdated -> passwordUpdatedSignal++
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

    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    val layoutDirection = LocalLayoutDirection.current
    HanimeScaffold(
        title = stringResource(R.string.my_account),
        onBack = onBack,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        scrollBehavior = scrollBehavior,
    ) { paddingValues ->
        val loadingHint = rememberRandomLoadingHint()
        val isSuccess = state is PageState.Success
        // Success 态把页面壳内边距交给可滚内容 root，使表单能够从顶栏渐进模糊区下方滚过。
        PageContent(
            isLoading = state is PageState.Loading,
            isError = state is PageState.Error,
            // 空态只对真正的空状态生效，Loading / Error 已由上面两个入参先行命中。
            isEmpty = state is PageState.Empty || state is PageState.NoMoreData,
            modifier = if (isSuccess) Modifier.fillMaxSize() else Modifier.padding(paddingValues),
            onRetry = { viewModel.loadAccount(forceReload = true) },
            loadingMessage = loadingHint,
            emptyHint = stringResource(R.string.empty_content),
            error = {
                Box(
                    modifier = Modifier.fillMaxSize(),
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
                contentPadding = PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection),
                    end = paddingValues.calculateEndPadding(layoutDirection),
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + LocalNavigationSuiteBottomInset.current,
                ),
                onUpdateProfile = viewModel::updateProfile,
                onUpdatePassword = viewModel::updatePassword,
                passwordUpdatedSignal = passwordUpdatedSignal,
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
