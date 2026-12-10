package com.yenaly.han1meviewer.logic.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

/**
 * 首页一次抓取的完整快照。
 *
 * 各分类列表由解析器一次性构建后不再增删（见 [com.yenaly.han1meviewer.logic.Parser]），
 * 因此用 [ImmutableList]（Compose 视为稳定类型）暴露，并整体标 [Immutable]：
 * 首页按值相等即可跳过未变内容的重组。
 *
 * @project Hanime1
 * @author Yenaly Liew
 * @time 2022/06/08 008 22:45
 */
@Immutable
data class HomePage(
    val csrfToken: String?,
    val avatarUrl: String?,
    val username: String?,
    val banner: Banner?,
    val latestHanime: ImmutableList<HanimeInfo>,
    val latestRelease: ImmutableList<HanimeInfo>,
    val ecchiAnime: ImmutableList<HanimeInfo>,
    val shortEpisodeAnime: ImmutableList<HanimeInfo>,
    val twoPointFiveDAnime: ImmutableList<HanimeInfo>,
    val threeDCG: ImmutableList<HanimeInfo>,
    val motionAnime: ImmutableList<HanimeInfo>,
    val twoDAnime: ImmutableList<HanimeInfo>,
    val aiGenerated: ImmutableList<HanimeInfo>,
    val mmd: ImmutableList<HanimeInfo>,
    val cosplay: ImmutableList<HanimeInfo>,
    val watchingNow: ImmutableList<HanimeInfo>,
    val newAnimeTrailer: ImmutableList<HanimeInfo>,
    val timestamp: Long = System.currentTimeMillis(),
    val userId: String
) {
    data class Banner(
        val title: String,
        val description: String?,
        val picUrl: String,
        // 目前网站的策略是，先你吗加载广告，然后再让你跳转
        // 我不敢保证他会把 videoCode 放在哪里，所以暂时可以为空
        val videoCode: String?,
    )
}
