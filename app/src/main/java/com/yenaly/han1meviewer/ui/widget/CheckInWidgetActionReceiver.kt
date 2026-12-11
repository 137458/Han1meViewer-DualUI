// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import java.time.format.DateTimeFormatter

/**
 * 专门承接桌面小组件「签到」按钮的自定义广播。
 *
 * 在 Manifest 中声明 `android:exported="false"`，只有本应用签发的 [android.app.PendingIntent]
 * 可投递，阻断第三方通过显式 Intent + 猜测 widget id 触发写库。
 */
class CheckInWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != CheckInWidgetProvider.ACTION_CHECK_IN) return
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val mgr = AppWidgetManager.getInstance(context)
        if (id !in mgr.getAppWidgetIds(ComponentName(context, CheckInWidgetProvider::class.java))) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            try {
                withContext(Dispatchers.IO) {
                    val today = LocalDate.now().toString()
                    val curCount = DatabaseRepo.CheckInRecord.getCountByDate(today)
                    if (curCount < CheckInWidgetProvider.DAILY_CHECK_IN_LIMIT) {
                        DatabaseRepo.CheckInRecord.insert(
                            CheckInRecordEntity(
                                date = today,
                                time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                                type = CheckInType.MASTURBATION.storeName,
                                sideDishes = "",
                                feeling = "",
                            ),
                        )
                    }
                }
                CheckInWidgetProvider.refreshWidget(context, mgr, id)
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
