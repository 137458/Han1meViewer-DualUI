package com.yenaly.han1meviewer.logic.model

import androidx.compose.runtime.Immutable

/**
 * 视频卡片的数据契约。
 *
 * 实现类只在构造时接收展示字段，构造后不再改写（[HanimeInfo] 的 itemType 亦为只读），
 * 因此标 [Immutable]：卡片据此按值相等跳过内容未变的列表项重组。
 */
@Immutable
interface VideoItemType {
    val title: String
    val coverUrl: String
    val videoCode: String
    val duration: String?
    val views: String?
    val reviews: String?
    val currentArtist: String?
    val uploadTime: String?
}