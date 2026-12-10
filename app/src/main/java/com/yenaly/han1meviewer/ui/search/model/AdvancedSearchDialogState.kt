package com.yenaly.han1meviewer.ui.search.model

import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.SearchOption

sealed interface AdvancedSearchDialogState {
    val key: String
    val titleRes: Int

    data class SingleChoice(
        override val key: String,
        override val titleRes: Int,
        val options: List<SearchOption>,
        val selectedIndex: Int,
        val onSelect: (SearchOption) -> Unit,
        val onReset: () -> Unit,
    ) : AdvancedSearchDialogState

    data class MultiChoice(
        override val key: String,
        override val titleRes: Int,
        val scopes: List<SearchScopeSection>,
        val selected: Set<SearchOption>,
        val broad: Boolean,
        val onSave: (Set<SearchOption>, Boolean) -> Unit,
        val onReset: () -> Unit,
        /** 是否展示「模糊搜索」开关；它是标签配对口径，品牌这类单一分组不需要。 */
        val showFuzzySearch: Boolean = true,
    ) : AdvancedSearchDialogState

    data class ReleaseDate(
        override val key: String,
        val options: List<SearchOption>,
        val initialApproximate: String?,
        val initialYear: Int?,
        val initialMonth: Int?,
        val onSaveApproximate: (String?) -> Unit,
        val onSaveSpecific: (Int, Int?) -> Unit,
        val onReset: () -> Unit,
    ) : AdvancedSearchDialogState {
        override val titleRes: Int = R.string.release_date
    }
}