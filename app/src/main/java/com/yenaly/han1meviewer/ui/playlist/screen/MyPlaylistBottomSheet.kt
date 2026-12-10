package com.yenaly.han1meviewer.ui.playlist.screen

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.yenaly.han1meviewer.ui.coui.component.SkinBottomSheet
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isLoadingNextPage
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.list.LoadMoreFooter
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.theme.HanimeSemanticColors
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.theme.VideoNormalCardMinWidth
import com.yenaly.han1meviewer.ui.playlist.viewmodel.MyPlayListViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * 播放列表详情底部弹窗。
 *
 * @param listCode 播放列表代码
 * @param onDismiss 关闭回调
 * @param playListTitle 播放列表标题
 * @param onClickItem 点击视频项回调
 * @param onLongClickItem 长按视频项回调
 * @param vm 播放列表 ViewModel（弹窗内需要直接观察 ViewModel StateFlow）
 * @param context Android Context
 */

/** 播放清单面板的对话框状态；同一时刻只会出现一个。 */
private sealed interface PlaylistSheetDialog {
    data object DeletePlaylistConfirm : PlaylistSheetDialog
    data class DeleteItemConfirm(val itemId: String, val title: String) : PlaylistSheetDialog
    data object EditPlaylist : PlaylistSheetDialog
}

