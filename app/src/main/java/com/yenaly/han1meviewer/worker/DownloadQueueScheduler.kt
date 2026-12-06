// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.worker

import com.yenaly.han1meviewer.logic.state.DownloadState

/**
 * 并发下载队列与槽位状态机（纯内存、无 Android 依赖，便于单测）。
 *
 * 设计要点：
 * 1. 每次激活分配唯一递增 [Ticket.token]，任务协程结束回传自己的 token；
 *    旧协程的延迟回调不会误删同 key 的新任务（否则槽位会被别人的 finally 释放）；
 * 2. 排队顺序由 [Priority] 决定：正在下载被打断重排的任务插队，其余按到达顺序；
 * 3. 排队项保留 redownload 标记，被推进时按原意图启动，不会降级成普通下载；
 * 4. 所有变更方法都串行在锁内，调用方只消费返回的 [Ticket] 列表去启动下载。
 */
class DownloadQueueScheduler<T>(
    private val keyOf: (T) -> String,
    initialLimit: Int,
) {

    enum class Priority {
        /** 之前处于下载中、需要优先补回槽位的任务 */
        High,
        Normal,
    }

    data class Ticket<T>(val token: Long, val task: T, val redownload: Boolean)

    /** admit 的判定结果类型：调用方据 [Admission.decision] 决定是启动、排队还是忽略 */
    enum class Decision {
        /** key 已在活跃或排队中 */
        Duplicate,

        /** 状态不可调度（暂停/已完成/失败） */
        Ignored,

        /** 已占用槽位，调用方应立即启动 */
        Start,

        /** 已进入等待队列，调用方只需落库占位 */
        Wait,
    }

    /**
     * @property ticket [Decision.Start] 时非空，其余情况为 null
     */
    data class Admission<T>(val decision: Decision, val ticket: Ticket<T>? = null)

    data class Pause<T>(
        val stopped: Ticket<T>?,
        val wasWaiting: Boolean,
        val promoted: List<Ticket<T>>,
    )

    data class Resume<T>(val evicted: List<Ticket<T>>, val started: Ticket<T>?)

    data class Cancel<T>(val removed: Ticket<T>?, val promoted: List<Ticket<T>>)

    var maxConcurrent: Int = normalizeLimit(initialLimit)
        private set

    private var nextToken = 0L
    private val active = linkedMapOf<String, Ticket<T>>()
    private val waiting = ArrayDeque<Waiting<T>>()

    private data class Waiting<T>(val task: T, val redownload: Boolean)

    val activeCount: Int
        get() = synchronized(this) { active.size }

    val waitingCount: Int
        get() = synchronized(this) { waiting.size }

    val activeKeys: List<String>
        get() = synchronized(this) { active.keys.toList() }

    val waitingKeys: List<String>
        get() = synchronized(this) { waiting.map { keyOf(it.task) } }

    fun contains(key: String): Boolean = synchronized(this) {
        key in active || waiting.any { keyOf(it.task) == key }
    }

    /** 当前活跃任务的 token；key 不活跃时为 null */
    fun tokenOf(key: String): Long? = synchronized(this) { active[key]?.token }

    fun setLimit(rawLimit: Int): List<Ticket<T>> = synchronized(this) {
        maxConcurrent = normalizeLimit(rawLimit)
        promote()
    }

    /**
     * @param state 数据库里的当前状态：只有下载中/排队中/未知的任务参与调度
     * @param priority 优先级，仅影响排队位置
     */
    fun admit(
        task: T,
        priority: Priority = Priority.Normal,
        redownload: Boolean = false,
        state: DownloadState = DownloadState.Unknown,
    ): Admission<T> = synchronized(this) {
        val key = keyOf(task)
        if (key in active || waiting.any { keyOf(it.task) == key }) {
            return@synchronized Admission(Decision.Duplicate)
        }
        val schedulable = state == DownloadState.Downloading ||
                state == DownloadState.Queued ||
                state == DownloadState.Unknown
        if (!schedulable) return@synchronized Admission(Decision.Ignored)
        if (active.size < maxConcurrent) {
            return@synchronized Admission(Decision.Start, activate(key, task, redownload))
        }
        val entry = Waiting(task, redownload)
        if (priority == Priority.High) waiting.addFirst(entry) else waiting.addLast(entry)
        Admission(Decision.Wait)
    }

    /** 暂停：活跃任务移出并释放槽位；排队任务只从队列里摘掉 */
    fun pause(key: String): Pause<T> = synchronized(this) {
        val stopped = active.remove(key)
        val wasWaiting = waiting.any { keyOf(it.task) == key }
        if (wasWaiting) waiting.removeAll { keyOf(it.task) == key }
        Pause(stopped, wasWaiting, promote())
    }

    /** 取消/删除：活跃与排队都要清掉，并立即补齐空槽 */
    fun cancel(key: String): Cancel<T> = synchronized(this) {
        val removed = active.remove(key)
        waiting.removeAll { keyOf(it.task) == key }
        Cancel(removed, promote())
    }

    /**
     * 恢复：若并发已满，先把最老的活跃任务挤回排队（按普通优先级排队），
     * 再让目标任务立刻开跑——保证"点击恢复"立刻有反应。
     */
    fun resume(task: T): Resume<T> = synchronized(this) {
        val key = keyOf(task)
        if (key in active) return@synchronized Resume(emptyList(), null)
        waiting.removeAll { keyOf(it.task) == key }
        val evicted = mutableListOf<Ticket<T>>()
        while (active.size >= maxConcurrent && active.isNotEmpty()) {
            val (oldestKey, oldest) = active.entries.first()
            active.remove(oldestKey)
            waiting.addLast(Waiting(oldest.task, oldest.redownload))
            evicted += oldest
        }
        Resume(evicted, activate(key, task, redownload = false))
    }

    /**
     * 任务协程结束（成功/失败/取消都会走到）：只有 token 与当前活跃记录一致
     * 才释放槽位，避免被 REPLACE 掉的旧协程释放新任务的槽位。
     */
    fun finish(key: String, token: Long): List<Ticket<T>> = synchronized(this) {
        val current = active[key] ?: return@synchronized emptyList()
        if (current.token != token) return@synchronized emptyList()
        active.remove(key)
        promote()
    }

    /** 只补齐空槽，不改动任何任务的归属（供消息循环自愈调用） */
    fun drain(): List<Ticket<T>> = synchronized(this) { promote() }

    private fun promote(): List<Ticket<T>> {
        if (waiting.isEmpty()) return emptyList()
        val promoted = mutableListOf<Ticket<T>>()
        while (active.size < maxConcurrent && waiting.isNotEmpty()) {
            val entry = waiting.removeFirst()
            promoted += activate(keyOf(entry.task), entry.task, entry.redownload)
        }
        return promoted
    }

    private fun activate(key: String, task: T, redownload: Boolean): Ticket<T> {
        val ticket = Ticket(++nextToken, task, redownload)
        active[key] = ticket
        return ticket
    }

    companion object {
        /**
         * 并发上限语义：<= 0 视为不限制（设置页用 0/负数表示"不限"），
         * 统一折算成 [Int.MAX_VALUE] 避免各处重复判断。
         */
        fun normalizeLimit(value: Int): Int = if (value > 0) value else Int.MAX_VALUE
    }
}
