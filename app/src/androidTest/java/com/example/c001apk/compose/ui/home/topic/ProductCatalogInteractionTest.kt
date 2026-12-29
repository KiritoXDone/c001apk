package com.example.c001apk.compose.ui.home.topic

import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.ProductBrand
import com.example.c001apk.compose.logic.model.ProductCategory
import com.example.c001apk.compose.logic.model.ProductCatalogHeader
import com.example.c001apk.compose.logic.model.TopicBean
import com.example.c001apk.compose.ui.carousel.ProductCatalogHeader
import com.example.c001apk.compose.ui.component.CatalogImageSlot
import com.example.c001apk.compose.ui.component.cards.AppCard
import com.example.c001apk.compose.ui.component.cards.AppCardType
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import top.yukonga.miuix.kmp.basic.Text

class ProductCatalogInteractionTest {
    private val compose = createComposeRule()
    @get:Rule val rule: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val appId = instrumentation.targetContext.packageName
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -n $appId/androidx.activity.ComponentActivity",
            ).use { ParcelFileDescriptor.AutoCloseInputStream(it).use { stream -> stream.readBytes() } }
        }
    }).around(compose)

    @Test fun selectingParentsExpandsChildrenAndChildSelectionChangesOnlyTheContent() {
        val categories = listOf(
            ProductCategory(TopicBean("/phones", "手机"), emptyList()),
            ProductCategory(TopicBean("/accessories", "数码配件"), listOf(
                TopicBean("/power-bank?isSecondCategory=1", "充电宝"),
                TopicBean("/accessories?filterOther=true", "其他"),
            )),
        )
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                ProductCategoryLayout(categories) { Text("结果：${it.url}") }
            }
        }
        compose.onNodeWithText("充电宝").assertDoesNotExist()
        compose.onNodeWithText("数码配件").performClick().assertIsSelected()
        compose.onNodeWithText("充电宝").assertIsDisplayed().performClick().assertIsSelected()
        compose.onNodeWithText("结果：/power-bank?isSecondCategory=1").assertIsDisplayed()
        compose.onNodeWithText("其他").performClick().assertIsSelected()
        compose.onNodeWithText("结果：/accessories?filterOther=true").assertIsDisplayed()
        compose.onNodeWithText("数码配件").performClick().assertIsSelected()
        compose.onNodeWithText("结果：/accessories").assertIsDisplayed()
        compose.onNodeWithText("手机").performClick().assertIsSelected()
        compose.onNodeWithText("充电宝").assertDoesNotExist()
    }

    @Test fun eachCategoryOnlyStaggersTheFirstProductAndBrandImages() {
        val categories = listOf(
            ProductCategory(TopicBean("/phones", "手机"), emptyList()),
            ProductCategory(TopicBean("/tablets", "平板"), emptyList()),
        )
        var hasResults by mutableStateOf(false)
        var hasNextPage by mutableStateOf(false)

        @Composable
        fun TestImage(tag: String, isBrand: Boolean = false) {
            val size = if (isBrand) Modifier.size(48.dp, 28.dp) else Modifier.size(40.dp)
            Box(Modifier.testTag("$tag-slot")) {
                CatalogImageSlot(size, isBrand = isBrand) { Box(it.testTag(tag)) }
            }
        }

        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                Column {
                    if (hasResults) TestImage("outside")
                    ProductCategoryLayout(categories) { page ->
                        if (hasResults) {
                            Column {
                                TestImage("${page.url}-brand", isBrand = true)
                                TestImage(page.url)
                                if (hasNextPage) TestImage("${page.url}-next")
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val clock = compose.mainClock
        clock.autoAdvance = false
        try {
            compose.runOnIdle { hasResults = true }
            clock.advanceTimeByFrame()
            compose.onNodeWithTag("outside").assertIsDisplayed()
            compose.onNodeWithTag("/phones-slot").assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
            compose.onNodeWithTag("/phones-brand-slot").assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(28.dp)
            compose.onNodeWithTag("/phones").assertDoesNotExist()
            compose.onNodeWithTag("/phones-brand").assertDoesNotExist()

            clock.advanceTimeByFrame()
            compose.onNodeWithTag("/phones").assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
            compose.onNodeWithTag("/phones-brand").assertDoesNotExist()
            clock.advanceTimeByFrame()
            compose.onNodeWithTag("/phones-brand").assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(28.dp)

            compose.runOnIdle { hasNextPage = true }
            clock.advanceTimeByFrame()
            compose.onNodeWithTag("/phones-next").assertIsDisplayed()
            compose.onNodeWithText("平板").performClick()
            clock.advanceTimeByFrame()
            compose.onNodeWithTag("/tablets-slot").assertIsDisplayed()
            compose.onNodeWithTag("/tablets").assertDoesNotExist()
            clock.advanceTimeByFrame()
            compose.onNodeWithTag("/tablets").assertIsDisplayed()
            compose.onNodeWithTag("/tablets-brand").assertDoesNotExist()
        } finally {
            clock.autoAdvance = true
        }
        compose.onNodeWithTag("/tablets-brand").assertIsDisplayed()
    }

    @Test fun productAndBrandLabelsStayInPlaceWhenImagesStartLoading() {
        val categories = listOf(ProductCategory(TopicBean("/phones", "手机"), emptyList()))
        val header = ProductCatalogHeader(
            brands = listOf(ProductBrand(TopicBean("/brand", "测试品牌"), "https://example.invalid/brand.png")),
        )
        val product = Gson().fromJson(
            """{"entityType":"product","title":"测试机型","logo":"https://example.invalid/phone.png","url":"/phone"}""",
            HomeFeedResponse.Data::class.java,
        )
        var hasResults by mutableStateOf(false)
        var opened: String? = null
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                // 使用真实图片布局，预览模式下不发起网络请求。
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    ProductCategoryLayout(categories) {
                        if (hasResults) {
                            LazyColumn {
                                item { ProductCatalogHeader(header, { _, _ -> }, {}) }
                                item {
                                    AppCard(
                                        data = product,
                                        onOpenLink = { url, _ -> opened = url },
                                        appCardType = AppCardType.PRODUCT,
                                        isHomeFeed = true,
                                        onViewUser = {},
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        fun labelBounds() = listOf("测试机型", "测试品牌").map {
            compose.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }

        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val before = try {
            compose.runOnIdle { hasResults = true }
            compose.mainClock.advanceTimeByFrame()
            val bounds = labelBounds()
            compose.onNodeWithText("测试机型").performClick()
            compose.runOnIdle { assertEquals("/phone", opened) }
            bounds
        } finally {
            compose.mainClock.autoAdvance = true
        }
        assertEquals(before, labelBounds())
    }

    @Test fun allBrandsIncludeTheLastItemAndSortSelectionDoesNotNavigate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val brands = (1..7).map { ProductBrand(TopicBean("/brand/$it?category_id=1021", "品牌$it"), null) }
        val sorts = listOf(TopicBean("/hot", "热度"), TopicBean("/score", "评分"), TopicBean("/new", "最新"))
        val opened = mutableListOf<String>()
        val selected = mutableListOf<TopicBean>()
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                    var header by remember { mutableStateOf(ProductCatalogHeader(brands, sorts, "/hot")) }
                    Box(Modifier.width(240.dp)) {
                        ProductCatalogHeader(header, { url, _ -> opened += url }) {
                            selected += it
                            header = header.copy(selectedSort = it.url)
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("品牌7").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.label_all)).performClick()
        compose.onNodeWithText("品牌7").assertIsDisplayed().performClick()
        compose.onNodeWithText("评分").performClick().assertIsSelected()
        compose.onNodeWithText("评分").performClick()
        compose.runOnIdle {
            assertEquals(listOf("/brand/7?category_id=1021"), opened)
            assertEquals(listOf(sorts[1]), selected)
        }
        compose.onNodeWithText(context.getString(R.string.action_collapse)).performClick()
        compose.onNodeWithText("品牌7").assertDoesNotExist()
    }
}
