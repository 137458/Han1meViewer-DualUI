// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R

/**
 * 筛选胶囊与高级搜索面板展示用的发行日期文案。
 *
 * 发给服务端的 date 参数仍是 [com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel.getSearchDate]
 * 的「YYYY 年 M 月」固定口径——搜索结果集依赖它，不随语言变化；这里只负责展示层。
 * 近似范围（「過去 1 年」一类）由服务端选项自带文案，直接透传。
 */
internal fun formatSearchDateLabel(
    approxTime: String?,
    year: Int?,
    month: Int?,
    yearMonthTemplate: String,
    yearTemplate: String,
): String? = when {
    approxTime != null -> approxTime
    year != null && month != null -> yearMonthTemplate.format(year, month)
    year != null -> yearTemplate.format(year)
    else -> null
}

@Composable
internal fun searchDateLabel(approxTime: String?, year: Int?, month: Int?): String? =
    formatSearchDateLabel(
        approxTime = approxTime,
        year = year,
        month = month,
        yearMonthTemplate = stringResource(R.string.search_date_year_month),
        yearTemplate = stringResource(R.string.search_date_year),
    )
