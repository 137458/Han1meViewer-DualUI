package com.yenaly.han1meviewer.screenshot

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import java.util.Locale

internal object ScreenshotTestHelper {
    private val roborazziOptions = RoborazziOptions()

    @Volatile
    private var imageLoaderInitialized = false

    fun initTestEnvironment() {
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
        val context: Context = ApplicationProvider.getApplicationContext<Application>()
        AppDataStore.init(context)
        if (!imageLoaderInitialized) {
            imageLoaderInitialized = true
            SingletonImageLoader.setSafe { ctx ->
                ImageLoader.Builder(ctx)
                    .components {
                        add(
                            Interceptor { chain ->
                                val req = chain.request
                                val data = req.data.toString()
                                if (data.startsWith("http")) {
                                    SuccessResult(
                                        image = ColorImage(
                                            color = 0xFFDAD5DD.toInt(),
                                            width = 320,
                                            height = 180,
                                        ),
                                        request = req,
                                        dataSource = DataSource.MEMORY,
                                    )
                                } else {
                                    chain.proceed()
                                }
                            },
                        )
                    }
                    .build()
            }
        }
    }

    fun ComposeContentTestRule.captureComponent(name: String, inDialog: Boolean = false) {
        mainClock.advanceTimeBy(300)
        waitForIdle()
        val node = if (inDialog) onAllNodes(isDialog()).onFirst() else onRoot()
        node.captureRoboImage(
            filePath = "src/test/snapshots/images/component_$name.png",
            roborazziOptions = roborazziOptions,
        )
    }

    fun ComposeContentTestRule.captureScreen(name: String) {
        mainClock.advanceTimeBy(300)
        waitForIdle()
        onRoot().captureRoboImage(
            filePath = "src/test/snapshots/images/screen_$name.png",
            roborazziOptions = roborazziOptions,
        )
    }
}
