package com.example.c001apk.compose.ui.feed.reply

import android.content.Context
import android.content.Intent
import android.os.Parcelable
import androidx.core.content.IntentCompat
import com.example.c001apk.compose.logic.model.ANSWER_TYPE
import com.example.c001apk.compose.util.CookieUtil
import kotlinx.parcelize.Parcelize

@Parcelize
internal data class AnswerTarget(
    val questionId: String,
    val title: String,
    val accountRevision: Long,
) : Parcelable {
    fun isCurrentAccount(): Boolean = CookieUtil.accountSession.let {
        it.isLogin && it.revision == accountRevision
    }

    fun resultIntent(): Intent = Intent().putExtra(EXTRA, this)

    fun editorIntent(context: Context): Intent =
        Intent(context, ReplyActivity::class.java)
            .putExtra("type", ANSWER_TYPE)
            .putExtra(EXTRA, this)

    companion object {
        private const val EXTRA = "answer_target"

        fun fromIntent(intent: Intent): AnswerTarget? =
            IntentCompat.getParcelableExtra(intent, EXTRA, AnswerTarget::class.java)
                ?.takeIf { (it.questionId.toLongOrNull() ?: 0) > 0 }
    }
}
