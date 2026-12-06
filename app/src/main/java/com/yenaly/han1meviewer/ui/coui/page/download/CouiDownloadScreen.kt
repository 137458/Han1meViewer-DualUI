// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.download

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.model.DownloadHeaderNode
import com.yenaly.han1meviewer.logic.model.DownloadItemNode
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.download.model.DownloadEvent
import com.yenaly.han1meviewer.ui.download.model.DownloadSort
import com.yenaly.han1meviewer.ui.download.model.DownloadUiState
import com.yenaly.han1meviewer.ui.download.screen.DownloadedScreen
import com.yenaly.han1meviewer.ui.download.screen.DownloadingScreen
import com.yenaly.han1meviewer.ui.download.screen.MoveGroupDialog
import com.yenaly.han1meviewer.ui.download.screen.toDisplayGroups
import com.yenaly.han1meviewer.ui.download.viewmodel.DownloadViewModel
import com.yenaly.han1meviewer.ui.navigation.DownloadRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.util.ext.application
import com.yenaly.han1meviewer.util.file.SafFileManager
import com.yenaly.han1meviewer.util.file.openDownloadedHanimeVideoLocally
import com.yenaly.han1meviewer.worker.HanimeDownloadManager
import kotlinx.coroutines.flow.map
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.window.WindowDialog

/** 下载页的对话框状态；同一时刻只会出现一个。 */
private sealed interface CouiDownloadDialog {
    data class VideoNotExistConfirm(val video: VideoWithCategories) : CouiDownloadDialog
    data class DeleteVideoConfirm(val video: VideoWithCategories) : CouiDownloadDialog
    data object ImportDownloadedConfirm : CouiDownloadDialog
    data class ImportResult(val result: SafFileManager.ImportResult) : CouiDownloadDialog
}

/**
 * 下载页 ColorOS 入口。
 *
 * COUI 外壳（顶栏 / 分类栏 / 三态宿主）包住既有的无状态内容
 * [DownloadingScreen] 与 [DownloadedScreen]，页面本地状态（Tab、分组展开、搜索、排序、
 * 多选）与 HyperOS 下载页 Screen 层保持等价，业务事件转发给 [DownloadViewModel] 与下载管理器。
 */
