package com.example.c001apk.compose.ui.component

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconVectorsTest {
    @Test
    fun everySolarVectorParsesAndKeepsTheComponentSize() {
        // 遍历图标入口，避免罕用图标的路径错误到打开对应页面时才暴露。
        val getters = MiuixIconSet::class.java.declaredMethods.filter {
            it.parameterCount == 0 && it.returnType == ImageVector::class.java && it.name.startsWith("get")
        }
        assertTrue(getters.isNotEmpty())
        val filled = setOf("getSelectedHome", "getSelectedFollow", "getSelectedProfile")
        for (getter in getters) {
            val vector = getter.invoke(MiuixIconSet.Solar) as ImageVector
            assertTrue(getter.name, vector.name.startsWith("Solar."))
            val variant = if (getter.name in filled) "-bold-duotone" else "-line-duotone"
            assertTrue(getter.name, vector.name.endsWith(variant))
            assertEquals(vector.name, 28.dp, vector.defaultWidth)
            assertEquals(vector.name, 28.dp, vector.defaultHeight)
            val group = vector.root[0] as VectorGroup
            assertTrue(vector.name, group.size > 0)
            assertSame(vector, getter.invoke(MiuixIconSet.Solar))
        }
        assertTrue(SolarIcons.mention.root.size > 0)
        with(MiuixIconSet.Solar) {
            assertSame(like, likeSelected)
            assertNotEquals(guest, contactsCircle)
            assertNotEquals(guest, manageAccounts)
        }
    }
}
