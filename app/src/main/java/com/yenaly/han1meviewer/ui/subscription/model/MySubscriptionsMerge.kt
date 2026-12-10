package com.yenaly.han1meviewer.ui.subscription.model

import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.ui.viewmodel.PagedListLoader
import com.yenaly.han1meviewer.ui.viewmodel.PagedListLoader.Companion.mergeByKey

/**
 * 订阅载荷的翻页合并。
 *
 * 翻页边界会重叠：加载下一页期间若有新投稿 / 新订阅，"按时间排序"的两页会在边界返回同一条。
 * 视频侧重复会撞 Lazy key（videoCode）直接崩溃，作者侧重复会让"已订阅作者（N）"随翻页翻倍。
 */
internal fun mergeMySubscriptions(
    cached: MySubscriptions?,
    incoming: MySubscriptions,
): PagedListLoader.Merged<MySubscriptions> {
    val previousArtists = cached?.subscriptions.orEmpty()
    val previousVideos = cached?.subscriptionsVideos.orEmpty()
    // 作者没有 id，站点上的作者名就是稳定键（同一作者的头像地址可能换）
    val (artists, addedArtists) =
        mergeByKey(previousArtists, incoming.subscriptions) { it.artistName }
    val (videos, addedVideos) =
        mergeByKey(previousVideos, incoming.subscriptionsVideos) { it.videoCode }
    return PagedListLoader.Merged(
        payload = MySubscriptions(
            subscriptions = artists,
            subscriptionsVideos = videos,
            maxPage = incoming.maxPage,
        ),
        // 本页只要有作者或视频新增就还有下一页：只有新作者的分页不该被误判成末页
        hasMore = addedArtists > 0 || addedVideos > 0,
        totalPages = incoming.maxPage,
    )
}
