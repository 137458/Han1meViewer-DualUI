package com.yenaly.han1meviewer.screenshot

import android.app.Application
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureComponent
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
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeTagList2
import com.yenaly.han1meviewer.ui.component.preview.fakeVideosItem
import com.yenaly.han1meviewer.ui.component.settings.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.settings.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.settings.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.video.TagChipGroup
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * P0 12 个最高频组件的 Roborazzi 视觉基线测试。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class ComponentScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
        composeRule.mainClock.autoAdvance = false
        clearGlobalDialogs()
    }

    @After
    fun tearDown() {
        clearGlobalDialogs()
    }

    private fun clearGlobalDialogs() {
        GlobalDialogs.queue.value.map { it.id }.forEach(GlobalDialogs::dismiss)
    }

    private fun renderComponent(content: @Composable () -> Unit) {
        composeRule.setContent {
            ComponentPreview {
                Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                    content()
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun capture_hanime_scaffold() {
        renderComponent {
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
        composeRule.captureComponent("01_hanime_scaffold")
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun capture_hanime_top_app_bar() {
        composeRule.setContent {
            ComponentPreview {
                HanimeTopAppBar(
                    title = "Top App Bar",
                    subtitle = { Text("Subtitle") },
                    onBack = {},
                )
            }
        }
        composeRule.captureComponent("02_hanime_top_app_bar")
    }

    @Test
    fun capture_confirm_dialog() {
        composeRule.setContent {
            ComponentPreview {
                ConfirmDialog(
                    visible = true,
                    title = "Delete Record",
                    message = "Are you sure you want to delete this entry?",
                    confirmText = "Delete",
                    dismissText = "Cancel",
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.captureComponent("03_confirm_dialog", inDialog = true)
    }

    @Test
    fun capture_choice_dialog() {
        composeRule.setContent {
            ComponentPreview {
                ChoiceDialog(
                    title = "Select Player",
                    options = listOf("ExoPlayer" to "exo", "MPV" to "mpv"),
                    selectedValue = "exo",
                    onDismiss = {},
                    onSelect = {},
                    visible = true,
                )
            }
        }
        composeRule.captureComponent("04_choice_dialog", inDialog = true)
    }

    @Test
    fun capture_page_content() {
        renderComponent {
            PageContent(
                state = PageState.Error<String>(IllegalStateException("HTTP 503 Unavailable")),
                onRetry = {},
            ) {
                Text(it)
            }
        }
        composeRule.captureComponent("05_page_content")
    }

    @Test
    fun capture_empty_content() {
        renderComponent {
            EmptyContent(
                hint = "Nothing here yet",
                subHint = "Try pulling to refresh",
            )
        }
        composeRule.captureComponent("06_empty_content")
    }

    @Test
    fun capture_animated_lazy() {
        renderComponent {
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
        composeRule.captureComponent("07_animated_lazy")
    }

    @Test
    fun capture_setting_items() {
        renderComponent {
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
        composeRule.captureComponent("08_setting_item")
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun capture_pull_to_refresh_box() {
        renderComponent {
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
        composeRule.captureComponent("09_pull_to_refresh_box")
    }

    @Test
    fun capture_video_card_item() {
        composeRule.setContent {
            ComponentPreview {
                Box(modifier = Modifier.size(width = 240.dp, height = 240.dp)) {
                    VideoCardItem(
                        videoItem = fakeVideosItem,
                        onClickVideosItem = {},
                        onLongClickVideosItem = { _, _ -> },
                        isWatched = true,
                        isPlaying = false,
                    )
                }
            }
        }
        composeRule.captureComponent("10_video_card_item")
    }

    @Test
    fun capture_tag_chip_group() {
        renderComponent {
            TagChipGroup(
                tags = fakeTagList2,
                collapsible = true,
                headerTitle = "Tags",
            )
        }
        composeRule.captureComponent("11_tag_chip_group")
    }

    @Test
    fun capture_global_dialog_host() {
        GlobalDialogs.show(
            GlobalDialogs.ConfirmRequest(
                title = "Global Dialog",
                message = "Queued confirmation dialog message",
                confirmText = "Confirm",
                dismissText = "Cancel",
                onConfirm = {},
            ),
        )
        composeRule.setContent {
            ComponentPreview {
                GlobalDialogHost()
            }
        }
        composeRule.captureComponent("12_global_dialog_host", inDialog = true)
    }
}
