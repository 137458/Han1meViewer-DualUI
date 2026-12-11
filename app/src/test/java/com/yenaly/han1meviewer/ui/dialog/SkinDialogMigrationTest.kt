// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.dialog

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.screenshot.SkinHarness
import com.yenaly.han1meviewer.ui.component.dialog.LicenseDialog
import com.yenaly.han1meviewer.ui.component.dialog.PermissionSettingsDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputDialog
import com.yenaly.han1meviewer.ui.component.dialog.TextInputField
import com.yenaly.han1meviewer.ui.settings.LauncherItem
import com.yenaly.han1meviewer.ui.settings.buildHomeSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.HomeCategoryLayoutDialog
import com.yenaly.han1meviewer.ui.settings.screen.ThemeColorPresetDialog
import com.yenaly.han1meviewer.ui.skin.UiSkin
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 弹窗统一回归测试：验证迁移到 [com.yenaly.han1meviewer.ui.component.dialog.SkinDialogFrame]
 * 的代表性弹窗（含多输入框、副标题网格、拖拽 LazyColumn、开源许可列表）在 ColorOS 皮肤下正常渲染不崩。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class SkinDialogMigrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `text input dialog renders under coloros skin frame`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                TextInputDialog(
                    visible = true,
                    title = "Input Title",
                    fields = listOf(TextInputField(initialValue = "abc", placeholder = "Hint")),
                    confirmText = context.getString(R.string.confirm),
                    dismissText = context.getString(R.string.cancel),
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Input Title").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.confirm)).assertIsDisplayed()
    }

    @Test
    fun `permission settings dialog renders under coloros skin frame`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                PermissionSettingsDialog(
                    visible = true,
                    message = "Permission required",
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Permission required").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.go_to_settings)).assertIsDisplayed()
    }

    @Test
    fun `theme color preset dialog renders summary and presets under coloros skin frame`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                ThemeColorPresetDialog(
                    presets = ThemeColorPreset.entries,
                    selectedKey = ThemeColorPreset.entries.first().key,
                    onDismiss = {},
                    onSelect = {},
                    visible = true,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.theme_color_preset_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.theme_color_preset_subtitle)).assertIsDisplayed()
    }

    @Test
    fun `home category layout dialog with lazy column renders safely under coloros skin frame`() {
        val state = buildHomeSettingsUiState(
            context = context,
            launcherItems = listOf(LauncherItem("Default", 0, "default")),
            updateSummary = "",
            cacheSummary = "",
            uiSkinColorOs = true,
        )
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                HomeCategoryLayoutDialog(
                    state = state,
                    onDismiss = {},
                    onConfirm = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.home_category_layout)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.confirm)).assertIsDisplayed()
    }

    @Test
    fun `license dialog with lazy list renders safely under coloros skin frame`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                LicenseDialog(onDismiss = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.open_source_license)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.close)).assertIsDisplayed()
    }
}
