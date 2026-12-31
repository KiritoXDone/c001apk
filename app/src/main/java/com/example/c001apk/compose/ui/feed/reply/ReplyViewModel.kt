package com.example.c001apk.compose.ui.feed.reply

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.logic.model.ANSWER_TYPE
import com.example.c001apk.compose.logic.model.EDIT_FEED_TYPE
import com.example.c001apk.compose.logic.model.FeedEditDetail
import com.example.c001apk.compose.logic.model.FeedEditSubmission
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.OSSUploadPrepareModel
import com.example.c001apk.compose.logic.model.OSSUploadPrepareResponse
import com.example.c001apk.compose.logic.model.VOTE_COMMENT_TYPE
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.repository.RecentEmojiRepo
import com.example.c001apk.compose.logic.state.FeedUpdateEvents
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReplyViewModel @Inject constructor(
    private val recentEmojiRepo: RecentEmojiRepo,
    private val networkRepo: NetworkRepo
) : ViewModel() {

    val recentList = recentEmojiRepo.recentEmojis

    var isInit = true
    var type: String? = null
    var rid: String? = null
    internal var voteCommentTarget: VoteCommentTarget? = null
    internal var answerTarget: AnswerTarget? = null
    internal var editFeedTarget: EditFeedTarget? = null
    internal var editDraft: EditDraftState? = null

    var editDetail = MutableStateFlow<FeedEditDetail?>(null)
        private set

    var editLoadError = MutableStateFlow<String?>(null)
        private set

    private var editDetailJob: Job? = null

    fun resetEditLoadError() {
        editLoadError.value = null
    }

    internal fun loadEditDetail(target: EditFeedTarget) {
        if (editDetail.value != null || editDetailJob?.isActive == true) return
        editDetailJob = viewModelScope.launch(Dispatchers.IO) {
            networkRepo.getFeedEditDetail(target.feedId, target.accountRevision)
                .collect { result ->
                    result.fold(
                        onSuccess = { detail ->
                            when {
                                !detail.isEditableType ->
                                    editLoadError.value = AppLanguage.getString(R.string.feed_edit_unsupported_type)
                                detail.hasUnsupportedArticleBlocks ->
                                    editLoadError.value = AppLanguage.getString(R.string.feed_edit_unsupported_article)
                                else -> editDetail.value = detail
                            }
                        },
                        onFailure = { error ->
                            editLoadError.value = (error as? Exception)?.let(ApiFailures::safeMessage)
                                ?: AppLanguage.getString(R.string.feed_edit_load_failed)
                        },
                    )
                }
        }
    }

    var responseData: HomeFeedResponse.Data? = null
    var toastText = MutableStateFlow<String?>(null)
        private set

    fun resetToast() {
        toastText.value = null
    }

    var replyAndFeedData = HashMap<String, String>()
    fun onPostReply() {
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.postReply(replyAndFeedData, rid.toString(), type.toString())
                .collect { result ->
                    val response = result.getOrNull()
                    if (response != null) {
                        if (response.data != null) {
                            responseData = response.data
                            postFinished.value = true
                        } else {
                            toastText.value = response.message
                            if (response.messageStatus == "err_request_captcha") {
                                onGetValidateCaptcha()
                            }
                        }
                    } else {
                        toastText.value = ApiFailures.safeMessage(result.exceptionOrNull())
                        result.exceptionOrNull()?.printStackTrace()
                    }
                }
        }
    }

    lateinit var requestValidateData: HashMap<String, String?>
    fun onPostRequestValidate() {
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.postRequestValidate(requestValidateData)
                .collect { result ->
                    val response = result.getOrNull()
                    if (response != null) {
                        if (response.data != null) {
                            toastText.value = response.data.count
                            if (response.data.count == "验证通过") {
                                postCurrentDraft()
                            }
                        } else if (response.message != null) {
                            toastText.value = response.message
                            if (response.message == "请输入正确的图形验证码") {
                                onGetValidateCaptcha()
                            }
                        }
                    } else {
                        toastText.value = ApiFailures.safeMessage(result.exceptionOrNull())
                        result.exceptionOrNull()?.printStackTrace()
                    }
                }
        }
    }


    var captchaImg = MutableStateFlow<Bitmap?>(null)
        private set

    fun resetCaptcha() {
        captchaImg.value = null
    }

    private fun onGetValidateCaptcha() {
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.getValidateCaptcha("/v6/account/captchaImage?${System.currentTimeMillis() / 1000}&w=270=&h=113")
                .collect { result ->
                    val response = result.getOrNull()
                    if (response != null) {
                        val responseBody = response.body()
                        val bitmap = BitmapFactory.decodeStream(responseBody?.byteStream())
                        captchaImg.value = bitmap
                    } else {
                        toastText.value = ApiFailures.safeMessage(result.exceptionOrNull())
                        result.exceptionOrNull()?.printStackTrace()
                    }
                }
        }
    }

    var postFinished = MutableStateFlow(false)
    private var createFeedJob: Job? = null

    fun postCurrentDraft() {
        when (type) {
            "createFeed", VOTE_COMMENT_TYPE, ANSWER_TYPE -> onPostCreateFeed()
            EDIT_FEED_TYPE -> onPostChangeFeed()
            else -> onPostReply()
        }
    }

    @Synchronized
    private fun onPostChangeFeed() {
        if (postFinished.value || createFeedJob?.isActive == true) return
        val target = editFeedTarget
        if (target?.isCurrentAccount() != true) {
            toastText.value = AppLanguage.getString(R.string.editor_account_changed_edit)
            return
        }
        val draft = HashMap(replyAndFeedData)
        createFeedJob = viewModelScope.launch(Dispatchers.IO) {
            networkRepo.postChangeFeed(draft, target.accountRevision)
                .collect { result ->
                    result.fold(
                        onSuccess = { submission ->
                            when (submission) {
                                is FeedEditSubmission.Success -> {
                                    responseData = submission.feed
                                    FeedUpdateEvents.updated(submission.feed)
                                    postFinished.value = true
                                }
                                is FeedEditSubmission.CaptchaRequired -> {
                                    toastText.value = submission.message
                                    onGetValidateCaptcha()
                                }
                                is FeedEditSubmission.Failure -> {
                                    toastText.value = submission.message
                                        ?: AppLanguage.getString(R.string.feed_edit_failed)
                                }
                            }
                        },
                        onFailure = { error ->
                            toastText.value = (error as? Exception)?.let(ApiFailures::safeMessage)
                                ?: AppLanguage.getString(R.string.feed_edit_failed)
                        },
                    )
                }
        }
    }

    @Synchronized
    private fun onPostCreateFeed() {
        if (postFinished.value || createFeedJob?.isActive == true) return
        val voteTarget = voteCommentTarget
        val answer = answerTarget
        if (type == ANSWER_TYPE && answer?.isCurrentAccount() != true) {
            toastText.value = AppLanguage.getString(R.string.editor_reopen_question)
            return
        }
        if (type == VOTE_COMMENT_TYPE && voteTarget?.isCurrentAccount() != true) {
            toastText.value = AppLanguage.getString(R.string.vote_account_changed)
            return
        }
        val draft = HashMap(replyAndFeedData)
        createFeedJob = viewModelScope.launch(Dispatchers.IO) {
            val submission = when {
                answer != null -> networkRepo.postAnswer(
                    questionId = answer.questionId,
                    message = draft["message"].orEmpty(),
                    pictureUrls = draft["pic"].orEmpty(),
                    accountRevision = answer.accountRevision,
                )
                voteTarget != null -> networkRepo.postVoteComment(
                    voteId = voteTarget.voteId,
                    message = draft["message"].orEmpty(),
                    pictureUrls = draft["pic"].orEmpty(),
                    anonymous = voteTarget.anonymous,
                    accountRevision = voteTarget.accountRevision,
                )
                else -> networkRepo.postCreateFeed(draft)
            }
            submission
                .collect { result ->
                    val response = result.getOrNull()
                    if (response != null) {
                        if (!response.data?.id.isNullOrBlank() && (response.error ?: 0) == 0) {
                            postFinished.value = true
                        } else {
                            toastText.value = response.message ?: AppLanguage.getString(R.string.feed_publish_failed)
                            if (response.messageStatus == "err_request_captcha") {
                                onGetValidateCaptcha()
                            }
                        }
                    } else {
                        toastText.value = (result.exceptionOrNull() as? Exception)
                            ?.let(ApiFailures::safeMessage) ?: AppLanguage.getString(R.string.feed_publish_failed)
                    }
                }
        }
    }

    fun updateRecentEmoji(emoji: String) {
        viewModelScope.launch(Dispatchers.IO) {
            recentEmojiRepo.rememberEmoji(emoji)
        }
    }

    fun deleteAll() {
        viewModelScope.launch(Dispatchers.IO) {
            recentEmojiRepo.deleteAll()
        }
    }

    var uploadImage = MutableStateFlow<OSSUploadPrepareResponse.Data?>(null)
        private set

    fun resetUpload() {
        uploadImage.value = null
    }

    fun onPostOSSUploadPrepare(imageList: List<OSSUploadPrepareModel>) {
        val ossUploadPrepareData = hashMapOf(
            "uploadBucket" to "image",
            "uploadDir" to "feed",
            "is_anonymous" to "0",
            "uploadFileList" to Gson().toJson(imageList),
            "toUid" to ""
        )
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.postOSSUploadPrepare(ossUploadPrepareData)
                .collect { result ->
                    val data = result.getOrNull()
                    if (data != null) {
                        if (data.message != null) {
                            toastText.value = data.message
                        } else if (data.data != null) {
                            uploadImage.value = data.data
                        }
                    } else {
                        toastText.value = ApiFailures.safeMessage(result.exceptionOrNull())
                        result.exceptionOrNull()?.printStackTrace()
                    }
                }
        }
    }

}
