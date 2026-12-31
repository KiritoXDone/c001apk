package com.example.c001apk.compose.ui.update

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.update.AppVersion
import com.example.c001apk.compose.logic.update.ReleaseInfo
import com.example.c001apk.compose.logic.update.UpdateAsset
import com.example.c001apk.compose.logic.update.UpdateState
import com.example.c001apk.compose.logic.update.UpdateStatus
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppUpdateDialogTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val release = ReleaseInfo(
        AppVersion(1, 10, 0), "v1.10.0", "- [Notes](https://github.com)", "https://github.com",
        UpdateAsset(1, 100, "a".repeat(64), "https://github.com/app.apk"),
    )

    @Test
    fun progressCancelsInPlaceAndVerificationDisablesTheButton() {
        val download = mutableStateOf(UpdateState())
        val starting = mutableStateOf(false)
        val actions = mutableListOf<UpdateStatus>()
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                AppUpdateDialog(
                    release, download.value,
                    starting = starting.value,
                    onConfirm = { actions += download.value.status },
                    onDismiss = { error("Unexpected dismissal") },
                    onIgnore = {}, onOpenRelease = {},
                )
            }
        }
        val confirm = compose.onNodeWithTag("btn_update_confirm")
        compose.onNodeWithText("• Notes").assertIsDisplayed()
        confirm.performClick()
        compose.runOnIdle { starting.value = true }
        confirm.assertIsNotEnabled()
        compose.onNodeWithContentDescription(context.getString(R.string.update_progress, 0)).assertIsDisplayed()
        compose.runOnIdle {
            starting.value = false
            download.value = UpdateState(release, UpdateStatus.DOWNLOADING, 42, percent = 35)
        }
        compose.onNodeWithText(context.getString(R.string.update_hide)).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.update_progress, 35)).assertIsDisplayed()
        confirm.performClick()
        compose.runOnIdle { download.value = UpdateState() }
        compose.onNodeWithText(context.getString(R.string.update_title)).assertIsDisplayed()
        compose.runOnIdle { download.value = UpdateState(release, UpdateStatus.VERIFYING) }
        confirm.assertIsNotEnabled()
        compose.runOnIdle { download.value = UpdateState(release, UpdateStatus.READY) }
        compose.onNodeWithText(context.getString(R.string.apk_download_installer)).performClick()
        compose.runOnIdle { assertEquals(listOf(UpdateStatus.IDLE, UpdateStatus.DOWNLOADING, UpdateStatus.READY), actions) }
    }

    @Test
    fun channelMenuTracksTheSelectedReleaseChannel() {
        val beta = mutableStateOf(false)
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                UpdateChannelMenu(beta.value) { beta.value = it }
            }
        }
        compose.onNodeWithTag("item_settings_about_update_channel").assertIsDisplayed()
        val menu = compose.onNodeWithText(context.getString(R.string.update_channel_title))
        menu.performClick()
        compose.onNodeWithTag("option_settings_about_update_channel_stable").assertIsSelected()
        compose.onNodeWithTag("option_settings_about_update_channel_test").performClick()
        compose.runOnIdle { assertEquals(true, beta.value) }
        menu.performClick()
        compose.onNodeWithTag("option_settings_about_update_channel_test").assertIsSelected()
    }

    @Test
    fun retainedDialogIsReleasedOnlyAfterExitAndCanReopen() {
        val active = mutableStateOf<ReleaseInfo?>(release)
        var finish: (() -> Unit)? = null
        var visible: Boolean? = null
        compose.setContent {
            UpdateDialogHost(active.value) { _, shown, onFinished ->
                SideEffect {
                    visible = shown
                    finish = onFinished
                }
                DisposableEffect(Unit) { onDispose { visible = null } }
            }
        }
        compose.runOnIdle { active.value = null }
        val stale = compose.runOnIdle {
            assertEquals(false, visible)
            requireNotNull(finish)
        }
        compose.runOnIdle { active.value = release }
        compose.runOnIdle { stale() }
        compose.runOnIdle {
            assertEquals(true, visible)
            active.value = null
        }
        compose.runOnIdle { requireNotNull(finish)() }
        compose.runOnIdle { assertEquals(null, visible) }
    }

    @Test
    fun missingAssetDisablesUpdateButKeepsReleaseMenu() {
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                AppUpdateDialog(release.copy(asset = null), UpdateState(), {}, {}, {}, {})
            }
        }
        compose.onNodeWithTag("btn_update_confirm").assertIsNotEnabled()
        compose.onNodeWithContentDescription(context.getString(R.string.update_dialog_more)).performClick()
        compose.onNodeWithTag("menu_update_ignore").assertIsDisplayed()
        compose.onNodeWithTag("menu_update_release_page").assertIsDisplayed()
    }

    @Test
    fun githubStarButtonOpensProjectHomeWithoutDismissingDialog() {
        var starClicks = 0
        var dismissClicks = 0
        val betaRelease = release.copy(
            version = AppVersion(1, 10, 0, betaNumber = 2),
            tag = "v1.10.0-beta.2",
        )
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                AppUpdateDialog(
                    release = betaRelease,
                    download = UpdateState(),
                    onConfirm = {},
                    onIgnore = {},
                    onOpenRelease = {},
                    onDismiss = { dismissClicks++ },
                    onOpenGitHub = { starClicks++ },
                    currentVersion = "1.9.2",
                )
            }
        }
        compose.onNodeWithText("v1.9.2 → v1.10.0-beta.2").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.update_channel_test)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.update_whats_new)).assertIsDisplayed()
        compose.onNodeWithTag("btn_update_github_star").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, starClicks)
            assertEquals(0, dismissClicks)
        }
    }
}