@Composable
fun PlaylistBottomSheet(
    listCode: String,
    onDismiss: () -> Unit,
    playListTitle: String,
    onClickItem: (String) -> Unit,
    onLongClickItem: (String, String) -> Unit,
    vm: MyPlayListViewModel,
    context: Context,
) {
    val playlistState by vm.playlistStateFlow.collectAsStateWithLifecycle()
    val playlist = playlistState.dataOrNull?.items?.hanimeInfo.orEmpty()
    val unknownError = stringResource(R.string.unknown_error)
    val modifyFailed = stringResource(R.string.modify_failed)
    val deleteSuccess = stringResource(R.string.delete_success)
    val modifySuccess = stringResource(R.string.modify_success)
    val deleteFailed = stringResource(R.string.delete_failed)
    // 弹窗自身的可见性：底部面板用布尔驱动，关闭后由父层卸载
    var sheetVisible by remember { mutableStateOf(true) }
    LaunchedEffect(listCode, playListTitle) {
        if (listCode.isNotEmpty()) {
            vm.setListInfo(listCode, playListTitle)
        }
    }

    val listInfo by vm.currentListInfo.collectAsStateWithLifecycle()
    val currentCode = listInfo?.first ?: ""
    val currentTitle = listInfo?.second ?: ""
    val savedScrollState = remember(currentCode, vm) {
        vm.getPlaylistSheetScrollState(currentCode)
    }
    val gridState = remember(currentCode) {
        LazyGridState(
            firstVisibleItemIndex = savedScrollState.firstVisibleItemIndex,
            firstVisibleItemScrollOffset = savedScrollState.firstVisibleItemScrollOffset,
        )
    }

    LaunchedEffect(currentCode) {
        if (currentCode.isNotEmpty()) {
            if (playlist.isEmpty()) {
                vm.refreshPlaylistItems(currentCode)
            }
        } else {
            GlobalToasts.show(unknownError, level = GlobalToasts.ToastLevel.ERROR)
        }
    }

    // 只在滚动结束与弹层销毁时保存位置：滚动中每像素写入会持续分配新 Map 与新状态对象。
    LaunchedEffect(gridState, currentCode) {
        snapshotFlow {
            Triple(
                gridState.firstVisibleItemIndex,
                gridState.firstVisibleItemScrollOffset,
                gridState.isScrollInProgress,
            )
        }
            .filter { !it.third }
            .distinctUntilChanged()
            .collect { (index, offset, _) ->
                vm.updatePlaylistSheetScrollState(currentCode, index, offset)
            }
    }
    DisposableEffect(gridState, currentCode) {
        onDispose {
            vm.updatePlaylistSheetScrollState(
                currentCode,
                gridState.firstVisibleItemIndex,
                gridState.firstVisibleItemScrollOffset,
            )
        }
    }

    // 窗口按皮肤分派：HyperOS 走 Miuix WindowBottomSheet，ColorOS 走 COUI BottomSheet。
    SkinBottomSheet(
        visible = sheetVisible,
        onDismissRequest = {
            sheetVisible = false
            onDismiss()
        },
        // 正文自带纵向滚动（LazyVerticalGrid），面板不再包一层滚动
        scrollableContent = false,
    ) {
        if (playlist.isEmpty() && playlistState is PageState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
            }
        } else if (playlist.isEmpty() && playlistState is PageState.Error) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.load_failed_retry),
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }
        } else {
            AnimatedVisibility(visible = true, enter = fadeIn()) {
                PlaylistSheetContent(
                    gridState = gridState,
                    listCode = currentCode,
                    playlist = playlist,
                    onDismiss = onDismiss,
                    playListTitle = currentTitle,
                    playlistDesc = vm.playlistDesc,
                    playlistState = playlistState,
                    onClickItem = onClickItem,
                    onLongClickItem = onLongClickItem,
                    vm = vm,
                    context = context,
                    searchPagination = Preferences.searchPagination,
                )
                if (playlist.isEmpty()) {
                    EmptyContent(stringResource(R.string.empty_content))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.modifyPlaylistFlow.collect { result ->
            when (result) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Error -> GlobalToasts.show(modifyFailed, level = GlobalToasts.ToastLevel.ERROR)
                PageState.Loading -> {}
                is PageState.Success -> {
                    if (result.info.isDeleted) {
                        sheetVisible = false
                        onDismiss()
                        GlobalToasts.show(deleteSuccess, level = GlobalToasts.ToastLevel.SUCCESS)
                        vm.refreshMyPlayList()
                        return@collect
                    }
                    GlobalToasts.show(modifySuccess, level = GlobalToasts.ToastLevel.SUCCESS)
                    vm.refreshPlaylistItems(currentCode)
                    vm.refreshMyPlayList()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.deleteFromPlaylistFlow.collect { result ->
            when (result) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Error -> GlobalToasts.show(deleteFailed, level = GlobalToasts.ToastLevel.ERROR)
                is PageState.Loading -> {}
                is PageState.Success -> {
                    GlobalToasts.show(deleteSuccess, level = GlobalToasts.ToastLevel.SUCCESS)
                    vm.refreshMyPlayList()
                }
            }
        }
    }
}

@Composable
private fun PlaylistSheetContent(
    gridState: LazyGridState,
    listCode: String,
    playlist: List<HanimeInfo>,
    onDismiss: () -> Unit,
    playListTitle: String,
    playlistDesc: StateFlow<String?>,
    playlistState: PageState<PagedList<MyListItems<HanimeInfo>>>,
    onClickItem: (String) -> Unit,
    onLongClickItem: (String, String) -> Unit,
    vm: MyPlayListViewModel,
    context: Context,
    searchPagination: Boolean,
) {
    // 播放清单面板的对话框互斥，用一个 sealed 状态代替一组布尔
    var dialog by remember { mutableStateOf<PlaylistSheetDialog?>(null) }
    val desc by playlistDesc.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val sheetMaxHeight = if (windowHeightPx <= 0) {
        560.dp
    } else {
        with(LocalDensity.current) { (windowHeightPx * 0.85f).toDp() }
    }
    val headerHeight = (sheetMaxHeight * 0.36f).coerceIn(140.dp, 240.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = sheetMaxHeight),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(headerHeight),
        ) {
            if (playlist.isNotEmpty()) {
                RetryableImage(
                    model = playlist.first().coverUrl,
                    contentDescription = playlist.first().title,
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.6f)
                            ),
                            startY = 0f, endY = Float.POSITIVE_INFINITY
                        )
                    )
            )
            // 原 M3 TopAppBar 只在弹层顶部当标题用，这里直接用 Miuix Text 铺在渐隐层上
            Text(
                text = playListTitle,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp),
                style = MiuixTheme.textStyles.title3,
                color = Color.White,
            )

            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier
                        .weight(1f)
                        .padding(start = 8.dp)) {
                        Text(
                            desc ?: "",
                            style = MiuixTheme.textStyles.body1.copy(
                                color = Color.White.copy(alpha = 0.8f)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HanimeIconButton(
                        onClick = { dialog = PlaylistSheetDialog.DeletePlaylistConfirm },
                        modifier = Modifier.size(40.dp),
                        backgroundColor = HanimeSemanticColors.Danger,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_delete_24),
                            contentDescription = stringResource(R.string.delete),
                            tint = HanimeSemanticColors.OnDanger,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    HanimeIconButton(
                        onClick = { dialog = PlaylistSheetDialog.EditPlaylist },
                        modifier = Modifier.size(40.dp),
                        backgroundColor = Color.White.copy(alpha = 0.7f),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_edit_24),
                            contentDescription = stringResource(R.string.edit),
                            tint = HanimeSemanticColors.Danger,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val columns = maxOf(2, (maxWidth / VideoNormalCardMinWidth).toInt())

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = VideoNormalCardMinWidth),
                contentPadding = PaddingValues(SpacingNormal),
                horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
                verticalArrangement = Arrangement.spacedBy(SpacingNormal)
            ) {
                itemsIndexed(
                    items = playlist,
                    key = { _, item -> item.playlistItemId ?: item.videoCode },
                ) { _, item ->
                    VideoCardItem(
                        videoItem = item,
                        isHorizontalCard = true,
                        onClickVideosItem = onClickItem
                    ) { _, _ ->
                        item.playlistItemId?.let { itemId ->
                            dialog = PlaylistSheetDialog.DeleteItemConfirm(itemId, item.title)
                        }
                    }
                }

                val paged = playlistState.dataOrNull
                // searchPagination 下页脚换成分页器（见下），这里就不要再产出 item：
                // 空内容仍会占满一整行高度（T-e-25）
                if (!searchPagination &&
                    (paged != null && paged.hasMore || playlistState.isLoadingNextPage)
                ) {
                    item(span = { GridItemSpan(columns) }) {
                        LoadMoreFooter(
                            state = playlistState,
                            onRetry = { vm.loadMorePlaylistItems(listCode) },
                        )
                    }
                }

                if (playlist.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (searchPagination && paged != null) {
                            PaginationPager(
                                currentPage = paged.page.coerceAtLeast(1),
                                totalPages = paged.totalPages,
                                onPageSelected = { page ->
                                    vm.goToPlaylistPage(page, listCode)
                                    scope.launch { gridState.scrollToItem(0) }
                                },
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            gridState.LoadMoreEffect(playlistState, enabled = !searchPagination) {
                vm.loadMorePlaylistItems(listCode)
            }

            (dialog as? PlaylistSheetDialog.DeleteItemConfirm)?.let { (itemId, title) ->
                ConfirmDialog(
                    visible = true,
                    title = context.getString(R.string.delete_playlist),
                    message = context.getString(R.string.sure_to_delete_s, title),
                    confirmText = context.getString(R.string.confirm),
                    dismissText = context.getString(R.string.cancel),
                    onConfirm = {
                        // 点击确认时按 itemId 实时反查索引，防止异步列表变更导致错删。
                        val currentIndex = playlist.indexOfFirst { it.playlistItemId == itemId }
                        if (currentIndex >= 0) {
                            vm.deleteFromPlaylist(itemId, currentIndex)
                        }
                        dialog = null
                    },
                    onDismiss = { dialog = null },
                )
            }

            ConfirmDialog(
                visible = dialog == PlaylistSheetDialog.DeletePlaylistConfirm,
                title = context.getString(R.string.delete_the_playlist),
                message = context.getString(R.string.sure_to_delete),
                confirmText = context.getString(R.string.confirm),
                dismissText = context.getString(R.string.cancel),
                onConfirm = {
                    vm.modifyPlaylist(
                        listCode,
                        playListTitle,
                        desc.orEmpty(),
                        true
                    ); dialog = null
                },
                onDismiss = { dialog = null },
            )

            val titleRequiredText = context.getString(R.string.download_audit_playlist_title_required)
            TextInputDialog(
                visible = dialog == PlaylistSheetDialog.EditPlaylist,
                title = context.getString(R.string.modify_title_or_desc),
                fields = listOf(
                    TextInputField(
                        label = context.getString(R.string.playlist_title),
                        initialValue = playListTitle,
                        errorText = { if (it.isBlank()) titleRequiredText else null },
                    ),
                    TextInputField(
                        label = context.getString(R.string.playlist_description),
                        initialValue = desc.orEmpty(),
                    ),
                ),
                confirmText = context.getString(R.string.confirm),
                dismissText = context.getString(R.string.cancel),
                // 标题清空后提交只会被服务端拒绝，确认键直接禁用并说明原因（T-e-24）
                confirmEnabled = { values -> isPlaylistTitleSubmittable(values) },
                onConfirm = { values ->
                    dialog = null
                    vm.modifyPlaylist(
                        listCode,
                        values.getOrElse(0) { playListTitle },
                        values.getOrElse(1) { desc.orEmpty() },
                        false
                    )
                },
                onDismiss = { dialog = null },
            )
        }
    }
}
