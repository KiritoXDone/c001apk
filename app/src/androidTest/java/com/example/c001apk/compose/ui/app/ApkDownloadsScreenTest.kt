package com.example.c001apk.compose.ui.app

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.update.ApkDownloadRecord
import com.example.c001apk.compose.logic.update.ApkDownloadStatus
import com.example.c001apk.compose.logic.update.ApkDownloadTarget
import com.example.c001apk.compose.logic.update.ApkDownloadTask
import com.example.c001apk.compose.ui.appupdate.ApkDownloadAction
import com.example.c001apk.compose.ui.appupdate.ApkDownloadCard
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ApkDownloadsScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val target = ApkDownloadTarget("test.app", "42", "Test app", "1.2", "12")
    private val running = ApkDownloadTask(
        ApkDownloadRecord(target, "fixture.apk"),
        1L,
        ApkDownloadStatus.RUNNING,
        downloadedBytes = 512L,
        totalBytes = 1024L,
    )

    @Test
    fun pauseExplainsRestartAndOnlyConfirmsOnceBeforeResume() {
        val task = mutableStateOf(running)
        val actions = mutableListOf<ApkDownloadAction>()
        compose.setContent {
            C001apkComposeTheme(materialYou = false, fontScale = 1.3f) {
                Column(Modifier.statusBarsPadding().padding(16.dp)) {
                    ApkDownloadCard(task.value, enabled = true) { action ->
                        actions += action
                        if (action == ApkDownloadAction.PAUSE) {
                            task.value = running.copy(status = ApkDownloadStatus.PAUSED, id = null, downloadedBytes = 0)
                        }
                    }
                }
            }
        }
        compose.onNodeWithText(target.displayName).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.app_version, "1.2", "12")).assertIsDisplayed()
        val size = context.getString(
            R.string.apk_download_progress,
            Formatter.formatShortFileSize(context, 512),
            Formatter.formatShortFileSize(context, 1024),
            50,
        )
        compose.onNodeWithText(size, substring = true).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.apk_download_pause)).performClick()
        compose.onNodeWithText(context.getString(R.string.apk_download_pause_confirm, target.displayName)).assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<ApkDownloadAction>(), actions) }
        compose.onNodeWithText(context.getString(R.string.action_confirm)).performClick()
        compose.onNodeWithText(context.getString(R.string.apk_download_paused)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.apk_download_resume)).performClick()
        compose.runOnIdle { assertEquals(listOf(ApkDownloadAction.PAUSE, ApkDownloadAction.RESUME), actions) }
    }

    @Test
    fun completedTaskOpensInstallerAndConfirmsDeletionWhileBusyTaskIsDisabled() {
        val enabled = mutableStateOf(false)
        val actions = mutableListOf<ApkDownloadAction>()
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                Column(Modifier.statusBarsPadding().padding(16.dp)) {
                    ApkDownloadCard(
                        task = running.copy(status = ApkDownloadStatus.COMPLETED, downloadedBytes = 1024),
                        enabled = enabled.value,
                        onAction = { actions += it },
                    )
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.apk_download_installer)).assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.menu_delete)).assertIsNotEnabled()
        compose.runOnIdle { enabled.value = true }
        compose.onNodeWithText(context.getString(R.string.apk_download_installer)).performClick()
        compose.onNodeWithText(context.getString(R.string.menu_delete)).performClick()
        compose.onNodeWithText(context.getString(R.string.apk_download_delete_confirm, target.displayName)).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(ApkDownloadAction.INSTALL), actions) }
        compose.onNodeWithText(context.getString(R.string.action_confirm)).performClick()
        compose.runOnIdle { assertEquals(listOf(ApkDownloadAction.INSTALL, ApkDownloadAction.DELETE), actions) }
    }
}
