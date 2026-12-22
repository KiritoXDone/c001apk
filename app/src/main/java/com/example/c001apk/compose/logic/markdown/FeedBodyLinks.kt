package com.example.c001apk.compose.logic.markdown

import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.util.CoolapkLink
import com.example.c001apk.compose.util.CoolapkLinkTarget
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.Link
import org.commonmark.node.Paragraph
import org.commonmark.node.Text
import org.jsoup.Jsoup

internal data class FeedBodyLink(val url: String, val title: String?)

internal fun feedBodyLinks(
    message: String?,
    article: List<FeedArticleContentBean>?,
    extraUrl: String?,
    extraTitle: String?,
): List<FeedBodyLink> {
    val links = linkedMapOf<String, FeedBodyLink>()
    fun add(raw: String?, label: String? = null) {
        val address = raw?.trim()?.takeIf(String::isNotEmpty) ?: return
        val url = when {
            address.startsWith("//") -> "https:$address"
            address.startsWith("/") -> "https://www.coolapk.com$address"
            else -> address
        }
        val key = CoolapkLink.normalizeExternal(url)
            ?: CoolapkLink.normalizeAppLink(url)
            ?: url.takeIf { CoolapkLink.parse(it) != null }
            ?: return
        val title = label?.trim()?.takeUnless { it.isEmpty() || it == address || it == "查看链接" }
        if (links[key] == null || (links[key]?.title == null && title != null)) {
            links[key] = FeedBodyLink(url, title)
        }
    }

    fun addPlain(text: String) {
        CoolapkLink.findPlainUrls(text).forEach { (_, url) -> add(url) }
    }

    // 只遍历正文节点，链接标题、图片说明和代码里的示例网址不单独收集。
    val visitor = object : AbstractVisitor() {
        private var inAnchor = false

        override fun visit(image: Image) = Unit

        override fun visit(link: Link) {
            val title = MarkdownContent.plainText(link)
            if (title.startsWith('@') && CoolapkLink.resolve(link.destination) is CoolapkLinkTarget.User) return
            if (title.startsWith('#') && CoolapkLink.resolve(link.destination) is CoolapkLinkTarget.Topic) return
            add(link.destination, title)
        }

        override fun visit(text: Text) {
            if (!inAnchor) addPlain(text.literal)
        }

        override fun visit(html: HtmlInline) {
            if (html.literal.startsWith("<a ", ignoreCase = true)) {
                add(Jsoup.parseBodyFragment(html.literal).selectFirst("a[href]")?.attr("href"))
                inAnchor = true
            } else if (html.literal.equals("</a>", ignoreCase = true)) {
                inAnchor = false
            }
        }

        override fun visit(paragraph: Paragraph) {
            inAnchor = false
            visitChildren(paragraph)
        }
    }
    fun read(text: String?) {
        if (text.isNullOrBlank()) return
        val content = MarkdownContent.parse(text)
        content.document?.accept(visitor) ?: addPlain(content.normalized)
    }

    if (article.isNullOrEmpty()) {
        read(message)
    } else {
        for (block in article) {
            when (block.type) {
                "text" -> read(block.message)
                "shareUrl" -> add(block.url, block.title)
            }
        }
    }
    add(extraUrl, extraTitle)
    return links.values.toList()
}
