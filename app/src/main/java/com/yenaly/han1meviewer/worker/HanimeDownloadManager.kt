package com.yenaly.han1meviewer.worker

import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.dao.DownloadDatabase
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.util.ext.applicationContext
import com.yenaly.han1meviewer.util.net.runSuspendCatching
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.milliseconds

/**
 * 下载任务调度器。
 *
 * 并发上限、优先级排队、暂停/恢复/取消语义全部由 [DownloadQueueScheduler]
 * （纯状态机，可单测）决定；这里只负责把调度结果落到 WorkManager 与数据库上。
 *
 * 调度器自身用锁保护状态；本类的消息循环协程负责"顺序"决策（添加/暂停/恢复/
 * 删除/上限变更），任务协程结束只用自己的 [DownloadQueueScheduler.Ticket.token]
 * 释放槽位——旧协程不会误放被 REPLACE 掉的新任务的槽位。
 */
object HanimeDownloadManager {

    private const val TAG = "HanimeDownloadManager"

    const val MAX_CONCURRENT_DOWNLOAD_DEF = 2

    /** 轮询 WorkManager 任务状态的间隔 */
    private const val WORK_COMPLETION_POLL_INTERVAL_MS = 5_000L

    /** 任务异常终止（DB 未终态化）后的自动重排次数上限，超过则标记失败，防止死循环 */
    private const val MAX_ANOMALY_RELAUNCH = 3

    /**
     * 动态并发槽位门控：全生命周期保持单一实例与同一把锁，避免在 setter 中替换
     * Semaphore 对象导致在途任务释放旧信号量、新旧并发上限相互穿透。
     */
    @OptIn(InternalCoroutinesApi::class)
    internal class DynamicPermitGate(initialLimit: Int) {
        private val lock = Any()
        private var limit = DownloadQueueScheduler.normalizeLimit(initialLimit)
        private var active = 0
        private val waiters = ArrayDeque<CancellableContinuation<Unit>>()

        val activePermits: Int
            get() = synchronized(lock) { active }

        val currentLimit: Int
            get() = synchronized(lock) { limit }

        fun setLimit(newLimit: Int) {
            val normalized = DownloadQueueScheduler.normalizeLimit(newLimit)
            val toResume = mutableListOf<Pair<CancellableContinuation<Unit>, Any>>()
            synchronized(lock) {
                limit = normalized
                drainWaitersLocked(toResume)
            }
            toResume.forEach { (cont, token) -> cont.completeResume(token) }
        }

        suspend fun <T> withPermit(block: suspend () -> T): T {
            acquire()
            try {
                return block()
            } finally {
                release()
            }
        }

        suspend fun acquire() {
            val immediate = synchronized(lock) {
                if (active < limit) {
                    active++
                    true
                } else {
                    false
                }
            }
            if (immediate) return
            suspendCancellableCoroutine { cont ->
                var token: Any? = null
                synchronized(lock) {
                    if (active < limit) {
                        token = cont.tryResume(Unit)
                        if (token != null) active++
                    } else {
                        waiters.addLast(cont)
                    }
                }
                if (token != null) {
                    cont.completeResume(token)
                } else {
                    cont.invokeOnCancellation {
                        synchronized(lock) { waiters.remove(cont) }
                    }
                }
            }
        }

        fun release() {
            val toResume = mutableListOf<Pair<CancellableContinuation<Unit>, Any>>()
            synchronized(lock) {
                if (active > 0) active--
                drainWaitersLocked(toResume)
            }
            toResume.forEach { (cont, token) -> cont.completeResume(token) }
        }

        private fun drainWaitersLocked(
            toResume: MutableList<Pair<CancellableContinuation<Unit>, Any>>,
        ) {
            while (active < limit && waiters.isNotEmpty()) {
                val next = waiters.removeFirst()
                val token = next.tryResume(Unit)
                if (token != null) {
                    active++
                    toResume += next to token
                }
            }
        }
    }

    internal fun taskKey(videoCode: String, quality: String?): String {
        val normalizedQuality = quality.orEmpty().trim()
        return if (normalizedQuality.isEmpty()) videoCode else "${videoCode}_${normalizedQuality}"
    }

    private fun taskKey(args: HanimeDownloadWorker.Args): String = taskKey(args.videoCode, args.quality)

    // 注意：必须声明在 maxConcurrentDownloadCount 之前——
    // 其 setter 会 trySend / setLimit，而 init 块按声明顺序执行
    private val downloadChannel = Channel<DownloadMsg>(capacity = Channel.UNLIMITED)

