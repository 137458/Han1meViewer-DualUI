package com.yenaly.han1meviewer.ui.playlist.screen

/**
 * 播放列表标题能否提交：新建与编辑两个对话框共用同一口径（T-e-24）。
 *
 * 标题为空（去空白后为空）时服务端只会拒绝请求，所以确认键直接禁用，并把原因写在字段下方。
 */
internal fun isPlaylistTitleSubmittable(values: List<String>): Boolean =
    values.getOrElse(0) { "" }.isNotBlank()
