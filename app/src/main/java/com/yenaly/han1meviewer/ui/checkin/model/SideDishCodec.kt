package com.yenaly.han1meviewer.ui.checkin.model

/**
 * 打卡记录 sideDishes 字段的编解码。
 *
 * 字段存的是「标题 + 视频号」条目串，条目内用 U+001E 分隔标题与视频号。
 * 历史版本用半角逗号连接条目，视频标题里一旦出现逗号就会被拆成两条伪配菜；
 * 新版改用 U+001F 连接（不会出现在用户输入与视频标题中），
 * 读取时仍兼容历史逗号串——已被写坏的记录无法还原，只能按旧规则解读。
 */
object SideDishCodec {

    /** 条目内标题与视频号的分隔符。 */
    const val TITLE_SEPARATOR = "\u001E"

    /** 条目之间的分隔符。 */
    private const val ITEM_SEPARATOR = "\u001F"

    /** 历史版本的条目分隔符。 */
    private const val LEGACY_ITEM_SEPARATOR = ","

    /** 历史版本的标题与视频号分隔符。 */
    private const val LEGACY_TITLE_SEPARATOR = "|"

    /** 把条目列表拼成可落库的字段值。 */
    fun encode(items: List<String>): String = items.joinToString(ITEM_SEPARATOR)

    /** 把字段值拆成条目列表；含新分隔符按新规则拆，否则按历史逗号规则拆。 */
    fun decode(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val separator = if (raw.contains(ITEM_SEPARATOR)) ITEM_SEPARATOR else LEGACY_ITEM_SEPARATOR
        return raw.split(separator).filter { it.isNotBlank() }
    }

    /** 取条目里的标题。 */
    fun titleOf(item: String): String = when {
        item.contains(TITLE_SEPARATOR) -> item.substringBefore(TITLE_SEPARATOR)
        item.contains(LEGACY_TITLE_SEPARATOR) -> item.substringBefore(LEGACY_TITLE_SEPARATOR)
        else -> item
    }

    /** 取条目里的视频号；自定义配菜没有视频号，返回空串。 */
    fun videoCodeOf(item: String): String = when {
        item.contains(TITLE_SEPARATOR) -> item.substringAfter(TITLE_SEPARATOR)
        item.contains(LEGACY_TITLE_SEPARATOR) -> item.substringAfter(LEGACY_TITLE_SEPARATOR, "")
        else -> ""
    }

    /** 生成一条配菜条目；视频号为空时只保留标题。 */
    fun item(title: String, videoCode: String = ""): String =
        if (videoCode.isBlank()) title else title + TITLE_SEPARATOR + videoCode
}
