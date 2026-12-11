// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.Playlists
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.component.video.getColumnCount
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageCardShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTextField
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarTextAction
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.library.CouiLoadMoreFooter
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.MyPlaylistRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.playlist.model.PlaylistEvent
import com.yenaly.han1meviewer.ui.playlist.screen.PlaylistBottomSheet
import com.yenaly.han1meviewer.ui.playlist.viewmodel.MyPlayListViewModel
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay
import com.yenaly.han1meviewer.util.clip.copyTextToClipboard
import com.yenaly.han1meviewer.util.getHanimeShareText
import kotlinx.coroutines.launch

/**
 * 我的播放清单的 ColorOS 实现（P4-C3）。
 *
 * 清单网格、三态与分页脚按 COUI 重排（A 路线）；[PlaylistBottomSheet]（清单内视频、
 * 删除/编辑确认、手势）沿用 HyperOS 实现（B 路线），它自带完整子对话框与状态编排，
 * 重写会丢功能。新建清单表单改用 COUI Dialog + COUI 输入框。
 */
@Composable
fun CouiPlaylistScreen(key: MyPlaylistRoute) {
    val viewModel: MyPlayListViewModel = hiltViewModel()
    val navigator = rememberCouiNavigator()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    UiEffectHost(effects = viewModel.effects)

    val state by viewModel.myPlaylistsFlow.collectAsStateWithLifecycle()
    val uiState by viewModel.mainUiState.collectAsStateWithLifecycle()

    // 打开弹层内视频后页面会离开前台，回到前台时恢复弹层显示。
    var hideSheetForNavigation by rememberSaveable { mutableStateOf(false) }
    var createDialogVisible by rememberSaveable { mutableStateOf(false) }

    val addFailedText = stringResource(R.string.add_failed)
    val addSuccessText = stringResource(R.string.add_success)
    val copiedToClipboardText = stringResource(R.string.copy_to_clipboard)

    LaunchedEffect(Unit) {
        if (state is PageState.Loading && state.dataOrNull == null) viewModel.refreshMyPlayList()
    }

    DisposableEffect(lifecycleOwner, uiState.showSheet) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && uiState.showSheet) {
                hideSheetForNavigation = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.createPlaylistFlow.collect { result ->
            when (result) {
                PageState.NoMoreData, PageState.Empty, is PageState.Loading -> Unit
                is PageState.Error -> GlobalToasts.show(addFailedText, level = GlobalToasts.ToastLevel.ERROR)
                is PageState.Success -> {
                    GlobalToasts.show(addSuccessText, level = GlobalToasts.ToastLevel.SUCCESS)
                    viewModel.refreshMyPlayList()
                }
            }
        }
    }

    val onEvent: (PlaylistEvent) -> Unit = { event ->
        when (event) {
            PlaylistEvent.OnBack -> navigator.couiGoBack()
            PlaylistEvent.OnRefresh -> viewModel.refreshMyPlayList()
            PlaylistEvent.OnLoadMore -> viewModel.loadMoreMyPlayList()
            is PlaylistEvent.OnGoToPage -> viewModel.goToPlaylistListPage(event.page)
            is PlaylistEvent.OnPlaylistClick -> {
                viewModel.setShowSheet(true)
                viewModel.setListInfo(event.listCode, event.title)
            }

            PlaylistEvent.OnDismissSheet -> {
                hideSheetForNavigation = false
                viewModel.setShowSheet(false)
                viewModel.clearPlaylistItems()
            }

            is PlaylistEvent.OnCreatePlaylist -> viewModel.createPlaylist(event.title, event.desc)
        }
    }

    CouiPlaylistContent(
        state = state,
        onEvent = onEvent,
        onCreatePlaylist = { createDialogVisible = true },
        paginationMode = Preferences.searchPagination,
    )

    if (uiState.showSheet && !hideSheetForNavigation) {
        PlaylistBottomSheet(
            listCode = uiState.selectedListCode,
            onDismiss = { onEvent(PlaylistEvent.OnDismissSheet) },
            playListTitle = uiState.selectedListTitle,
            onClickItem = { code ->
                hideSheetForNavigation = true
                navigator?.navigateSafely(VideoRoute(code))
            },
            onLongClickItem = { code, title ->
                copyTextToClipboard(getHanimeShareText(title, code))
                GlobalToasts.show(
                    copiedToClipboardText,
                    level = GlobalToasts.ToastLevel.INFO,
                )
            },
            vm = viewModel,
            context = context,
        )
    }

    CouiCreatePlaylistDialog(
        visible = createDialogVisible,
        onDismiss = { createDialogVisible = false },
        onConfirm = { title, description ->
            createDialogVisible = false
            onEvent(PlaylistEvent.OnCreatePlaylist(title, description))
        },
    )
}

/**
 * 新建清单表单：COUI Dialog + 两个 COUI 输入框。
 *
 * COUI-Kit 的 InputDialog 只支持单字段，而新建清单需要标题与描述，因此用同库的
 * Dialog 自定义内容承载两个输入框。
 */
