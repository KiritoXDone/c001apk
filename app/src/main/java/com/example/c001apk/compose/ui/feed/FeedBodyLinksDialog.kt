package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.markdown.FeedBodyLink
import com.example.c001apk.compose.logic.markdown.feedBodyLinks
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.MiuixDialogTitle
import com.example.c001apk.compose.ui.component.cards.PostLinkCard
import com.example.c001apk.compose.util.copyText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
internal fun rememberFeedBodyLinks(
    feed: HomeFeedResponse.Data,
    article: List<FeedArticleContentBean>?,
): List<FeedBodyLink> = key(feed.id, feed.message, article, feed.extraUrl, feed.extraTitle) {
    val links by produceState<List<FeedBodyLink>>(emptyList()) {
        value = withContext(Dispatchers.Default) {
            feedBodyLinks(feed.message, article, feed.extraUrl, feed.extraTitle)
        }
    }
    links
}

@Composable
internal fun FeedBodyLinksDialog(
    show: Boolean,
    links: List<FeedBodyLink>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    WindowDialog(show = show, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MiuixDialogTitle(title = { Text(stringResource(R.string.feed_copy_body_link)) })
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(links, key = { it.url }) { link ->
                    PostLinkCard(
                        title = link.title,
                        url = link.url,
                        subtitle = link.url,
                        onOpenLink = { url, _ ->
                            onDismiss()
                            context.copyText(url)
                        },
                    )
                }
            }
            TextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