@Composable
fun CouiDownloadScreen(key: DownloadRoute) {
    val context = LocalContext.current
    val navigator = rememberCouiNavigator()
    val viewModel: DownloadViewModel = hiltViewModel()
    UiEffectHost(effects = viewModel.effects)
    val importState by viewModel.importState.collectAsStateWithLifecycle()

    val onNavigateToVideo: (String) -> Unit = { code -> navigator?.navigateSafely(VideoRoute(code)) }
    val onNavigateToLocalVideo: (String, String?) -> Unit = { code, uri ->
        navigator?.navigateSafely(VideoRoute(code, uri))
    }

    var dialog by remember { mutableStateOf<CouiDownloadDialog?>(null) }
    var currentPage by remember { mutableStateOf(0) }
    var defaultPageApplied by rememberSaveable { mutableStateOf(false) }
    var expandedGroups by rememberSaveable(stateSaver = couiIntBooleanMapSaver()) {
        mutableStateOf(emptyMap())
    }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(DownloadSort.DATE_DESC) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var multiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Int>()) }
    var createGroupVisible by remember { mutableStateOf(false) }
    var pendingBatchMove by remember { mutableStateOf(false) }
    var pendingBatchMoveConfirm by remember {
        mutableStateOf<Pair<List<VideoWithCategories>, Int>?>(null)
    }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    // 用 null 区分"尚未收到数据库首帧"与"确实没有下载任务"，以便首帧后决定默认 Tab。
    val downloadingFlow = remember(viewModel) { viewModel.loadAllDownloadingHanime() }
    val downloadingItemsState by remember(downloadingFlow) {
        downloadingFlow.map { it as List<HanimeDownloadEntity>? }
    }.collectAsStateWithLifecycle(initialValue = null)
    val downloadingItems = downloadingItemsState.orEmpty()
    val downloadedItems by viewModel.downloaded.collectAsStateWithLifecycle()
    val downloadedGroups by viewModel.downloadedGroups.collectAsStateWithLifecycle()

    val collapseDownloadedGroup = Preferences.collapseDownloadedGroup
    val ungroupedLabel = stringResource(R.string.ungrouped)
    val displayGroups = downloadedGroups.toDisplayGroups()
    val nodes = remember(
        downloadedItems,
        downloadedGroups,
        collapseDownloadedGroup,
        expandedGroups,
        query,
        sort,
        ungroupedLabel,
    ) {
        val groupNames = downloadedGroups.associate {
            it.id to if (it.id == DownloadGroupEntity.DEFAULT_GROUP_ID) ungroupedLabel else it.name
        }
        couiDownloadNodes(
            items = downloadedItems,
            groupNames = groupNames,
            collapseDownloadedGroup = collapseDownloadedGroup,
            expandedOverrides = expandedGroups,
            query = query,
            sort = sort,
        )
    }

    val uiState = DownloadUiState(
        downloadingItems = downloadingItems,
        downloadedNodes = nodes,
        displayGroups = displayGroups,
        currentPage = currentPage,
        showCreateGroupDialog = createGroupVisible,
        multiSelectMode = multiSelect,
        selectedVideoIds = selectedIds,
    )
    val pageState = couiDownloadPageState(
        itemsReady = downloadingItemsState != null,
        currentPageEmpty = if (currentPage == 0) downloadingItems.isEmpty() else nodes.isEmpty(),
    )

    LaunchedEffect(Unit) {
        viewModel.loadAllDownloadedHanime(
            sortedBy = HanimeDownloadEntity.SortedBy.ID,
            ascending = false,
        )
    }

    LaunchedEffect(downloadingItemsState) {
        val items = downloadingItemsState ?: return@LaunchedEffect
        if (!defaultPageApplied) {
            defaultPageApplied = true
            // 没有正在下载的任务时默认展示"已下载"。
            currentPage = if (items.isEmpty()) 1 else 0
        }
    }

    val selectCustomDirectory = stringResource(R.string.select_custom_directory)
    val groupNameEmpty = stringResource(R.string.group_name_empty)
    val permissionError = stringResource(R.string.permission_error)

    val handleEvent: (DownloadEvent) -> Unit = { event ->
        when (event) {
            // 页面本地状态：Screen 自行处理
            is DownloadEvent.OnToggleGroup -> {
                val header = nodes
                    .filterIsInstance<DownloadHeaderNode>()
                    .firstOrNull { it.groupId == event.groupId }
                val current = header?.isExpanded ?: !collapseDownloadedGroup
                expandedGroups = expandedGroups + (event.groupId to !current)
            }

            is DownloadEvent.OnCreateGroupDialogChange -> createGroupVisible = event.visible
            is DownloadEvent.OnPageChange -> currentPage = event.page
            is DownloadEvent.OnToggleMultiSelect -> {
                multiSelect = !multiSelect
                if (!multiSelect) selectedIds = emptySet()
            }

            is DownloadEvent.OnToggleVideoSelection -> {
                selectedIds = if (event.videoId in selectedIds) {
                    selectedIds - event.videoId
                } else {
                    selectedIds + event.videoId
                }
            }

            is DownloadEvent.OnSelectAllCurrentGroup -> {
                val groupVideos = nodes
                    .filterIsInstance<DownloadItemNode>()
                    .filter { it.parentKey == event.groupId }
                    .map { it.data.video.id }
                selectedIds = if (event.select) {
                    selectedIds + groupVideos
                } else {
                    selectedIds - groupVideos.toSet()
                }
            }

            is DownloadEvent.OnBatchMoveRequest -> pendingBatchMove = true

            // 业务事件：与 HyperOS 下载页 Route 层等价
            is DownloadEvent.OnPauseAll -> event.items.forEach { entity ->
                if (entity.isDownloading) HanimeDownloadManager.stopTask(entity)
            }

            is DownloadEvent.OnResumeAll -> event.items.forEach { entity ->
                if (!entity.isDownloading) HanimeDownloadManager.resumeTask(entity)
            }

            is DownloadEvent.OnPauseItem -> HanimeDownloadManager.stopTask(event.item)
            is DownloadEvent.OnResumeItem -> HanimeDownloadManager.resumeTask(event.item)
            is DownloadEvent.OnDeleteDownloadingItem -> HanimeDownloadManager.deleteTask(event.item)

            is DownloadEvent.OnImportDownloaded -> {
                if (!Preferences.safDownloadPath.isNullOrBlank() &&
                    !Preferences.isUsePrivateStorage &&
                    importState !is DownloadViewModel.ImportState.Running
                ) {
                    dialog = CouiDownloadDialog.ImportDownloadedConfirm
                } else {
                    GlobalToasts.show(selectCustomDirectory, level = GlobalToasts.ToastLevel.WARNING)
                }
            }

            is DownloadEvent.OnOpenDownloadedVideo -> onNavigateToVideo(event.video.video.videoCode)
            is DownloadEvent.OnLocalPlayback -> onNavigateToLocalVideo(
                event.video.video.videoCode, event.video.video.videoUri,
            )

            is DownloadEvent.OnExternalPlayback -> {
                context.openDownloadedHanimeVideoLocally(event.video.video.videoUri) {
                    dialog = CouiDownloadDialog.VideoNotExistConfirm(event.video)
                }
            }

            is DownloadEvent.OnDeleteDownloadedVideo ->
                dialog = CouiDownloadDialog.DeleteVideoConfirm(event.video)

            is DownloadEvent.OnMoveVideoGroup -> viewModel.updateVideoGroup(
                event.video.video.videoCode, event.groupId,
            )

            is DownloadEvent.OnRenameGroup -> viewModel.updateGroupName(event.groupId, event.newName)

            is DownloadEvent.OnCreateGroup -> {
                if (event.name.isBlank()) {
                    GlobalToasts.show(groupNameEmpty, level = GlobalToasts.ToastLevel.WARNING)
                } else {
                    viewModel.createNewGroup(event.name)
                }
            }

            is DownloadEvent.OnDeleteGroup -> viewModel.deleteGroup(event.group)

            is DownloadEvent.OnBatchDelete -> event.videos.forEach { video ->
                viewModel.deleteDownload(video.video.videoCode, video.video.quality)
            }

            is DownloadEvent.OnBatchMoveGroup -> event.videos.forEach { video ->
                viewModel.updateVideoGroup(video.video.videoCode, event.groupId)
            }
        }
    }

    CouiScaffold(
        title = stringResource(R.string.download),
        onBack = { navigator.couiGoBack() },
        actions = {
            if (currentPage == 0) {
                CouiTopBarIcon(
                    drawableRes = R.drawable.ic_baseline_play_arrow_24,
                    contentDescription = stringResource(R.string.start_all),
                    enabled = downloadingItems.isNotEmpty(),
                    onClick = { handleEvent(DownloadEvent.OnResumeAll(downloadingItems)) },
                )
                CouiTopBarIcon(
                    drawableRes = R.drawable.ic_baseline_pause_24,
                    contentDescription = stringResource(R.string.pause_all),
                    enabled = downloadingItems.isNotEmpty(),
                    onClick = { handleEvent(DownloadEvent.OnPauseAll(downloadingItems)) },
                )
            } else if (!multiSelect) {
                CouiTopBarIcon(
                    drawableRes = R.drawable.ic_baseline_search_24,
                    contentDescription = stringResource(R.string.search),
                    onClick = { searchVisible = !searchVisible },
                )
                CouiTopBarIcon(
                    drawableRes = R.drawable.baseline_format_list_bulleted_24,
                    contentDescription = stringResource(R.string.edit),
                    onClick = { handleEvent(DownloadEvent.OnToggleMultiSelect) },
                )
                CouiTopBarIcon(
                    drawableRes = R.drawable.baseline_add_24,
                    contentDescription = stringResource(R.string.create_new_group),
                    onClick = { createGroupVisible = true },
                )
                CouiTopBarIcon(
                    drawableRes = R.drawable.ic_baseline_download_24,
                    contentDescription = stringResource(R.string.read_download_dir_title),
                    onClick = { handleEvent(DownloadEvent.OnImportDownloaded) },
                )
            }
        },
    ) { padding ->
        CouiDownloadContent(
            modifier = Modifier.padding(padding),
            uiState = uiState,
            pageState = pageState,
            listState = listState,
            query = query,
            sort = sort,
            searchVisible = searchVisible,
            onQueryChange = { query = it },
            onSortChange = { sort = it },
            onEvent = handleEvent,
            onRetry = {
                viewModel.loadAllDownloadedHanime(
                    sortedBy = HanimeDownloadEntity.SortedBy.ID,
                    ascending = false,
                )
            },
        )
    }

    CouiAlertDialog(
        visible = dialog == CouiDownloadDialog.ImportDownloadedConfirm,
        title = application.getString(R.string.read_download_dir_title),
        message = application.getString(R.string.read_download_dir_message),
        confirmText = application.getString(R.string.ok),
        dismissText = application.getString(R.string.cancel),
        onConfirm = {
            dialog = null
            viewModel.importDownloaded()
        },
        onDismiss = { dialog = null },
    )

    // 导入结束后：权限被拒或全部成功给提示，有失败项弹结果详情
    LaunchedEffect(importState) {
        val finished = importState as? DownloadViewModel.ImportState.Finished ?: return@LaunchedEffect
        if (finished.result == null) {
            GlobalToasts.show(permissionError, level = GlobalToasts.ToastLevel.ERROR)
        } else if (finished.result.failureCount == 0) {
            GlobalToasts.show(
                application.getString(R.string.import_success_count, finished.result.successCount),
                level = GlobalToasts.ToastLevel.SUCCESS,
            )
        } else {
            dialog = CouiDownloadDialog.ImportResult(finished.result)
        }
        viewModel.consumeImportResult()
    }

    (importState as? DownloadViewModel.ImportState.Running)?.let { progress ->
        // 不可交互的进度弹窗（无按钮、不可取消），COUI Dialog 均带按钮，故沿用 HyperOS 的窗口弹窗。
        WindowDialog(
            show = true,
            title = stringResource(R.string.read_download_dir_title),
            onDismissRequest = {},
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
                MiuixText(text = stringResource(R.string.reading_download_dir))
                progress.currentName?.let { name ->
                    MiuixText(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LinearProgressIndicator(
                    progress = {
                        if (progress.total > 0) progress.imported.toFloat() / progress.total else 0f
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                val percent = if (progress.total > 0) progress.imported * 100 / progress.total else 0
                MiuixText(
                    text = stringResource(R.string.import_progress_format)
                        .format(progress.imported, progress.total, percent),
                )
            }
        }
    }

    (dialog as? CouiDownloadDialog.ImportResult)?.let { state ->
        val result = state.result
        // 失败项逐条列出，COUI 确认框无自定义内容槽，沿用 HyperOS 的带内容确认框。
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.import_result_title),
            message = null,
            confirmText = stringResource(R.string.ok),
            dismissText = null,
            onConfirm = { dialog = null },
            onDismiss = { dialog = null },
            cancelable = true,
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    MiuixText(stringResource(R.string.import_success_count, result.successCount))
                    if (result.failureCount > 0) {
                        MiuixText(stringResource(R.string.import_fail_count, result.failureCount))
                        for (failure in result.failures) {
                            val reasonText = when (failure.reason) {
                                SafFileManager.ImportFailureReason.INVALID_FOLDER_NAME ->
                                    stringResource(R.string.import_fail_reason_invalid_name)

                                SafFileManager.ImportFailureReason.MISSING_INFO_JSON ->
                                    stringResource(R.string.import_fail_reason_missing_info)

                                SafFileManager.ImportFailureReason.IMPORT_EXCEPTION ->
                                    stringResource(R.string.import_fail_reason_exception)
                            }
                            MiuixText("• ${failure.name}（$reasonText）")
                        }
                        MiuixText(stringResource(R.string.import_fail_suggestion))
                    }
                }
            },
        )
    }

    (dialog as? CouiDownloadDialog.VideoNotExistConfirm)?.video?.let { video ->
        CouiAlertDialog(
            visible = true,
            title = application.getString(R.string.video_not_exist),
            message = application.getString(R.string.video_deleted_sure_to_delete_item),
            confirmText = application.getString(R.string.delete),
            dismissText = application.getString(R.string.cancel),
            onConfirm = {
                viewModel.deleteDownloadHanimeBy(video.video.videoCode, video.video.quality)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
    }

    (dialog as? CouiDownloadDialog.DeleteVideoConfirm)?.video?.let { video ->
        CouiAlertDialog(
            visible = true,
            title = application.getString(R.string.sure_to_delete),
            message = application.getString(R.string.prepare_to_delete_s, video.video.title),
            confirmText = application.getString(R.string.confirm),
            dismissText = application.getString(R.string.cancel),
            onConfirm = {
                dialog = null
                viewModel.deleteDownload(video.video.videoCode, video.video.quality)
            },
            onDismiss = { dialog = null },
        )
    }

    // 多选批量移动：分组选择沿用 HyperOS 弹窗，落库前用 COUI 确认框二次确认。
    if (pendingBatchMove) {
        val selectedVideos = nodes
            .filterIsInstance<DownloadItemNode>()
            .filter { it.data.video.id in selectedIds }
            .map { it.data }
        if (selectedVideos.isNotEmpty()) {
            MoveGroupDialog(
                video = selectedVideos.first(),
                groups = displayGroups,
                onDismiss = { pendingBatchMove = false },
                onConfirm = { _, groupId ->
                    pendingBatchMoveConfirm = Pair(selectedVideos, groupId)
                    pendingBatchMove = false
                },
            )
        } else {
            pendingBatchMove = false
        }
    }

    pendingBatchMoveConfirm?.let { (videos, groupId) ->
        val groupName = displayGroups.find { it.id == groupId }?.name ?: "ID:$groupId"
        CouiAlertDialog(
            visible = true,
            title = stringResource(R.string.move_group),
            message = stringResource(R.string.confirm_move_videos, videos.size, groupName),
            confirmText = stringResource(R.string.confirm),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                handleEvent(DownloadEvent.OnBatchMoveGroup(videos, groupId))
                pendingBatchMoveConfirm = null
                multiSelect = false
                selectedIds = emptySet()
            },
            onDismiss = { pendingBatchMoveConfirm = null },
        )
    }
}

