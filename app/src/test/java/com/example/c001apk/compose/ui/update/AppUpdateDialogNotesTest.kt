package com.example.c001apk.compose.ui.update

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdateDialogNotesTest {
    @Test
    fun parseReleaseNoteBlocksSelectsLanguageSectionAndPreservesStructure() {
        val body = """
            ## Highlights
            - Added [feed editing](https://example.com) with `v6` support
            * Improved stability

            Plain summary line
            ---
            ### 更新亮点
            - 新增 [动态编辑](https://example.com) 与 `v6` 接口适配
            - 优化界面交互

            感谢支持
        """.trimIndent()

        assertEquals(
            listOf(
                ReleaseNoteBlock.Heading("Highlights"),
                ReleaseNoteBlock.Bullet("Added feed editing with v6 support"),
                ReleaseNoteBlock.Bullet("Improved stability"),
                ReleaseNoteBlock.Paragraph("Plain summary line"),
            ),
            parseReleaseNoteBlocks(body, language = "en"),
        )

        assertEquals(
            listOf(
                ReleaseNoteBlock.Heading("更新亮点"),
                ReleaseNoteBlock.Bullet("新增 动态编辑 与 v6 接口适配"),
                ReleaseNoteBlock.Bullet("优化界面交互"),
                ReleaseNoteBlock.Paragraph("感谢支持"),
            ),
            parseReleaseNoteBlocks(body, language = "zh"),
        )
    }

    @Test
    fun parseReleaseNoteBlocksIgnoresBlankLinesAndEmptyMarkers() {
        val body = "\n\n## \n- \n- Valid item\n   \n"
        assertEquals(
            listOf(ReleaseNoteBlock.Bullet("Valid item")),
            parseReleaseNoteBlocks(body, language = "zh"),
        )
    }
}
