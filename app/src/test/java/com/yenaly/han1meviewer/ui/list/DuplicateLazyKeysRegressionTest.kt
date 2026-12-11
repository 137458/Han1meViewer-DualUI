// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.list

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimePreview
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.screenshot.PreviewScaffold
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.ui.component.preview.fakeVideoIntroduction
import com.yenaly.han1meviewer.ui.preview.screen.PreviewInfoCard
import com.yenaly.han1meviewer.ui.video.screen.RelatedVideosSection
import com.yenaly.han1meviewer.ui.video.screen.VideoIntroductionScreen
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 回归测试：站点返回重复图片地址或重复/空 videoCode 时，惰性列表键不得撞键崩溃。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class DuplicateLazyKeysRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `preview info card tolerates duplicate related pic urls`() {
        val info = HanimePreview.PreviewInfo(
            title = "Preview",
            videoTitle = "Preview Title",
            coverUrl = "https://example.com/cover.jpg",
            introduction = "Intro",
            brand = "Brand",
            releaseDate = "2026-12",
            videoCode = "1001",
            tags = listOf("Tag1"),
            relatedPicsUrl = listOf(
                "https://example.com/dup.jpg",
                "https://example.com/dup.jpg",
                "https://example.com/other.jpg",
            ),
        )
        composeRule.setContent {
            PreviewScaffold {
                PreviewInfoCard(
                    previewInfo = info,
                    onOpenVideo = {},
                    onOpenImage = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `related videos grid tolerates duplicate and blank video codes`() {
        val dup = fakeVideoIntroduction.relatedHanimes.first()
        val list = listOf(
            dup.copy(videoCode = "dup-1", title = "Video A"),
            dup.copy(videoCode = "dup-1", title = "Video B"),
            dup.copy(videoCode = "", title = "Video C"),
            dup.copy(videoCode = "", title = "Video D"),
        )
        composeRule.setContent {
            PreviewScaffold {
                RelatedVideosSection(
                    videos = list,
                    onOpenVideo = {},
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `video introduction related rows tolerate identical leading video codes`() {
        val base = fakeVideoIntroduction.relatedHanimes.first()
        val video = fakeVideoIntroduction.copy(
            relatedHanimes = listOf(
                base.copy(videoCode = "same-code", title = "Row 1 Left", itemType = HanimeInfo.NORMAL),
                base.copy(videoCode = "other-1", title = "Row 1 Right", itemType = HanimeInfo.NORMAL),
                base.copy(videoCode = "same-code", title = "Row 2 Left", itemType = HanimeInfo.NORMAL),
                base.copy(videoCode = "other-2", title = "Row 2 Right", itemType = HanimeInfo.NORMAL),
            ),
        )
        composeRule.setContent {
            PreviewScaffold {
                VideoIntroductionScreen(
                    video = video,
                    state = PageState.Success(video),
                    fromDownload = false,
                    hideRelatedInIntro = false,
                    shareText = "share",
                    playlistInitialIndex = 0,
                    downloadPrompt = null,
                    onRetry = {},
                    onOpenVideo = {},
                    onOpenArtist = {},
                    onNavigateToSearch = {},
                    onToggleSubscribe = {},
                    onToggleFavorite = {},
                    onRateVideo = {},
                    onManageMyList = { _, _ -> },
                    onQuickCheckIn = {},
                    onPrepareDownload = {},
                    onDismissDownloadPrompt = {},
                    onConfirmDownloadPrompt = {},
                    onRequestOpenOfficialDownloadPage = {},
                    onRequestOpenDownloadPermissionSettings = {},
                    onShare = {},
                    onCopyShareText = {},
                    onOpenWebPage = {},
                    onOpenOriginalComic = {},
                    onCopyText = {},
                    onShowAllPlaylist = {},
                    onPlaylistScrollChange = {},
                    introFirstVisibleItemIndex = 0,
                    introFirstVisibleItemScrollOffset = 0,
                    onIntroductionScrollChange = { _, _ -> },
                    onIntroductionLinkClick = {},
                )
            }
        }
        composeRule.waitForIdle()
    }
}