    // 统一并发槽位门控（与调度器上限同源，作为第二道闸）
    private val permitGate = DynamicPermitGate(1)

    /** 待生效的并发上限：setter 可能来自任意线程，只在消息循环里落进调度器 */
    @Volatile
    private var pendingLimit = 1

    // Channel 内部状态：活跃槽位与等待队列，顺序由优先级决定
    private val scheduler = DownloadQueueScheduler<HanimeDownloadWorker.Args>(
        keyOf = ::taskKey,
        initialLimit = 1,
    )

    var maxConcurrentDownloadCount = 0
        set(value) {
            field = DownloadQueueScheduler.normalizeLimit(value)
            pendingLimit = field
            permitGate.setLimit(field)
            // 并发数变化（尤其是调大）后立即尝试推进等待队列，
            // 否则要等到下一个活跃任务完成才会有任务被拉起
            downloadChannel.trySend(DownloadMsg.ProcessNext)
        }

    // 必须惰性取用：R8 混淆后本对象的 <clinit> 可能早于 Application.onCreate 执行，
    // 此时 lateinit 的 applicationContext 尚未赋值，静态初始化访问会直接崩溃（P6H-1 实测）。
    private val workManager by lazy { WorkManager.getInstance(applicationContext) }

    // 任务异常终止后的重排次数（taskKey -> 次数），用于防止病态任务无限重排
    private val anomalyRelaunchCounts = mutableMapOf<String, Int>()

    // 协程 Scope，用于管理 channel 与任务协程
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Channel 消息类型
    private sealed class DownloadMsg {
        /**
         * 添加下载任务
         */
        data class Add(
            val args: HanimeDownloadWorker.Args,
            val redownload: Boolean = false,
            val waiting: Boolean = false,
            val state: DownloadState = DownloadState.Unknown
        ) : DownloadMsg()

        /**
         * 恢复下载任务（暂停 => 下载）
         */
        data class Resume(val args: HanimeDownloadWorker.Args) : DownloadMsg()

        /**
         * 停止下载任务
         */
        data class Stop(val args: HanimeDownloadWorker.Args) : DownloadMsg()

        /**
         * 删除下载任务
         */
        data class Delete(val args: HanimeDownloadWorker.Args) : DownloadMsg()

        /**
         * 处理下一个任务
         */
        data object ProcessNext : DownloadMsg()
    }

    init {
        scope.launch {
            for (msg in downloadChannel) {
                // 并发上限可能刚被设置页改过，先同步给调度器
                applyPendingLimit()
                when (msg) {
                    is DownloadMsg.Add -> handleAdd(msg)
                    is DownloadMsg.Resume -> handleResume(msg.args)
                    is DownloadMsg.Stop -> handleStop(msg.args)
                    is DownloadMsg.Delete -> handleDelete(msg.args)
                    DownloadMsg.ProcessNext -> Unit
                }
                // 自愈：每处理完一条消息都补齐空槽。
                // 否则一旦出现"槽位被误占/无人触发 ProcessNext"的情况（比如历史版本的
                // 观察者泄漏），等待队列里的任务会在有空位时也永远无人启动。
                launchAll(scheduler.drain())
            }
        }
    }

    /**
     * 初始化，加载所有正在下载的任务
     */
    suspend fun init() {
        Log.d(TAG, "init")
        // 用 Preferences 里的值初始化，保证 0 会被转换成 Int.MAX_VALUE。
        // 读取偏好需要 Context，因此从 <clinit> 移到此处（由 AppSession 在进程就绪后调用）。
        maxConcurrentDownloadCount = Preferences.downloadCountLimit
        val allDownloading =
            DownloadDatabase.instance.hanimeDownloadDao.loadAllDownloadingHanimeOnce()
        allDownloading.forEach { entity ->
            val args = HanimeDownloadWorker.Args.fromEntity(entity)
            // addTask
            downloadChannel.send(DownloadMsg.Add(args, state = entity.state))
        }
    }

    /**
     * 添加下载任务
     */
    fun addTask(
        args: HanimeDownloadWorker.Args,
        redownload: Boolean = false, waiting: Boolean = false
    ) {
        scope.launch { downloadChannel.send(DownloadMsg.Add(args, redownload, waiting)) }
    }

    /**
     * 恢复下载任务
     */
    fun resumeTask(entity: HanimeDownloadEntity) {
        val args = HanimeDownloadWorker.Args.fromEntity(entity)
        scope.launch { downloadChannel.send(DownloadMsg.Resume(args)) }
    }

