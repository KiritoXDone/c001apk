package com.example.c001apk.compose.ui

import android.os.ParcelFileDescriptor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserRemarks
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.user.UserRemarkDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

class UserRemarkDialogTest {
    private val compose = createComposeRule()
    private val initial = mutableStateOf<LoadingState<Map<String, String>>>(LoadingState.Success(mapOf("22" to "旧备注")))
    private val save = mutableStateOf<LoadingState<Unit>>(LoadingState.Empty)
    private val submitted = mutableListOf<String>()
    private val open = mutableStateOf(true)

    @get:Rule
    val rule: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -n ${instrumentation.targetContext.packageName}/androidx.activity.ComponentActivity",
            ).use { ParcelFileDescriptor.AutoCloseInputStream(it).use { input -> input.readBytes() } }
        }
    }).around(compose)

    private fun showDialog() {
        compose.setContent {
            MiuixTheme {
                if (open.value) UserRemarkDialog(
                    username = "公开昵称",
                    uid = "22",
                    initial = initial.value,
                    saveState = save.value,
                    onRetry = { initial.value = LoadingState.Success(emptyMap()) },
                    onSave = {
                        submitted += it
                        save.value = LoadingState.Loading
                    },
                    onDismiss = { open.value = false },
                )
            }
        }
    }

    @Test
    fun invalidAndUnchangedNamesAreDisabledAndFailurePreservesDraft() {
        showDialog()
        val input = compose.onNode(hasSetTextAction())
        val submit = compose.onNodeWithTag("user_remark_save")
        input.assertTextContains("旧备注")
        submit.assertIsNotEnabled()
        for (invalid in listOf("_下划线", "2号", "字".repeat(15))) {
            input.performTextReplacement(invalid)
            submit.assertIsNotEnabled()
        }
        input.performTextReplacement("  新名字  ")
        submit.assertIsEnabled().performClick()
        submit.assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(listOf("新名字"), submitted)
            save.value = LoadingState.Error("已被使用")
        }
        compose.onNodeWithText("已被使用").assertIsDisplayed()
        input.assertTextContains("  新名字  ")
        submit.assertIsEnabled()
        input.performTextReplacement("")
        submit.performClick()
        compose.runOnIdle {
            assertEquals(listOf("新名字", ""), submitted)
            save.value = LoadingState.Success(Unit)
        }
        compose.waitUntil(5_000) { !open.value }
    }

    @Test
    fun failedLoadMustBeRetriedBeforeEditing() {
        initial.value = LoadingState.Error("读取失败")
        showDialog()
        compose.onNodeWithText("读取失败").assertIsDisplayed()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("已恢复")
        compose.onNodeWithTag("user_remark_save").performClick()
        compose.runOnIdle { assertEquals(listOf("已恢复"), submitted) }
    }

    @Test
    fun onlyMatchingUsersShowTheRemarkAndTheOriginalName() {
        val names = mutableStateOf(mapOf("22" to "同学"))
        compose.setContent {
            MiuixTheme {
                CompositionLocalProvider(LocalUserRemarks provides names.value) {
                    Text(userDisplayName("22", "酷友"))
                    Text(userDisplayName("33", "邻居"))
                }
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(context.getString(R.string.user_remark_display, "同学", "酷友")).assertIsDisplayed()
        compose.onNodeWithText("邻居").assertIsDisplayed()
        compose.runOnIdle { names.value = emptyMap() }
        compose.onNodeWithText("酷友").assertIsDisplayed()
    }
}
