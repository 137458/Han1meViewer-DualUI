// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.search

/** 已生效搜索条件的种类；点击胶囊即清除对应条件。 */
enum class CouiSearchCriterionKind {
    Genre,
    Tag,
    Sort,
    ReleaseDate,
    Duration,
    Brand,
    Broad,
}

/** 条件胶囊的不可变渲染数据，只携带清除所需的种类与最终文案。 */
data class CouiSearchCriterion(
    val kind: CouiSearchCriterionKind,
    val label: String,
)

/**
 * 条件文案的本地化输入。
 *
 * 文案全部由调用方用 stringResource 解析后传入，[couiSearchCriteria] 因此保持纯函数，
 * 可脱离组合环境断言胶囊顺序与格式。
 */
internal data class CouiSearchCriterionLabels(
    val genre: String,
    val tag: String,
    val sort: String,
    val releaseDate: String,
    val duration: String,
    val brand: String,
    val broad: String,
)

/**
 * 把 ViewModel 里的搜索条件摊平为胶囊列表，顺序与 HyperOS 搜索页一致：
 * 类型 → 标签 → 排序 → 发售日期 → 时长 → 品牌 → 宽泛匹配。
 *
 * 名称已在调用方按 searchKey 解析过，解析不到时退化为原始 key（与 HyperOS 行为一致）。
 */
internal fun couiSearchCriteria(
    genreLabel: String?,
    tagCount: Int,
    sortLabel: String?,
    releaseDate: String?,
    durationLabel: String?,
    brandCount: Int,
    broad: Boolean,
    labels: CouiSearchCriterionLabels,
): List<CouiSearchCriterion> = buildList {
    genreLabel?.let {
        add(CouiSearchCriterion(CouiSearchCriterionKind.Genre, "${labels.genre}: $it"))
    }
    if (tagCount > 0) {
        add(CouiSearchCriterion(CouiSearchCriterionKind.Tag, "${labels.tag} ($tagCount)"))
    }
    sortLabel?.let {
        add(CouiSearchCriterion(CouiSearchCriterionKind.Sort, "${labels.sort}: $it"))
    }
    releaseDate?.let {
        add(CouiSearchCriterion(CouiSearchCriterionKind.ReleaseDate, "${labels.releaseDate}: $it"))
    }
    durationLabel?.let {
        add(CouiSearchCriterion(CouiSearchCriterionKind.Duration, "${labels.duration}: $it"))
    }
    if (brandCount > 0) {
        add(CouiSearchCriterion(CouiSearchCriterionKind.Brand, "${labels.brand} ($brandCount)"))
    }
    if (broad) {
        add(CouiSearchCriterion(CouiSearchCriterionKind.Broad, labels.broad))
    }
}