    /**
     * 停止下载任务
     */
    fun stopTask(entity: HanimeDownloadEntity) {
        val args = HanimeDownloadWorker.Args.fromEntity(entity)
        scope.launch { downloadChannel.send(DownloadMsg.Stop(args)) }
    }

    /**
     * 删除下载任务
     */
    fun deleteTask(entity: HanimeDownloadEntity) {
        val args = HanimeDownloadWorker.Args.fromEntity(entity)
        scope.launch { downloadChannel.send(DownloadMsg.Delete(args)) }
    }

    private suspend fun handleAdd(msg: DownloadMsg.Add) {
        val args = msg.args
        if (msg.waiting) {
            // 占位路径（只入库不下载）：不占调度槽位，避免占位任务挤掉真实下载
            Log.d(TAG, "占位任务仅入库：${args.videoCode}")
            enqueueWaitingWork(args, msg.redownload)
            return
        }
        val priority = if (msg.state == DownloadState.Downloading) {
            // 之前处于下载中的任务优先补回槽位
            DownloadQueueScheduler.Priority.High
        } else {
            DownloadQueueScheduler.Priority.Normal
        }
        val admission = scheduler.admit(args, priority, msg.redownload, msg.state)
        when (admission.decision) {
            DownloadQueueScheduler.Decision.Duplicate ->
                Log.d(TAG, "任务已存在（下载中或队列中）：${args.videoCode}")

            DownloadQueueScheduler.Decision.Ignored ->
                Log.d(TAG, "任务状态不可调度：${args.videoCode}, state=${msg.state}")

            DownloadQueueScheduler.Decision.Start -> {
                val ticket = admission.ticket ?: return
                Log.d(TAG, "添加任务：${args.videoCode}")
                launchDownload(ticket)
            }

            DownloadQueueScheduler.Decision.Wait -> {
                Log.d(TAG, "任务已满，加入等待队列：${args.videoCode}")
                enqueueWaitingWork(args, msg.redownload)
            }
        }
    }

    private suspend fun handleResume(args: HanimeDownloadWorker.Args) {
        val outcome = scheduler.resume(args)
        val started = outcome.started
        if (started == null) {
            Log.d(TAG, "任务已在下载中，无需恢复：${args.videoCode}")
            return
        }
        // 并发已满：先把最老的活跃任务挤回等待队列（标记 Queued），再让目标立刻开跑
        outcome.evicted.forEach { evicted ->
            Log.d(TAG, "任务已满，暂停任务：${evicted.task.videoCode}")
            stopWork(evicted.task)
            markQueued(evicted.task)
        }
        Log.d(TAG, "恢复任务：${args.videoCode}")
        launchDownload(started)
    }

    private suspend fun handleStop(args: HanimeDownloadWorker.Args) {
        val key = taskKey(args)
        val outcome = scheduler.pause(key)
        val stopped = outcome.stopped
        if (stopped != null) {
            Log.d(TAG, "停止任务：$key")
            stopWork(stopped.task)
        } else {
            if (outcome.wasWaiting) {
                Log.d(TAG, "停止排队中的任务：$key")
            } else {
                Log.e(TAG, "停止任务，不应该走到这里：$key")
            }
            markPaused(args)
        }
        launchAll(outcome.promoted)
    }

    private suspend fun handleDelete(args: HanimeDownloadWorker.Args) {
        val key = taskKey(args)
        val outcome = scheduler.cancel(key)
        if (outcome.removed != null) {
            Log.d(TAG, "从正在下载列表中删除任务：$key")
        } else {
            Log.d(TAG, "从等待队列中删除任务：$key")
        }
        deleteWork(args)
        launchAll(outcome.promoted)
    }

    /** 把 setter 写入的并发上限同步给调度器，并立即拉起可运行的任务 */
    private fun applyPendingLimit() {
        val limit = pendingLimit
        if (limit != scheduler.maxConcurrent) {
            launchAll(scheduler.setLimit(limit))
        }
    }

    private fun launchAll(tickets: List<DownloadQueueScheduler.Ticket<HanimeDownloadWorker.Args>>) {
        tickets.forEach { launchDownload(it) }
    }

