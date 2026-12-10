package com.yenaly.han1meviewer.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.CheckInType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class CheckInWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_CHECK_IN = "com.yenaly.han1meviewer.ACTION_WIDGET_CHECK_IN"

        /** 单日签到记录上限，与小组件「签到」按钮的既有语义一致。 */
        private const val DAILY_CHECK_IN_LIMIT = 20
    }

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        launchAsync {
            for (id in ids) refresh(context, mgr, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_CHECK_IN) return
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val mgr = AppWidgetManager.getInstance(context)
        // 该 action 不声明在 intent-filter 里，正常路径只有小组件自己的显式 PendingIntent；
        // 但 receiver 仍需 exported（系统 APPWIDGET_UPDATE 由宿主显式投递），第三方仍可指定
        // 组件显式发送本 action，所以只接受本应用已注册的 widget id，其余来源静默丢弃。
        if (id !in mgr.getAppWidgetIds(ComponentName(context, CheckInWidgetProvider::class.java))) {
            return
        }
        launchAsync {
            withContext(Dispatchers.IO) {
                val t = LocalDate.now().toString()
                val curCount = DatabaseRepo.CheckInRecord.getCountByDate(t)
                if (curCount < DAILY_CHECK_IN_LIMIT) {
                    DatabaseRepo.CheckInRecord.insert(
                        CheckInRecordEntity(
                            date = t,
                            time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                            type = CheckInType.MASTURBATION.storeName,
                            sideDishes = "",
                            feeling = ""
                        )
                    )
                }
            }
            refresh(context, mgr, id)
        }
    }

    /**
     * 用 [goAsync] 把一次广播的处理窗口延长到协程结束：广播返回后进程随时可能被回收，
     * 数据库写入不能挂在没有宿主的独立 scope 上。每次广播自建 scope 并在结束时 finish，
     * 不再有随实例长期存活、永不取消的 scope。
     */
    private fun launchAsync(block: suspend () -> Unit) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            try {
                block()
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private suspend fun refresh(c: Context, mgr: AppWidgetManager, id: Int) {
        val (today, days, total, best) = withContext(Dispatchers.IO) {
            val m = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
            val t = DatabaseRepo.CheckInRecord.getCountByDate(LocalDate.now().toString())
            val dDates = DatabaseRepo.CheckInRecord.getMonthlyCheckedDates(m)
            val d = dDates.size
            val tot = DatabaseRepo.CheckInRecord.getMonthlyCheckInTotal(m)
            var s = 0; var cur = 0
            val recs = DatabaseRepo.CheckInRecord.getRecordsBetween(
                YearMonth.now().atDay(1).toString(),
                YearMonth.now().atEndOfMonth().toString()
            )
            val map = mutableMapOf<String, Int>()
            recs.forEach { map[it.date] = (map[it.date] ?: 0) + 1 }
            for (day in 1..YearMonth.now().lengthOfMonth()) {
                val dt = YearMonth.now().atDay(day)
                if ((map[dt.toString()] ?: 0) > 0) { cur++; s = maxOf(s, cur) } else cur = 0
            }
            listOf(t, d, tot, s)
        }

        val views = RemoteViews(c.packageName, R.layout.checkin_widget)

        views.setTextViewText(R.id.tv_today, c.getString(R.string.counts, today))
        views.setTextViewText(R.id.tv_today_label, c.getString(R.string.widget_today_label))
        views.setTextViewText(R.id.tv_month_stats, "${c.getString(R.string.days, days)} / ${c.getString(R.string.counts, total)}")
        views.setTextViewText(R.id.tv_streak, "${c.getString(R.string.best_streak)} ${c.getString(R.string.days, best)}")
        views.setTextViewText(R.id.btn_checkin, c.getString(R.string.checkin))

        val ci = Intent(c, CheckInWidgetProvider::class.java).apply {
            action = ACTION_CHECK_IN; putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
        views.setOnClickPendingIntent(R.id.btn_checkin, PendingIntent.getBroadcast(
            c, id, ci, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ))

        val oi = c.packageManager.getLaunchIntentForPackage(c.packageName)
        if (oi != null) {
            oi.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(
                c, id + 1000, oi, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ))
        }

        mgr.updateAppWidget(id, views)
    }
}
