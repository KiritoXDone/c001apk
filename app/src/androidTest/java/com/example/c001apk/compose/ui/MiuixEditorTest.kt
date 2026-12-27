package com.example.c001apk.compose.ui

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.text.InputFilter
import android.text.Selection
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.graphics.drawable.toBitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.createMiuixLoadingDialog
import com.example.c001apk.compose.ui.feed.reply.ReplyInputCardLayout
import com.example.c001apk.compose.ui.feed.reply.ReplyVisibilityChipView
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.EmojiTextWatcher
import com.example.c001apk.compose.util.replaceSelectionText
import com.example.c001apk.compose.view.CenteredImageSpan
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiuixEditorTest {
    @Test
    fun sendingDialogUsesContentSizeWithoutClipping() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, ComponentActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<ComponentActivity>(intent).use { scenario ->
            lateinit var dialog: ComponentDialog
            scenario.onActivity { activity ->
                dialog = createMiuixLoadingDialog(activity)
                dialog.show()
            }
            try {
                instrumentation.waitForIdleSync()
                scenario.onActivity { activity ->
                    val content = dialog.findViewById<View>(android.R.id.content)!!
                    val density = activity.resources.displayMetrics.density * CookieUtil.contentScale
                    assertTrue(content.width >= 164 * density - 2)
                    assertTrue(content.height >= 60 * density - 2)
                    assertTrue(content.width > content.height * 2)
                    assertEquals(0.16f, dialog.window!!.attributes.dimAmount, 0.001f)
                }
                val screenshot = instrumentation.uiAutomation.takeScreenshot()
                val file = File(instrumentation.targetContext.getExternalFilesDir(null), "reply-loading.png")
                file.outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
                screenshot.recycle()
            } finally {
                scenario.onActivity { dialog.dismiss() }
            }
        }
    }

    @Test
    fun bothEditorLayoutsPreserveEditableTextWithoutMaterialTheme() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            for (orientation in
                listOf(Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE)) {
                val base = instrumentation.targetContext
                val configuration =
                    Configuration(base.resources.configuration).apply {
                        this.orientation = orientation
                    }
                val context =
                    ContextThemeWrapper(
                        base.createConfigurationContext(configuration),
                        R.style.Theme_C001apkCompose,
                    )
                val root =
                    LayoutInflater.from(context).inflate(R.layout.activity_reply, null, false)
                val editor = root.findViewById<EditText>(R.id.editText)
                editor.setText("miuix 草稿")
                editor.setSelection(editor.length())
                editor.editableText.append(" #话题#")
                assertEquals("miuix 草稿 #话题#", editor.text.toString())
                assertTrue(root.findViewById<View>(R.id.textInputLayout) is ReplyInputCardLayout)
                assertTrue(root.findViewById<View>(R.id.checkBox) is ReplyVisibilityChipView)
                assertEmojiReplacement(editor)
            }
        }
    }

    @Test
    fun replaceSelectionTextHandlesMissingAndReversedSelections() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context =
                ContextThemeWrapper(
                    instrumentation.targetContext,
                    R.style.Theme_C001apkCompose,
                )
            val editor = EditText(context)
            Selection.removeSelection(editor.editableText)
            assertEquals(-1, editor.selectionStart)
            assertEquals(-1, editor.selectionEnd)

            editor.replaceSelectionText("[微笑]")
            assertEquals("[微笑]", editor.text.toString())
            assertEquals(4, editor.selectionStart)
            assertEquals(4, editor.selectionEnd)

            val unfocusedWithDraft = EditText(context)
            unfocusedWithDraft.setText("hello")
            Selection.removeSelection(unfocusedWithDraft.editableText)
            assertEquals(-1, unfocusedWithDraft.selectionStart)
            unfocusedWithDraft.replaceSelectionText("[酷]")
            assertEquals("hello[酷]", unfocusedWithDraft.text.toString())
            assertEquals(8, unfocusedWithDraft.selectionStart)
            assertEquals(8, unfocusedWithDraft.selectionEnd)

            editor.setText("hello")
            editor.setSelection(1, 4)
            editor.replaceSelectionText("[酷]")
            assertEquals("h[酷]o", editor.text.toString())
            assertEquals(4, editor.selectionStart)
            assertEquals(4, editor.selectionEnd)
            editor.replaceSelectionText("[赞]")
            assertEquals("h[酷][赞]o", editor.text.toString())
            assertEquals(7, editor.selectionStart)
            assertEquals(7, editor.selectionEnd)

            editor.setText("hello")
            editor.setSelection(4, 1)
            editor.replaceSelectionText("[酷]")
            assertEquals("h[酷]o", editor.text.toString())
            assertEquals(4, editor.selectionStart)
            assertEquals(4, editor.selectionEnd)
            editor.replaceSelectionText("[赞]")
            assertEquals("h[酷][赞]o", editor.text.toString())
            assertEquals(7, editor.selectionStart)
            assertEquals(7, editor.selectionEnd)

            editor.filters = arrayOf(InputFilter.LengthFilter(6))
            editor.setText("hello")
            editor.setSelection(5)
            editor.replaceSelectionText("[微笑]")
            assertEquals("hello[", editor.text.toString())
            assertEquals(6, editor.selectionStart)
            assertEquals(6, editor.selectionEnd)

            editor.setSelection(2)
            editor.replaceSelectionText("[微笑]")
            assertEquals("hello[", editor.text.toString())
            assertEquals(2, editor.selectionStart)
            assertEquals(2, editor.selectionEnd)

            val watchedEditor = EditText(context).apply {
                addTextChangedListener(EmojiTextWatcher(context, textSize, 0xFF0000FF.toInt()))
            }
            watchedEditor.setText("你好")
            watchedEditor.setSelection(0, 2)
            watchedEditor.replaceSelectionText("[牛牛爆赞]")
            assertEquals("[牛牛爆赞]", watchedEditor.text.toString())
            assertEquals(6, watchedEditor.selectionStart)
            assertEquals(6, watchedEditor.selectionEnd)
            assertEquals(
                1,
                watchedEditor.editableText.getSpans(0, watchedEditor.length(), CenteredImageSpan::class.java).size,
            )

            watchedEditor.replaceSelectionText("[微笑]")
            assertEquals("[牛牛爆赞][微笑]", watchedEditor.text.toString())
            assertEquals(10, watchedEditor.selectionStart)
            assertEquals(10, watchedEditor.selectionEnd)
            assertEquals(
                2,
                watchedEditor.editableText.getSpans(0, watchedEditor.length(), CenteredImageSpan::class.java).size,
            )

            watchedEditor.replaceSelectionText(" @alice #酷安#")
            assertEquals(
                2,
                watchedEditor.editableText.getSpans(0, watchedEditor.length(), ForegroundColorSpan::class.java).size,
            )
        }
    }

    @Test
    fun replacingAnEntireEmojiUpdatesTheImageInPlainEditText() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = ContextThemeWrapper(instrumentation.targetContext, R.style.Theme_C001apkCompose)
            assertEmojiReplacement(EditText(context))
        }
    }

    private fun assertEmojiReplacement(editor: EditText) {
        editor.addTextChangedListener(EmojiTextWatcher(editor.context, editor.textSize, 0xFF0000FF.toInt()))
        editor.setText("[微笑][酷]")
        val text = editor.editableText
        val adjacent = text.getSpans(4, 7, CenteredImageSpan::class.java).single()
        val expected = adjacent.drawable.toBitmap()

        editor.setSelection(0, 4)
        editor.replaceSelectionText("[酷]")
        assertEquals("[酷][酷]", text.toString())
        val replacement = text.getSpans(0, 3, CenteredImageSpan::class.java).single()
        assertTrue(expected.sameAs(replacement.drawable.toBitmap()))
        assertEquals(3, text.getSpanStart(adjacent))

        editor.filters = arrayOf(InputFilter.LengthFilter(7))
        editor.setSelection(0, 3)
        editor.replaceSelectionText("[牛牛爆赞]")
        assertEquals("[牛牛爆[酷]", text.toString())
        assertEquals(0, text.getSpans(0, 4, CenteredImageSpan::class.java).size)
        assertEquals(4, text.getSpanStart(adjacent))
    }
}