    /**
     * 启动下载任务：占用动态并发槽位、启动 WorkManager 任务并等待其结束。
     */
    private fun launchDownload(ticket: DownloadQueueScheduler.Ticket<HanimeDownloadWorker.Args>) {
        val args = ticket.task
        val key = taskKey(args)
        scope.launch {
            try {
                // 使用单一 permitGate 实例，避免运行期替换 Semaphore 导致槽位计数失真
                permitGate.withPermit {
                    Log.d(TAG, "launchDownload (start): $key, token=${ticket.token}")
                    // 启动 WorkManager 任务
                    val workId = startWork(args, ticket.redownload)
                    Log.d(
                        TAG,
                        "WorkManager 已入队：key=$key, workId=$workId, " +
                                "redownload=${ticket.redownload}"
                    )
                    // 轮询等待 WorkManager 任务完成
                    awaitWorkCompletion(key, workId.toString())
                }
            } catch (e: CancellationException) {
                // 本协程被取消才真正向上抛（finally 仍会清理槽位）
                currentCoroutineContext().ensureActive()
                Log.e(TAG, "launchDownload 异常：$key", e)
            } catch (t: Throwable) {
                // startWork / 等待过程中的意外异常不能让槽位永久泄漏
                Log.e(TAG, "launchDownload 异常：$key", t)
            } finally {
                // 只释放自己那份槽位：token 不匹配说明任务已被 REPLACE 重排
                val promoted = scheduler.finish(key, ticket.token)
                Log.d(TAG, "launchDownload (end): $key")
                // 对账：work 结束后 DB 仍是 Queued/Downloading，说明 worker 未能
                // 正常终态化（典型：finally 写库被协程取消打断）。重新入队重试，
                // 而不是把任务留在"卡在队列中"的孤儿状态。
                withContext(NonCancellable) {
                    val entity = DatabaseRepo.HanimeDownload.find(
                        args.videoCode, args.quality.orEmpty()
                    )
                    if (entity != null && (
                                entity.state == DownloadState.Queued ||
                                entity.state == DownloadState.Downloading ||
                                // Unknown: UI 占位入库的新任务，若 Worker 异常终止也可安全重排
                                entity.state == DownloadState.Unknown
                                )
                    ) {
                        val count = anomalyRelaunchCounts.merge(key, 1, Int::plus) ?: 1
                        if (count <= MAX_ANOMALY_RELAUNCH) {
                            Log.w(
                                TAG,
                                "任务异常终止（state=${entity.state}），重新入队：$key " +
                                        "($count/$MAX_ANOMALY_RELAUNCH)"
                            )
                            downloadChannel.trySend(DownloadMsg.Add(args, state = entity.state))
                        } else {
                            Log.e(TAG, "任务反复异常终止，标记为失败：$key")
                            anomalyRelaunchCounts.remove(key)
                            DatabaseRepo.HanimeDownload.update(
                                entity.copy(state = DownloadState.Failed)
                            )
                        }
                    } else {
                        anomalyRelaunchCounts.remove(key)
                    }
                }
                launchAll(promoted)
                downloadChannel.trySend(DownloadMsg.ProcessNext)
            }
        }
    }

    /**
     * 开启下载任务
     */
    private suspend fun startWork(
        args: HanimeDownloadWorker.Args,
        redownload: Boolean = false,
        waiting: Boolean = false,
        delete: Boolean = false
    ) = HanimeDownloadWorker.build(constraintsRequired = !delete) {
            setInputData(
                workDataOf(
                    HanimeDownloadWorker.QUALITY to args.quality,
                    HanimeDownloadWorker.DOWNLOAD_URL to args.downloadUrl,
                    HanimeDownloadWorker.VIDEO_TYPE to args.videoType,
                    HanimeDownloadWorker.HANIME_NAME to args.hanimeName,
                    HanimeDownloadWorker.VIDEO_CODE to args.videoCode,
                    HanimeDownloadWorker.COVER_URL to args.coverUrl,
                    HanimeDownloadWorker.GROUP_ID to (args.groupId ?: HanimeDownloadWorker.NO_GROUP_ID),
                    HanimeDownloadWorker.REDOWNLOAD to redownload,
                    HanimeDownloadWorker.IN_WAITING_QUEUE to waiting,
                    HanimeDownloadWorker.DELETE to delete
                )
            )
        }.apply {
            val workName = taskKey(args)
            workManager.beginUniqueWork(
                workName, ExistingWorkPolicy.REPLACE, this
            ).enqueue().await()
        }.id

    /**
     * 取消正在执行的 WorkManager 任务
     */
    private suspend fun stopWork(args: HanimeDownloadWorker.Args) {
        val workName = taskKey(args)
        runSuspendCatching {
            workManager.cancelUniqueWork(workName).await()
            if (workName != args.videoCode) {
                workManager.cancelUniqueWork(args.videoCode).await()
            }
            markPaused(args)
            Log.d(TAG, "stopWork (cancelUniqueWork): $workName")
        }.onFailure { t -> // 上述方法可能无法取消任务
            t.printStackTrace()
            markPaused(args)
        }
    }

