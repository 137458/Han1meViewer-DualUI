// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T-c-26：AppWidgetProvider 保持 exported 接收系统更新，自定义签到动作必须隔离到非导出 Receiver。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class CheckInWidgetSecurityTest {

    @Test
    fun `widget check-in action receiver is declared non-exported while provider remains exported`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_RECEIVERS,
        )
        val receivers = pkgInfo.receivers.orEmpty()

        val provider = receivers.firstOrNull {
            it.name == CheckInWidgetProvider::class.java.name
        }
        assertNotNull("CheckInWidgetProvider must be registered in manifest", provider)
        assertTrue("AppWidgetProvider must remain exported for system updates", provider!!.exported)

        val actionReceiver = receivers.firstOrNull {
            it.name == "${CheckInWidgetProvider::class.java.`package`?.name}.CheckInWidgetActionReceiver"
        }
        assertNotNull(
            "CheckInWidgetActionReceiver must be registered separately to handle ACTION_CHECK_IN",
            actionReceiver,
        )
        assertFalse(
            "CheckInWidgetActionReceiver must be exported=false so third-party apps cannot send ACTION_CHECK_IN",
            actionReceiver!!.exported,
        )
    }

    @Test
    fun `check-in button intent targets non-exported action receiver with widget id`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val intent = CheckInWidgetProvider.buildCheckInIntent(context, appWidgetId = 42)

        assertEquals(CheckInWidgetProvider.ACTION_CHECK_IN, intent.action)
        assertEquals(CheckInWidgetActionReceiver::class.java.name, intent.component?.className)
        assertEquals(42, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
    }
}