@Composable
private fun CouiCreatePlaylistDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    LaunchedEffect(visible) {
        if (visible) {
            title = ""
            description = ""
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.create_new_playlist),
        confirmAction = CouiDialogAction(
            text = stringResource(R.string.confirm),
            onClick = { onConfirm(title, description) },
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = stringResource(R.string.cancel),
            onClick = onDismiss,
        ),
        visible = visible,
    ) {
        CouiTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = stringResource(R.string.playlist_title),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space6),
        )
        CouiTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = stringResource(R.string.playlist_description),
            singleLine = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space6),
        )
    }
}

/** 播放清单页无状态内容：清单网格 + 三态 + 分页脚，供截图与回归使用。 */
@Composable
fun CouiPlaylistContent(
    state: PageState<PagedList<Playlists>>,
    onEvent: (PlaylistEvent) -> Unit,
    modifier: Modifier = Modifier,
    onCreatePlaylist: () -> Unit = {},
    paginationMode: Boolean = false,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val playlists = state.dataOrNull?.items?.playlists.orEmpty()

    gridState.LoadMoreEffect(state, enabled = !paginationMode) { onEvent(PlaylistEvent.OnLoadMore) }

    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.my_list),
        onBack = { onEvent(PlaylistEvent.OnBack) },
        actions = {
            CouiTopBarTextAction(
                text = stringResource(R.string.add),
                onClick = onCreatePlaylist,
                color = CouiTheme.colorScheme.accent,
            )
        },
    ) { padding ->
        // 顶栏让位折进网格的 contentPadding：正文从顶栏下缘开始，滚动时从顶栏下方滑过，
        // 顶栏的渐进模糊才有内容可采样。底部再叠加浮层底栏高度。
        val topInset = padding.calculateTopPadding()
        val gridContentPadding = PaddingValues(
            start = CouiDimens.PageHorizontalMargin,
            end = CouiDimens.PageHorizontalMargin,
            top = topInset + CouiDimens.PageHorizontalMargin,
            bottom = padding.calculateBottomPadding() +
                LocalNavigationSuiteBottomInset.current +
                CouiDimens.PageBottomPadding,
        )
        HanimePullToRefreshBox(
            isRefreshing = state.isPullRefreshing,
            onRefresh = { onEvent(PlaylistEvent.OnRefresh) },
            modifier = Modifier.fillMaxSize(),
            // 容器不让位，改由指示器自身让出顶栏高度，否则正文到不了顶栏下方。
            indicatorTopPadding = topInset,
        ) {
            val hasContent = state is PageState.Success || state.dataOrNull != null
            CouiPageStateHost(
                state = state,
                // 加载/空态/纯错误没有滚动节点可承接让位，仍直接让出顶栏高度，避免被顶栏压住。
                modifier = if (hasContent) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                },
                emptyHint = stringResource(R.string.empty_content),
                onRetry = { onEvent(PlaylistEvent.OnRefresh) },
            ) { paged ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(maxOf(2, getColumnCount(180))),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = gridContentPadding,
                    horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                    enableItemAnimation = false,
                ) {
                    items(paged.items.playlists, key = { it.listCode }) { playlist ->
                        CouiPlaylistTile(
                            playlist = playlist,
                            onClick = {
                                onEvent(
                                    PlaylistEvent.OnPlaylistClick(playlist.listCode, playlist.title)
                                )
                            },
                        )
                    }
                    if (playlists.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            if (paginationMode) {
                                PaginationPager(
                                    currentPage = paged.page.coerceAtLeast(1),
                                    totalPages = paged.totalPages,
                                    onPageSelected = { page ->
                                        onEvent(PlaylistEvent.OnGoToPage(page))
                                        scope.launch { gridState.scrollToItem(0) }
                                    },
                                    modifier = Modifier.padding(vertical = CouiDimens.Space4),
                                )
                            } else {
                                CouiLoadMoreFooter(
                                    state = state,
                                    onRetry = { onEvent(PlaylistEvent.OnLoadMore) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 清单磁贴：封面 + 右下角数量角标 + 标题，整块可点。 */
@Composable
private fun CouiPlaylistTile(
    playlist: Playlists.Playlist,
    onClick: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .clip(CouiPageCardShape)
            .background(scheme.card)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box {
            RetryableImage(
                model = playlist.coverUrl.orEmpty(),
                contentDescription = playlist.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                placeholder = painterResource(R.drawable.h_chan_loading),
                error = painterResource(R.drawable.h_chan_load_failed),
                contentScale = ContentScale.Crop,
            )
            // 数量角标压在封面上：遮罩取「图片遮罩色」，不要用页面表面色（浅色下会变成近白底）。
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(CouiDimens.Space6)
                    .clip(CouiCapsuleShape)
                    .background(HanimeImageOverlay.Scrim)
                    .padding(horizontal = CouiDimens.Space6, vertical = CouiDimens.Space2),
            ) {
                CouiText(
                    text = stringResource(R.string.video_count, playlist.total),
                    kind = CouiTextKind.ItemSummary,
                    color = HanimeImageOverlay.Content,
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(CouiDimens.Space10)) {
            CouiText(
                text = playlist.title,
                kind = CouiTextKind.ItemTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
