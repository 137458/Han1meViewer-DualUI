package com.yenaly.han1meviewer.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.HanimeTopAppBar
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogHost
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.fakeTagList2
import com.yenaly.han1meviewer.ui.component.preview.fakeVideosItem
import com.yenaly.han1meviewer.ui.component.settings.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.settings.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.settings.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.video.TagChipGroup
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem

/**
 * 单条组件截图用例：基线名 + 组件组合与数据。
 *
 * [content] 是「根容器之下」的完整内容（自带尺寸盒），因此皮肤变体只需换根容器，
 * 布局与数据不会与默认基线漂移。
 *
 * @param name 基线名（不含 component_ 前缀），写盘为 src/test/snapshots/images/component_<name>.png
 * @param inDialog 该用例是否弹在独立窗口里，决定 captureComponent 抓根节点还是抓对话框
 * @param prepare 在 setContent 之前的外部状态准备（仅全局弹窗宿主需要）
 */
internal data class ComponentScreenshotCase(
    val name: String,
    val inDialog: Boolean = false,
    val prepare: () -> Unit = {},
    val content: @Composable () -> Unit,
)

/**
 * 12 个默认皮肤（HYPEROS 亮色）组件基线用例。
 *
 * 这是组件截图的唯一内容来源：[ComponentScreenshotTest] 与 [ComponentDualSkinScreenshotTest]
 * 都从这里取用例，改组件组合或假数据只需改一处。
 */
@OptIn(ExperimentalMaterial3Api::class)
internal fun componentScreenshotCases(): List<ComponentScreenshotCase> = listOf(
    ComponentScreenshotCase(
        name = "01_hanime_scaffold",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                HanimeScaffold(
                    title = "Han1me Scaffold",
                    onBack = {},
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(16.dp),
                    ) {
                        Text("Scaffold Body Content")
                    }
                }
            }
        },
    ),
    ComponentScreenshotCase(
        name = "02_hanime_top_app_bar",
        content = {
            HanimeTopAppBar(
                title = "Top App Bar",
                subtitle = { Text("Subtitle") },
                onBack = {},
            )
        },
    ),
    ComponentScreenshotCase(
        name = "03_confirm_dialog",
        inDialog = true,
        content = {
            ConfirmDialog(
                visible = true,
                title = "Delete Record",
                message = "Are you sure you want to delete this entry?",
                confirmText = "Delete",
                dismissText = "Cancel",
                onConfirm = {},
                onDismiss = {},
            )
        },
    ),
    ComponentScreenshotCase(
        name = "04_choice_dialog",
        inDialog = true,
        content = {
            ChoiceDialog(
                title = "Select Player",
                options = listOf("ExoPlayer" to "exo", "MPV" to "mpv"),
                selectedValue = "exo",
                onDismiss = {},
                onSelect = {},
                visible = true,
            )
        },
    ),
    ComponentScreenshotCase(
        name = "05_page_content",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                PageContent(
                    state = PageState.Error<String>(IllegalStateException("HTTP 503 Unavailable")),
                    onRetry = {},
                ) {
                    Text(it)
                }
            }
        },
    ),
    ComponentScreenshotCase(
        name = "06_empty_content",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                EmptyContent(
                    hint = "Nothing here yet",
                    subHint = "Try pulling to refresh",
                )
            }
        },
    ),
    ComponentScreenshotCase(
        name = "07_animated_lazy",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    enableItemAnimation = false,
                ) {
                    items(listOf("Item 1", "Item 2", "Item 3", "Item 4"), key = { it }) { item ->
                        Text(
                            text = item,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                }
            }
        },
    ),
    ComponentScreenshotCase(
        name = "08_setting_item",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingSwitchItem(
                        title = "Dynamic Color",
                        summary = "Use wallpaper palette on Android 12+",
                        checked = true,
                        onCheckedChange = {},
                    )
                    SettingNavigationItem(
                        title = "Player Kernel",
                        summary = "Currently using ExoPlayer",
                        valueText = "ExoPlayer",
                        onClick = {},
                    )
                    SettingSliderItem(
                        title = "Update Interval",
                        summary = "7 days",
                        value = 7,
                        valueRange = 0..30,
                        onValueChange = {},
                    )
                }
            }
        },
    ),
    ComponentScreenshotCase(
        name = "09_pull_to_refresh_box",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                HanimePullToRefreshBox(
                    isRefreshing = false,
                    onRefresh = {},
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    ) {
                        Text("Pull To Refresh Container")
                    }
                }
            }
        },
    ),
    ComponentScreenshotCase(
        name = "10_video_card_item",
        content = {
            Box(modifier = Modifier.size(width = 240.dp, height = 240.dp)) {
                VideoCardItem(
                    videoItem = fakeVideosItem,
                    onClickVideosItem = {},
                    onLongClickVideosItem = { _, _ -> },
                    isWatched = true,
                    isPlaying = false,
                )
            }
        },
    ),
    ComponentScreenshotCase(
        name = "11_tag_chip_group",
        content = {
            Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                TagChipGroup(
                    tags = fakeTagList2,
                    collapsible = true,
                    headerTitle = "Tags",
                )
            }
        },
    ),
    ComponentScreenshotCase(
        name = "12_global_dialog_host",
        inDialog = true,
        prepare = {
            GlobalDialogs.show(
                GlobalDialogs.ConfirmRequest(
                    title = "Global Dialog",
                    message = "Queued confirmation dialog message",
                    confirmText = "Confirm",
                    dismissText = "Cancel",
                    onConfirm = {},
                ),
            )
        },
        content = {
            GlobalDialogHost()
        },
    ),
)

/** 按基线名取用例；名字写错时尽早失败，而不是静默跳过截图。 */
internal fun componentScreenshotCase(name: String): ComponentScreenshotCase =
    componentScreenshotCases().first { it.name == name }
