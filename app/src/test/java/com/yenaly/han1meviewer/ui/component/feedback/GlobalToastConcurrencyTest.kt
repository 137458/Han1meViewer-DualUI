package com.yenaly.han1meviewer.ui.component.feedback

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Collections
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * [GlobalToasts] 的并发契约。
 *
 * 单例对外声明可从任意线程调用（下载 Worker、网络拦截器、非 Compose 上下文同样在调用），
 * 因此队列内容、去重结果与 id 分配在多线程下必须确定：
 * - 同一 message + level 并发 show 只留一条，不能因为读改写竞态出现重复条目；
 * - 每条 toast 的 id 全局唯一，不能因为 id 分配非原子而撞号；
 * - 存活条数等于可见上限且并发过程不抛异常。
 *
 * 断言按上述契约写，不按当前实现倒推。
 */
class GlobalToastConcurrencyTest {

    private val threads = 8

    @Before
    fun setUp() {
        GlobalToasts.dismissAll()
    }

    @After
    fun tearDown() {
        GlobalToasts.dismissAll()
    }

    /**
     * 跑 [rounds] 轮：每轮让 [threads] 个线程在屏障上对齐后同时执行 [body]，
     * 汇合后先断言本轮无异常，再用 [assertRound] 校验业务结果并清空队列。
     */
    private fun runRounds(
        rounds: Int,
        body: (round: Int, index: Int) -> Unit,
        assertRound: (round: Int) -> Unit,
    ) {
        val failures = Collections.synchronizedList(mutableListOf<Throwable>())
        val executor = Executors.newFixedThreadPool(threads) { runnable ->
            Thread(runnable, "global-toast-test").apply { isDaemon = true }
        }
        try {
            repeat(rounds) { round ->
                val barrier = CyclicBarrier(threads)
                val tasks = (0 until threads).map { index ->
                    Callable {
                        try {
                            barrier.await(10, TimeUnit.SECONDS)
                            body(round, index)
                        } catch (error: Throwable) {
                            failures.add(error)
                        }
                    }
                }
                executor.invokeAll(tasks).forEach { it.get(15, TimeUnit.SECONDS) }
                assertTrue(
                    "第 $round 轮并发调用抛出了异常：${failures.map { it.toString() }}",
                    failures.isEmpty(),
                )
                assertRound(round)
                GlobalToasts.dismissAll()
            }
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `concurrent show of the same message collapses to a single toast`() {
        runRounds(
            rounds = 40,
            body = { round, _ ->
                GlobalToasts.show("并发同文案-$round", durationMillis = 0)
            },
            assertRound = { round ->
                val toasts = GlobalToasts.toasts.value
                assertEquals(
                    "第 $round 轮：8 个线程同时 show 同一文案后必须只留一条，实际 ${toasts.map { it.message }}",
                    1,
                    toasts.size,
                )
            },
        )
    }

    @Test
    fun `concurrent show of distinct messages keeps unique ids and the visible cap`() {
        runRounds(
            rounds = 40,
            body = { round, index ->
                GlobalToasts.show("并发唯一-$round-$index", durationMillis = 0)
            },
            assertRound = { round ->
                val toasts = GlobalToasts.toasts.value
                assertEquals(
                    "第 $round 轮：存活条数必须等于可见上限 3，实际 ${toasts.map { it.message }}",
                    3,
                    toasts.size,
                )
                assertEquals(
                    "第 $round 轮：存活 toast 的 id 必须互不相同，实际 ${toasts.map { it.id }}",
                    toasts.size,
                    toasts.map { it.id }.toSet().size,
                )
            },
        )
    }
}
