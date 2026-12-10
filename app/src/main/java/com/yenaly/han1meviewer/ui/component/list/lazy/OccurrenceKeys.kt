// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.list.lazy

/**
 * 生成惰性列表键：同一业务标识出现多次时按出现序补 `#n` 后缀。
 *
 * 站点会返回重复的图片地址与同名作者，直接用业务标识作键会让 Lazy 抛
 * `IllegalArgumentException: Key ... was already used`。键只描述条目身份，
 * 列表内容不变时顺序也不变，因此补后缀不会影响复用。
 */
internal fun <T> List<T>.occurrenceKeys(identity: (T) -> String): List<String> {
    val seen = HashMap<String, Int>(size)
    return map { item ->
        val key = identity(item)
        val times = (seen[key] ?: 0) + 1
        seen[key] = times
        if (times == 1) key else "$key#$times"
    }
}
