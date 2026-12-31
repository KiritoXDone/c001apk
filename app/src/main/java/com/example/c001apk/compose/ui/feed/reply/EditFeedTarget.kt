package com.example.c001apk.compose.ui.feed.reply

import android.content.Context
import android.content.Intent
import android.os.Parcelable
import androidx.core.content.IntentCompat
import com.example.c001apk.compose.logic.datastore.ReplyDraftImage
import com.example.c001apk.compose.logic.model.EDIT_FEED_TYPE
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.util.CookieUtil
import kotlinx.parcelize.Parcelize

@Parcelize
internal data class EditFeedTarget(
    val feedId: String,
    val accountRevision: Long,
) : Parcelable {
    fun isCurrentAccount(): Boolean = CookieUtil.accountSession.let {
        it.isLogin && it.revision == accountRevision
    }

    fun resultIntent(updatedFeed: HomeFeedResponse.Data?): Intent =
        Intent()
            .putExtra(EXTRA, this)
            .apply { updatedFeed?.let { putExtra(EXTRA_UPDATED_FEED, it) } }

    fun editorIntent(context: Context): Intent =
        Intent(context, ReplyActivity::class.java)
            .putExtra("type", EDIT_FEED_TYPE)
            .putExtra(EXTRA, this)

    companion object {
        private const val EXTRA = "edit_feed_target"
        private const val EXTRA_UPDATED_FEED = "edit_feed_updated"

        fun fromIntent(intent: Intent): EditFeedTarget? =
            IntentCompat.getParcelableExtra(intent, EXTRA, EditFeedTarget::class.java)
                ?.takeIf { it.feedId.isNotBlank() }

        fun updatedFeedFromIntent(intent: Intent): HomeFeedResponse.Data? =
            IntentCompat.getParcelableExtra(intent, EXTRA_UPDATED_FEED, HomeFeedResponse.Data::class.java)
    }
}

internal sealed interface EditorAttachment {
    data class Remote(val url: String) : EditorAttachment
    data class Local(val image: ReplyDraftImage) : EditorAttachment
}

internal data class EditDraftState(
    val title: String,
    val message: String,
    val isPrivate: Boolean,
    val attachments: List<EditorAttachment>,
)
