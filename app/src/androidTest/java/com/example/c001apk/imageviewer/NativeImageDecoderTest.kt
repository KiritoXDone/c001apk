package com.example.c001apk.imageviewer

import android.graphics.drawable.AnimatedImageDrawable
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeImageDecoderTest {
    @SdkSuppress(minSdkVersion = 28)
    @Test
    fun gifWithoutNetscapeLoopExtensionLoopsInfinitely() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("no-loop-gif-", ".gif", context.cacheDir)
        try {
            file.writeBytes(TWO_FRAME_GIF_WITHOUT_LOOP_BLOCK)
            val decoded = checkNotNull(NativeImageDecoder.decode(context.resources, file))
            assertTrue(
                "Expected AnimatedImageDrawable but got ${decoded.drawable.javaClass.name}",
                decoded.drawable is AnimatedImageDrawable,
            )
            assertEquals(
                AnimatedImageDrawable.REPEAT_INFINITE,
                (decoded.drawable as AnimatedImageDrawable).repeatCount,
            )
        } finally {
            file.delete()
        }
    }

    private companion object {
        // 最小合法两帧 1x1 GIF89a，刻意省略 NETSCAPE2.0 循环扩展块。
        val TWO_FRAME_GIF_WITHOUT_LOOP_BLOCK = byteArrayOf(
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61,
            0x01, 0x00, 0x01, 0x00, 0x80.toByte(), 0x00, 0x00,
            0xFF.toByte(), 0x00, 0x00, 0x00, 0x00, 0xFF.toByte(),
            0x21, 0xF9.toByte(), 0x04, 0x00, 0x0A, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
            0x02, 0x02, 0x44, 0x01, 0x00,
            0x21, 0xF9.toByte(), 0x04, 0x00, 0x0A, 0x00, 0x00, 0x00,
            0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
            0x02, 0x02, 0x4C, 0x01, 0x00,
            0x3B,
        )
    }
}
