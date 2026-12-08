package com.yenaly.han1meviewer.logic

import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimePreview

/**
 * 將「新番預告」搜索結果轉換成預覽頁使用的數據。
 *
 * 搜索結果只提供封面、標題、影片代碼和發佈日期；其餘欄位會在預覽頁
 * 顯示對應卡片時，再從影片詳情頁補充。
 */
fun Parser.hanimePreviewFromSearch(list: List<HanimeInfo>): HanimePreview {
    return HanimePreview(
        headerPicUrl = list.firstOrNull()?.coverUrl,
        hasPrevious = false,
        hasNext = false,
        latestHanime = list,
        previewInfo = list.map { it.toPreviewInfo() },
    )
}

private fun HanimeInfo.toPreviewInfo(): HanimePreview.PreviewInfo {
    return HanimePreview.PreviewInfo(
        // 搜索結果只有中文短標題，先用 videoTitle 展示；詳情補全後再拆成主副標題。
        title = null,
        videoTitle = title,
        coverUrl = coverUrl,
        introduction = null,
        brand = currentArtist?.takeIf { it.isNotBlank() },
        releaseDate = uploadTime,
        videoCode = videoCode,
        tags = emptyList(),
        relatedPicsUrl = emptyList(),
    )
}
