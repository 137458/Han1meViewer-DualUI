package com.yenaly.han1meviewer.logic.model

import androidx.compose.runtime.Immutable

/**
 * 首页一次抓取的完整快照。
 *
 * 各分类列表由解析器一次性构建后不再增删（见 [com.yenaly.han1meviewer.logic.Parser]），
 * 因此对外只暴露只读 [List]，并整体标 [Immutable]：首页按值相等即可跳过未变内容的重组。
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
    val latestHanime: List<HanimeInfo>,
    val latestRelease: List<HanimeInfo>,
    val ecchiAnime: List<HanimeInfo>,
    val shortEpisodeAnime: List<HanimeInfo>,
    val twoPointFiveDAnime: List<HanimeInfo>,
    val threeDCG: List<HanimeInfo>,
    val motionAnime: List<HanimeInfo>,
    val twoDAnime: List<HanimeInfo>,
    val aiGenerated: List<HanimeInfo>,
    val mmd: List<HanimeInfo>,
    val cosplay: List<HanimeInfo>,
    val watchingNow: List<HanimeInfo>,
    val newAnimeTrailer: List<HanimeInfo>,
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