    private suspend fun markQueued(args: HanimeDownloadWorker.Args) {
        DatabaseRepo.HanimeDownload.find(args.videoCode, args.quality.orEmpty())?.let { entity ->
            DatabaseRepo.HanimeDownload.update(entity.copy(state = DownloadState.Queued))
        }
    }

    private suspend fun enqueueWaitingWork(
        args: HanimeDownloadWorker.Args,
        redownload: Boolean = false
    ) {
        val entity = DatabaseRepo.HanimeDownload.find(args.videoCode, args.quality.orEmpty())
        if (entity == null) {
            Log.d(TAG, "入库占位 work 已入队（waiting=true）：videoCode=${args.videoCode}")
            startWork(args, redownload = redownload, waiting = true)
        } else {
            Log.d(TAG, "占位 work 无需创建（DB 已有记录），仅标记 Queued：videoCode=${args.videoCode}")
            DatabaseRepo.HanimeDownload.update(entity.copy(state = DownloadState.Queued))
        }
    }

    private suspend fun markPaused(args: HanimeDownloadWorker.Args) {
        DatabaseRepo.HanimeDownload.find(args.videoCode, args.quality.orEmpty())?.let { entity ->
            if (entity.state != DownloadState.Finished) {
                DatabaseRepo.HanimeDownload.update(entity.copy(state = DownloadState.Paused))
            }
        }
    }

    /**
     * 删除下载任务
     *
     * 删除操作交给 WorkManager 处理
     */
    private suspend fun deleteWork(args: HanimeDownloadWorker.Args) = startWork(args, delete = true)

    /**
     * 等待指定 work 结束。
     *
     * 旧实现用 LiveData observeForever 按 workId 过滤 unique work 列表，存在两个问题：
     * 1. work 被 REPLACE（同名重新入队）或被清理后，旧的 workId 从 unique name
     *    列表里永远消失，观察者永远匹配不到，协程永久挂起，信号量许可和
     *    调度器槽位被永久占用（僵尸槽位），等待队列再也无法推进；
     * 2. 观察依赖 Room InvalidationTracker 的推送，一旦漏推同样挂死。
     *
     * 改为轮询 WorkManager 真值：任务结束（含 CANCELLED）或 workId 消失
     * （被替换/删除，原 work 不可能继续下载）都视为结束，不会永久挂起。
     */
    private suspend fun awaitWorkCompletion(workName: String, workId: String) {
        while (true) {
            val infos = try {
                workManager.getWorkInfosForUniqueWork(workName).awaitFuture()
            } catch (e: CancellationException) {
                // 只有"本协程"被取消才向上抛；future 自身被取消（少见）
                // 在 JVM 上同样是 CancellationException，需区分，否则任务会脱离管理
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "awaitWorkCompletion future 被取消：$workName")
                null
            } catch (t: Throwable) {
                // 查询失败（瞬时 binder 异常等）不视为结束，下轮重试
                Log.w(TAG, "awaitWorkCompletion 查询失败：$workName, ${t.message}")
                null
            }
            if (infos != null) {
                val info = infos.firstOrNull { it.id.toString() == workId }
                if (info == null || info.state.isFinished) {
                    Log.d(TAG, "任务结束：$workName (state=${info?.state})")
                    return
                }
            }
            delay(WORK_COMPLETION_POLL_INTERVAL_MS.milliseconds)
        }
    }

    /**
     * 挂起等待 ListenableFuture 完成。
     *
     * 用 Futures.addCallback 而非 addListener+get()：
     * 回调只在 future 完成后触发、直接把值/异常传给协程，
     * 全程无任何潜在阻塞调用（IDE 也不会再报
     * "Possibly blocking call in non-blocking context"）。
     * 直接执行器下，回调运行在完成 future 的线程上。
     */
    private suspend fun <T> ListenableFuture<T>.awaitFuture(): T =
        suspendCancellableCoroutine { cont ->
            Futures.addCallback(
                this,
                object : FutureCallback<T> {
                    override fun onSuccess(result: T) {
                        cont.resume(result)
                    }

                    override fun onFailure(t: Throwable) {
                        cont.resumeWithException(t)
                    }
                },
            ) { it.run() }
            cont.invokeOnCancellation { cancel(false) }
        }
}
