package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.c001apk.compose.logic.markdown.MarkdownContent
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.cards.PostLinkCard
import com.example.c001apk.compose.util.CoolapkLink
import com.example.c001apk.compose.util.ImageShowUtil
import com.example.c001apk.compose.util.copyText
import kotlinx.coroutines.launch
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.tables.*
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.*
import org.commonmark.node.Text as MdText
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalMarkdownRaw = staticCompositionLocalOf { false }
private val LocalMarkdownLoadImages = staticCompositionLocalOf { true }

@Composable
fun RichPostText(
    text: String?,
    modifier: Modifier = Modifier,
    textSize: Float = 16f,
    lineSpacingMultiplier: Float = 1.3f,
    preview: Boolean = false,
    explicit: Boolean = false,
    coolapk: Boolean = true,
    selectable: Boolean = false,
    loadImages: Boolean = true,
    parsedContent: MarkdownContent? = null,
    onOpenLink: ((String, String?) -> Unit)? = null,
) {
    val source = text.orEmpty()
    val content =
        if (coolapk && LocalMarkdownRaw.current) null
        else parsedContent ?: remember(source, explicit, coolapk) {
            MarkdownContent.parse(source, explicit, coolapk)
        }
    if (content == null || !content.isMarkdown) {
        LinkText(
            text = if (coolapk) source.replace("<!--break-->", "") else source,
            modifier = modifier,
            textSize = textSize,
            lineSpacingMultiplier = lineSpacingMultiplier,
            onOpenLink = onOpenLink,
        )
    } else if (preview) {
        Text(
            content.preview,
            modifier = modifier,
            fontSize = textSize.sp,
            lineHeight = (textSize * lineSpacingMultiplier).sp,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        MarkdownBody(content, modifier, textSize, onOpenLink, selectable, loadImages)
    }
}

@Composable
fun MarkdownBody(
    content: MarkdownContent,
    modifier: Modifier = Modifier,
    textSize: Float = 16f,
    onOpenLink: ((String, String?) -> Unit)? = null,
    selectable: Boolean = false,
    loadImages: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val requesters =
        remember(content) { content.headings.values.associateWith { BringIntoViewRequester() } }
    val currentOnOpenLink by rememberUpdatedState(onOpenLink)
    val open: (String, String?) -> Unit =
        remember(content, requesters, scope) {
            { url, title ->
                if (url.startsWith("#") && !url.startsWith("#/")) {
                    MarkdownContent.anchorKey(url)?.let { requesters[it] }
                        ?.let { scope.launch { it.bringIntoView() } }
                } else if (MarkdownContent.allowsUrl(url)) {
                    val resolved =
                        when {
                            url.startsWith("#/") -> url
                            url.startsWith("/") -> "https://www.coolapk.com$url"
                            else ->
                                runCatching {
                                    if (java.net.URI(url).scheme == null)
                                        java.net.URI("https://www.coolapk.com/").resolve(url).toString()
                                    else url
                                }
                                    .getOrDefault(url)
                        }
                    currentOnOpenLink?.invoke(resolved, title)
                }
            }
        }
    androidx.compose.runtime.CompositionLocalProvider(LocalMarkdownLoadImages provides loadImages) {
        TextSelection(selectable, modifier) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                content.document?.let { document ->
                    MarkdownContent.children(document).forEach {
                        Block(it, content, requesters, textSize, open)
                    }
                } ?: Text(content.source)
            }
        }
    }
}

@Composable
private fun TextSelection(
    enabled: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    // Post cards own long press and open CopyTextScreen. Registering selection here as well
    // lets the same gesture show a floating toolbar while that page is opening.
    if (enabled) SelectionContainer(modifier, content = content)
    else Box(modifier) { content() }
}

