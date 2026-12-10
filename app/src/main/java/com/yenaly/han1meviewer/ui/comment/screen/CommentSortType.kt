package com.yenaly.han1meviewer.ui.comment.screen

/**
 * 评论排序面板中的选项。
 *
 * [MOST_DISLIKES] 是历史名字：评论数据模型里没有踩数，这条实际按赞数升序排列（即「最少赞」），
 * 所以面板文案用「最少赞」。改名会牵动 COUI 页面的排序映射，暂不动常量名。
 */
enum class CommentSortType {
    LATEST,
    EARLIEST,
    MOST_REPLY,
    MOST_LIKES,
    MOST_DISLIKES,
}
