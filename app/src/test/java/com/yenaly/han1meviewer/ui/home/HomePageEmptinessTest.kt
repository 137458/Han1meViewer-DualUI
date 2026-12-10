package com.yenaly.han1meviewer.ui.home

import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HomePage
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页「解析成功但没有任何内容」的判定。
 */
class HomePageEmptinessTest {

    private fun video(code: String) = HanimeInfo(
        title = "title-$code",
        coverUrl = "cover-$code",
        videoCode = code,
        itemType = HanimeInfo.NORMAL,
    )

    private fun page(
        banner: HomePage.Banner? = null,
        videos: List<HanimeInfo> = emptyList(),
    ) = HomePage(
        csrfToken = null,
        avatarUrl = null,
        username = null,
        banner = banner,
        latestHanime = videos.toImmutableList(),
        latestRelease = videos.toImmutableList(),
        ecchiAnime = videos.toImmutableList(),
        shortEpisodeAnime = videos.toImmutableList(),
        twoPointFiveDAnime = videos.toImmutableList(),
        threeDCG = videos.toImmutableList(),
        motionAnime = videos.toImmutableList(),
        twoDAnime = videos.toImmutableList(),
        aiGenerated = videos.toImmutableList(),
        mmd = videos.toImmutableList(),
        cosplay = videos.toImmutableList(),
        watchingNow = videos.toImmutableList(),
        newAnimeTrailer = videos.toImmutableList(),
        timestamp = 0L,
        userId = "",
    )

    @Test
    fun `a page without banner and categories is empty`() {
        assertTrue(isHomePageEmpty(page()))
    }

    @Test
    fun `a page with category videos is not empty`() {
        assertFalse(isHomePageEmpty(page(videos = listOf(video("a")))))
    }

    @Test
    fun `a banner alone is not empty`() {
        val banner = HomePage.Banner(
            title = "title",
            description = "desc",
            picUrl = "pic",
            videoCode = null,
        )

        assertFalse(isHomePageEmpty(page(banner = banner)))
    }
}