@Composable
private fun InlineText(
    node: Node,
    size: Float,
    open: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
) {
    val primary = MiuixTheme.colorScheme.primary
    val surface = MiuixTheme.colorScheme.surfaceContainer
    val value =
        remember(node, primary, surface, open) {
            buildAnnotatedString {
                fun appendHyperlink(
                    destination: String,
                    content: () -> Unit,
                ) {
                    val styles = TextLinkStyles(SpanStyle(color = primary))
                    withLink(LinkAnnotation.Clickable(destination, styles) { open(destination, null) }) {
                        content()
                    }
                }

                fun appendNode(n: Node, inLink: Boolean) {
                    fun children(childInLink: Boolean = inLink) {
                        MarkdownContent.children(n).forEach { appendNode(it, childInLink) }
                    }
                    when (n) {
                        is MdText -> {
                            val literal = n.literal
                            if (!inLink && literal.contains("://")) {
                                val plainUrls = CoolapkLink.findPlainUrls(literal)
                                if (plainUrls.isEmpty()) {
                                    append(literal)
                                } else {
                                    var cursor = 0
                                    plainUrls.forEach { (range, url) ->
                                        if (range.first > cursor) {
                                            append(literal.substring(cursor, range.first))
                                        }
                                        val label = literal.substring(range.first, range.last + 1)
                                        appendHyperlink(url) {
                                            append(label)
                                        }
                                        cursor = range.last + 1
                                    }
                                    if (cursor < literal.length) {
                                        append(literal.substring(cursor))
                                    }
                                }
                            } else {
                                append(literal)
                            }
                        }
                        is SoftLineBreak,
                        is HardLineBreak -> append("\n")
                        is Code ->
                            withStyle(
                                SpanStyle(fontFamily = FontFamily.Monospace, background = surface),
                            ) {
                                append(n.literal)
                            }
                        is HtmlInline -> append(n.literal)
                        is StrongEmphasis ->
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { children() }
                        is Emphasis ->
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { children() }
                        is Strikethrough ->
                            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                                children()
                            }
                        is Link ->
                            if (n.destination.isNotBlank()) {
                                appendHyperlink(n.destination) {
                                    children(childInLink = true)
                                }
                            } else children()
                        is Image ->
                            if (n.destination.isEmpty()) append(MarkdownContent.plainText(n))
                        is TaskListItemMarker -> append(if (n.isChecked) "☑ " else "☐ ")
                        else -> children()
                    }
                }
                appendNode(node, inLink = false)
            }
        }
    Text(
        value,
        modifier = modifier,
        fontSize = size.sp,
        lineHeight = (size * 1.45f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}

@Composable
private fun Block(
    node: Node,
    content: MarkdownContent,
    requesters: Map<String, BringIntoViewRequester>,
    size: Float,
    open: (String, String?) -> Unit,
) {
    val surface = MiuixTheme.colorScheme.surfaceContainer
    when (node) {
        is Heading ->
            InlineText(
                node,
                size + (7 - node.level) * 1.7f,
                open,
                Modifier.then(
                    content.headings[node]
                        ?.let { requesters[it] }
                        ?.let { Modifier.bringIntoViewRequester(it) } ?: Modifier,
                ),
                bold = true,
            )
        is org.commonmark.node.Paragraph -> {
            val context = LocalContext.current
            val standaloneLink = remember(node) { extractStandaloneMarkdownLink(node) }
            if (standaloneLink != null) {
                DisableSelection {
                    PostLinkCard(
                        url = standaloneLink.url,
                        title = standaloneLink.title,
                        subtitle = standaloneLink.subtitle,
                        containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                        onLongClick = { context.copyText(standaloneLink.url) },
                        onOpenLink = open,
                    )
                }
            } else {
                InlineText(node, size, open)
                val images =
                    remember(node) {
                        buildList<Image> {
                            fun visit(n: Node) {
                                if (n is Image && n.destination.isNotBlank()) add(n)
                                MarkdownContent.children(n).forEach { visit(it) }
                            }
                            visit(node)
                        }
                    }
                val loadImages = LocalMarkdownLoadImages.current
                val userAgent = LocalUserPreferences.current.userAgent
                images.forEach { img ->
                    if (loadImages) {
                        AsyncImage(
                            model = img.destination,
                            contentDescription = MarkdownContent.plainText(img),
                            modifier =
                                Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 420.dp).clickable {
                                    val (galleryUrls, startPage) =
                                        markdownImageGallery(content.imageUrls, img.destination)
                                    ImageShowUtil.startBigImgViewSimple(
                                        context = context,
                                        urlList = galleryUrls,
                                        userAgent = userAgent,
                                        startingPage = startPage,
                                    )
                                },
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp)
                                .background(surface),
                        )
                    }
                }
            }
        }
        is FencedCodeBlock,
        is IndentedCodeBlock -> {
            val literal =
                if (node is FencedCodeBlock) node.literal else (node as IndentedCodeBlock).literal
            Column(Modifier.fillMaxWidth().background(surface).padding(12.dp)) {
                if (node is FencedCodeBlock && node.info.isNotBlank())
                    Text(
                        node.info,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                Text(
                    literal.trimEnd('\n'),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    fontSize = (size - 1).sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
        is BlockQuote ->
            Row(Modifier.fillMaxWidth().background(surface).padding(10.dp)) {
                Box(Modifier.width(3.dp).height(24.dp).background(MiuixTheme.colorScheme.primary))
                Column(
                    Modifier.padding(start = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MarkdownContent.children(node).forEach {
                        Block(it, content, requesters, size, open)
                    }
                }
            }
        is BulletList,
        is OrderedList ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MarkdownContent.children(node).forEachIndexed { index, item ->
                    val task =
                        MarkdownContent.children(item).any { child ->
                            child is TaskListItemMarker ||
                                MarkdownContent.children(child).any { it is TaskListItemMarker }
                        }
                    Row {
                        if (task)
                            Text(
                                if ((item.firstChild as? TaskListItemMarker)?.isChecked == true) "☑"
                                else "☐",
                                modifier = Modifier.width(30.dp),
                                fontSize = size.sp,
                            )
                        if (!task)
                            Text(
                                if (node is OrderedList) "${(node.markerStartNumber ?: 1) + index}."
                                else "•",
                                modifier = Modifier.width(30.dp),
                                fontSize = size.sp,
                            )
                        Column(
                            Modifier.weight(1f).padding(start = if (task) 0.dp else 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MarkdownContent.children(item)
                                .filterNot { it is TaskListItemMarker }
                                .forEach { Block(it, content, requesters, size, open) }
                        }
                    }
                }
            }
        is TableBlock ->
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                MarkdownContent.children(node).forEach { section ->
                    MarkdownContent.children(section).forEach { row ->
                        Row(
                            Modifier.background(
                                if (section is TableHead) surface else Color.Transparent,
                            ),
                        ) {
                            MarkdownContent.children(row).forEach { cell ->
                                InlineText(
                                    cell,
                                    size,
                                    open,
                                    Modifier.width(180.dp).padding(10.dp),
                                    bold = section is TableHead,
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        is ThematicBreak -> HorizontalDivider(Modifier.padding(vertical = 8.dp))
        is HtmlBlock -> Text(node.literal, fontSize = size.sp)
        is TaskListItemMarker -> Text(if (node.isChecked) "☑" else "☐", fontSize = size.sp)
        else ->
            MarkdownContent.children(node).forEach { Block(it, content, requesters, size, open) }
    }
}

internal data class StandaloneMarkdownLink(
    val url: String,
    val title: String,
    val subtitle: String?,
)

internal fun extractStandaloneMarkdownLink(
    paragraph: org.commonmark.node.Paragraph,
): StandaloneMarkdownLink? {
    if (paragraph.parent !is Document) return null
    val link = paragraph.firstChild as? Link ?: return null
    if (link !== paragraph.lastChild) return null
    val destination = link.destination.trim()
    if (destination.isEmpty()) return null
    if (destination.startsWith("#") && !destination.startsWith("#/")) return null
    if (hasDescendantImage(link)) return null
    val label = MarkdownContent.plainText(link).trim()
    if (label.isEmpty() || label == "查看链接" || label == "查看更多") return null
    if (label.startsWith("@") || (label.length >= 2 && label.startsWith("#") && label.endsWith("#"))) {
        return null
    }
    return StandaloneMarkdownLink(
        url = destination,
        title = label,
        subtitle = link.title?.trim()?.takeIf(String::isNotEmpty),
    )
}

private fun hasDescendantImage(node: Node): Boolean {
    var child = node.firstChild
    while (child != null) {
        if (child is Image || hasDescendantImage(child)) return true
        child = child.next
    }
    return false
}
