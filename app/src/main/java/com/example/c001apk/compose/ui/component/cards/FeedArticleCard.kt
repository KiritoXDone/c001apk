package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.ui.component.LocalMarkdownRaw
import com.example.c001apk.compose.ui.component.NineImageView
import com.example.c001apk.compose.ui.component.RichPostText
import com.example.c001apk.compose.util.longClick
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/8 */
@Composable
fun FeedArticleCard(
    item: FeedArticleContentBean,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String) -> Unit,
) {

    when (item.type) {
        "text" -> {
            val rawMessage = item.message.orEmpty()
            val standaloneLink =
                if (LocalMarkdownRaw.current) null
                else remember(rawMessage) { parseStandaloneArticleLink(rawMessage) }
            if (standaloneLink != null) {
                PostLinkCard(
                    url = standaloneLink.url,
                    title = standaloneLink.title,
                    containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp),
                    onLongClick = { onCopyText(rawMessage) },
                    onOpenLink = onOpenLink,
                )
            } else {
                RichPostText(
                    text = rawMessage,
                    modifier =
                        Modifier.fillMaxWidth()
                            .longClick {
                                onCopyText(rawMessage)
                            }
                            .padding(horizontal = 16.dp)
                            .padding(top = 12.dp),
                    lineSpacingMultiplier = 1.45f,
                    textSize = 16f,
                    onOpenLink = onOpenLink,
                )
            }
        }

        "image" -> {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp),
            ) {
                NineImageView(
                    pic = null,
                    picArr = listOf(item.url.orEmpty()),
                    feedType = null,
                    isSingle = true,
                )
                if (!item.description.isNullOrEmpty()) {
                    Text(
                        text = item.description,
                        style = MiuixTheme.textStyles.headline2.copy(fontSize = 13.sp),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 4.dp).align(Alignment.CenterHorizontally),
                    )
                }
            }
        }

        "shareUrl" -> {
            PostLinkCard(
                url = item.url.orEmpty(),
                title = item.title,
                subtitle = item.subTitle,
                iconUrl = item.logo,
                containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp),
                onLongClick = {
                    val copyValue = item.url?.takeIf(String::isNotBlank) ?: item.title.orEmpty()
                    if (copyValue.isNotEmpty()) onCopyText(copyValue)
                },
                onOpenLink = onOpenLink,
            )
        }
    }
}