/**
 * 下载页无状态内容：分类栏、排序栏、搜索框与三态宿主。
 *
 * @param uiState 页面 UI 状态
 * @param pageState 三态（加载 / 空 / 成功）
 * @param listState 已下载列表滚动状态
 * @param query 搜索词
 * @param sort 排序方式
 * @param searchVisible 搜索框是否展开
 * @param onQueryChange 搜索词变化
 * @param onSortChange 排序变化
 * @param onEvent 用户交互事件回调
 * @param onRetry 错误态重试
 */
@Composable
fun CouiDownloadContent(
    uiState: DownloadUiState,
    pageState: PageState<Unit>,
    listState: LazyListState,
    query: String,
    sort: DownloadSort,
    searchVisible: Boolean,
    onQueryChange: (String) -> Unit,
    onSortChange: (DownloadSort) -> Unit,
    onEvent: (DownloadEvent) -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(stringResource(R.string.downloading), stringResource(R.string.downloaded))
    val sortLabels = DownloadSort.entries.map { stringResource(it.labelRes) }

    Column(modifier = modifier.fillMaxSize()) {
        CouiChipRow(
            items = tabs,
            selectedIndex = uiState.currentPage,
            onSelect = { page -> onEvent(DownloadEvent.OnPageChange(page)) },
            modifier = Modifier.padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space8),
        )
        if (uiState.currentPage == 1) {
            if (searchVisible) {
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
                    label = stringResource(R.string.search_downloaded_hint),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
            }
            CouiChipRow(
                items = sortLabels,
                selectedIndex = DownloadSort.entries.indexOf(sort),
                onSelect = { index -> onSortChange(DownloadSort.entries[index]) },
                modifier = Modifier.padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
            )
        }
        CouiPageStateHost(
            state = pageState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            emptyHint = stringResource(R.string.empty_content),
            loadingMessage = stringResource(R.string.loading),
            onRetry = onRetry,
        ) { _ ->
            when (uiState.currentPage) {
                0 -> DownloadingScreen(uiState = uiState, onEvent = onEvent)
                else -> DownloadedScreen(
                    uiState = uiState,
                    listState = listState,
                    onEvent = onEvent,
                )
            }
        }
    }
}

/** 分组展开状态的可保存映射：Map<Int, Boolean> ↔ ArrayList<String>。 */
private fun couiIntBooleanMapSaver(): Saver<Map<Int, Boolean>, ArrayList<String>> = Saver(
    save = { state -> ArrayList(state.map { (key, value) -> "$key=$value" }) },
    restore = { saved ->
        saved.mapNotNull { item ->
            val separatorIndex = item.lastIndexOf('=')
            if (separatorIndex <= 0) return@mapNotNull null
            val key = item.substring(0, separatorIndex).toIntOrNull() ?: return@mapNotNull null
            val value = item.substring(separatorIndex + 1).toBooleanStrictOrNull()
                ?: return@mapNotNull null
            key to value
        }.toMap()
    },
)

/**
 * 顶栏图标按钮：40dp 胶囊热区 + COUI 工具栏按压反馈；[enabled] 为 false 时置灰且不可点。
 */
@Composable
private fun CouiTopBarIcon(
    drawableRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val scheme = CouiTheme.colorScheme
    val tint = if (enabled) LocalCouiContentColor.current else scheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space24),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}
