package com.example.c001apk.compose.ui.feed

import com.example.c001apk.compose.logic.filter.CoinReplyFilter
import com.example.c001apk.compose.logic.filter.loadFilteredPages
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.logic.filter.ContentFilterStore
import com.example.c001apk.compose.logic.filter.ContentFilterEngine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.AnswerSort
import com.example.c001apk.compose.logic.model.FeedAiSummaryPlan
import com.example.c001apk.compose.logic.model.FeedAiSummaryState
import com.example.c001apk.compose.logic.model.FeedAiSummaryUpdate
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.logic.model.parseArticleList
import com.example.c001apk.compose.logic.model.FeedEntity
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.mergeEditedFeed
import com.example.c001apk.compose.logic.model.QuestionReference
import com.example.c001apk.compose.logic.model.toFavoriteReplyEntity
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.network.FeedAiSummaryProtocol
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.FeedAiSummaryRepository
import com.example.c001apk.compose.logic.repository.HistoryFavoriteRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.smid.hasRequestDeviceIdentity
import com.example.c001apk.compose.logic.state.FeedDeletionEvents
import com.example.c001apk.compose.logic.state.FeedUpdateEvents
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.BaseViewModel
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.feed.reply.AnswerTarget
import com.example.c001apk.compose.ui.feed.reply.VoteCommentTarget
import com.example.c001apk.compose.util.CookieUtil
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Created by bggRGjQaUbCoE on 2024/6/6 */
@HiltViewModel(assistedFactory = FeedViewModel.ViewModelFactory::class)
class FeedViewModel
@AssistedInject
constructor(
    @Assisted("id") var id: String,
    @Assisted("targetReplyId") var targetReplyId: String?,
    networkRepo: NetworkRepo,
    blackListRepo: BlackListRepo,
    contentFilters: ContentFilterStore,
    private val historyFavoriteRepo: HistoryFavoriteRepo,
    private val preferences: com.example.c001apk.compose.logic.repository.UserPreferencesRepository,
    private val aiSummaryRepository: FeedAiSummaryRepository,
) : BaseViewModel(networkRepo, blackListRepo, contentFilters) {

    @AssistedFactory
    interface ViewModelFactory {
        fun create(
            @Assisted("id") id: String,
            @Assisted("targetReplyId") targetReplyId: String? = null,
        ): FeedViewModel
    }

    var feedState by mutableStateOf<LoadingState<HomeFeedResponse.Data>>(LoadingState.Loading)
        private set

    var itemSize = 2

    lateinit var replyType: String
    private var discussMode: Int = 1
    var listType: String = "lastupdate_desc"
    var feedType: String = "feed"
    private var isQuestionFeed = false
    internal var answerSort by mutableStateOf(AnswerSort.HOT)
        private set
    internal var updatingQuestionFollow by mutableStateOf(false)
        private set
    private var questionFollowJob: kotlinx.coroutines.Job? = null
    private var blockStatus = 0
    var fromFeedAuthor = 0

    var topId by mutableStateOf<String?>(null)
        private set
    private var meId: String? = null

    var updatingReplyTop by mutableStateOf(false)
        private set

    var showCoinReplies by mutableStateOf(false)
        private set

    @Volatile
    private var recheckCoinFoldAfterFetch = false

    fun toggleCoinReplies() {
        showCoinReplies = !showCoinReplies
        if (showCoinReplies) {
            recheckCoinFoldAfterFetch = false
            if (
                automaticLoadPaused &&
                !isEnd &&
                (footerState as? FooterState.Error)?.errMsg == AppLanguage.getString(R.string.filter_batch_paused)
            ) {
                automaticLoadPaused = false
                footerState = FooterState.Success
            }
        } else if (isLoadMore || isRefreshing) {
            recheckCoinFoldAfterFetch = true
        }
    }

    fun resetCoinReplies() {
        recheckCoinFoldAfterFetch = false
        showCoinReplies = false
    }

    var articleList: List<FeedArticleContentBean>? = null

    var replyCount by mutableStateOf("0")
    var isFav by mutableStateOf(false)
    var isBlocked by mutableStateOf(false)
    private var feedJob: kotlinx.coroutines.Job? = null

    var isAccountCollected by mutableStateOf(false)
        private set

    var deletingFeed by mutableStateOf(false)
        private set

    var deletedFeedId by mutableStateOf<String?>(null)
        private set

    var submittingVote by mutableStateOf(false)
        private set

    var voteError by mutableStateOf<String?>(null)
        private set

    var aiSummaryState by mutableStateOf<FeedAiSummaryState>(FeedAiSummaryState.Hidden)
        private set

    private var deleteJob: kotlinx.coroutines.Job? = null
    private var voteJob: kotlinx.coroutines.Job? = null
    private var aiSummaryJob: kotlinx.coroutines.Job? = null
    private var replyAnchorJob: kotlinx.coroutines.Job? = null
    private var pinReplyJob: kotlinx.coroutines.Job? = null
    private var topSyncJob: kotlinx.coroutines.Job? = null
    private var editSyncJob: kotlinx.coroutines.Job? = null
    private var pinRequestSeq = 0L
    private val deletedReplyIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val togglingFavoriteReplyIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private var aiSummaryPlanKey: String? = null
    private var isVoteFeed = false
    private var localFavoriteBusy = false

    val favoriteReplyIds: StateFlow<Set<String>> =
        historyFavoriteRepo.loadAllFavoriteReplyIdsFlow()
            .map { it.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    private val guestReplyGate = GuestReplyGate(
        viewModelScope,
        preferences.data.map { hasRequestDeviceIdentity(it.xAppDevice) },
        awaitPublishedIdentity = { preferences.synchronizeDeviceIdentity() },
    )

    fun dismissTradeLinkHint() {
        viewModelScope.launch { preferences.setHideTradeLinkHint(true) }
    }

    val collections =
        FeedCollections(
            viewModelScope,
            networkRepo,
            onSaved = { feedId, collected -> if (feedId == id) isAccountCollected = collected },
            notify = { toastText = it },
        )

    fun deleteOwnFeed() {
        val feed = (feedState as? LoadingState.Success)?.response ?: return
        if (deletingFeed || !CookieUtil.isLogin || feed.uid != CookieUtil.uid) return
        val requestedId = id
        val revision = CookieUtil.accountSession.revision
        deletingFeed = true
        deleteJob = viewModelScope.launch {
            try {
                networkRepo.postDelete("/v6/feed/deleteFeed", requestedId).collect { result ->
                    if (requestedId != id || revision != CookieUtil.accountSession.revision)
                        return@collect
                    val response = result.getOrNull()
                    val success =
                        response != null &&
                            (response.error == null || response.error == 0) &&
                            (response.data?.count == "删除成功" || response.message == "删除成功")
                    if (success) {
                        deletedFeedId = requestedId
                        FeedDeletionEvents.deleted(
                            requestedId,
                        )
                        toastText = AppLanguage.getString(R.string.feed_deleted)
                    } else {
                        toastText =
                            response?.message
                                ?: (result.exceptionOrNull() as? Exception)?.let {
                                    ApiFailures.safeMessage(it)
                                }
                                ?: AppLanguage.getString(R.string.error_delete)
                    }
                }
            } finally {
                deletingFeed = false
            }
        }
    }

    fun hasOtherPinnedReply(replyId: String?): Boolean =
        !replyId.isNullOrBlank() && topId != null && topId != replyId

    fun toggleReplyTop(reply: HomeFeedResponse.Data) {
        val state = feedState as? LoadingState.Success ?: return
        val feed = state.response
        val targetId = reply.id?.takeIf(String::isNotBlank) ?: return
        if (!reply.isTopLevelReply()) return
        val account = CookieUtil.accountSession
        if (updatingReplyTop || state.isPublic || feed.isVoteFeed || !account.isLogin || feed.uid != account.uid) {
            return
        }
        val requestedFeedId = id
        val isCancel = topId == targetId
        val seq = ++pinRequestSeq
        updatingReplyTop = true
        pinReplyJob?.cancel()
        pinReplyJob = viewModelScope.launch {
            try {
                val result = networkRepo.postReplyTop(
                    feedId = requestedFeedId,
                    replyId = if (isCancel) null else targetId,
                ).first()
                if (requestedFeedId != id || account.revision != CookieUtil.accountSession.revision) {
                    return@launch
                }
                result.fold(
                    onSuccess = {
                        applyReplyTopState(
                            targetId = targetId,
                            isCancel = isCancel,
                            requestedFeedId = requestedFeedId,
                            accountRevision = account.revision,
                        )
                        toastText = AppLanguage.getString(
                            if (isCancel) R.string.feed_reply_unpinned else R.string.feed_reply_pinned,
                        )
                    },
                    onFailure = { error ->
                        toastText = (error as? Exception)?.let(ApiFailures::safeMessage)
                            ?: error.message?.takeIf(String::isNotBlank)
                            ?: AppLanguage.getString(R.string.error_load)
                    },
                )
            } finally {
                if (pinRequestSeq == seq) updatingReplyTop = false
            }
        }
    }

    private fun applyReplyTopState(
        targetId: String,
        isCancel: Boolean,
        requestedFeedId: String,
        accountRevision: Long,
    ) {
        val currentFeedState = feedState as? LoadingState.Success ?: return
        val currentFeed = currentFeedState.response
        val previousTop = currentFeed.topReplyRows?.firstOrNull()
        val unpinnedPrevious = previousTop?.copy(username = stripTopBadge(previousTop.username))

        if (isCancel) {
            topId = null
            val updatedReplyMe = currentFeed.replyMeRows?.map { item ->
                if (item.id == targetId) item.copy(username = stripTopBadge(item.username)) else item
            }
            feedState = currentFeedState.copy(
                response = currentFeed.copy(topReplyRows = null, replyMeRows = updatedReplyMe),
            )
            val currentList = loadingState
            if (currentList is LoadingState.Success) {
                val cleaned = currentList.response.map { item ->
                    if (item.id == targetId) item.copy(username = stripTopBadge(item.username)) else item
                }
                val restored = if (
                    listType == "lastupdate_desc" &&
                    unpinnedPrevious != null &&
                    unpinnedPrevious.id != meId &&
                    cleaned.none { it.id == unpinnedPrevious.id }
                ) {
                    listOf(unpinnedPrevious) + cleaned
                } else {
                    cleaned
                }
                loadingState = LoadingState.Success(restored)
            } else if (
                currentList is LoadingState.Empty &&
                listType == "lastupdate_desc" &&
                unpinnedPrevious != null &&
                unpinnedPrevious.id != meId
            ) {
                loadingState = LoadingState.Success(listOf(unpinnedPrevious))
            }
            return
        }

        // 已删除目标不再回写置顶状态，避免残留无效 topId。
        if (targetId in deletedReplyIds) return

        // 从当前实时状态解析目标评论，避免覆盖并发点赞或复活已删/已屏蔽评论。
        val liveReply = currentFeed.topReplyRows?.firstOrNull()?.takeIf { it.id == targetId }
            ?: (loadingState as? LoadingState.Success)?.response?.firstOrNull { it.id == targetId }
            ?: currentFeed.replyMeRows?.firstOrNull()?.takeIf { it.id == targetId }
        if (liveReply == null) {
            // 排序切换或本地屏蔽导致当前页无目标副本时，从详情接口回拉权威置顶行。
            syncTopReplyFromServer(requestedFeedId, accountRevision)
            return
        }
        val pinnedRows = listOf(liveReply.copy(username = withTopBadge(liveReply.username)))
        topId = targetId
        feedState = currentFeedState.copy(
            response = currentFeed.copy(topReplyRows = pinnedRows),
        )
        val currentList = loadingState
        if (currentList is LoadingState.Success) {
            val updated = if (listType == "lastupdate_desc") {
                val withoutTarget = currentList.response.filterNot { it.id == targetId }
                if (
                    unpinnedPrevious != null &&
                    unpinnedPrevious.id != targetId &&
                    unpinnedPrevious.id != meId &&
                    withoutTarget.none { it.id == unpinnedPrevious.id }
                ) {
                    listOf(unpinnedPrevious) + withoutTarget
                } else {
                    withoutTarget
                }
            } else {
                currentList.response.map { item ->
                    when {
                        item.id == targetId -> item.copy(username = withTopBadge(item.username))
                        previousTop != null && item.id == previousTop.id ->
                            item.copy(username = stripTopBadge(item.username))
                        else -> item
                    }
                }
            }
            loadingState = LoadingState.Success(updated)
        } else if (
            currentList is LoadingState.Empty &&
            listType == "lastupdate_desc" &&
            unpinnedPrevious != null &&
            unpinnedPrevious.id != targetId &&
            unpinnedPrevious.id != meId
        ) {
            loadingState = LoadingState.Success(listOf(unpinnedPrevious))
        }
    }

    private fun syncTopReplyFromServer(requestedFeedId: String, revision: Long) {
        topSyncJob?.cancel()
        topSyncJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val detail = (networkRepo.getFeedContent(feedDetailUrl(requestedFeedId, null))
                    .first { it !is LoadingState.Loading } as? LoadingState.Success)?.response
                    ?: return@launch
                if (requestedFeedId != id || revision != CookieUtil.accountSession.revision) return@launch
                val currentFeedState = feedState as? LoadingState.Success ?: return@launch
                val rawTop = detail.topReplyRows?.firstOrNull()
                val rawTopId = rawTop?.id?.takeIf(String::isNotBlank)
                if (rawTop == null || rawTopId == null || rawTopId in deletedReplyIds) {
                    topId = null
                    feedState = currentFeedState.copy(
                        response = currentFeedState.response.copy(topReplyRows = null),
                    )
                    return@launch
                }
                topId = rawTopId
                val visibleTop = if (blackListRepo.checkUid(rawTop.uid.orEmpty())) {
                    null
                } else {
                    formatTopReplyRow(rawTop)
                }
                feedState = currentFeedState.copy(
                    response = currentFeedState.response.copy(topReplyRows = visibleTop?.let(::listOf)),
                )
                val currentList = loadingState
                if (listType == "lastupdate_desc" && currentList is LoadingState.Success && topId != null) {
                    val deduped = currentList.response.filterNot { it.id == topId }
                    if (deduped.size != currentList.response.size) {
                        loadingState = LoadingState.Success(deduped)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 详情同步失败时保留现有展示，待下次刷新修正。
            }
        }
    }

    private suspend fun formatTopReplyRow(reply: HomeFeedResponse.Data): HomeFeedResponse.Data {
        val unameTag = if (reply.uid == feedUid) " [楼主]" else EMPTY_STRING
        val filteredNested = reply.replyRows
            ?.filterNot { blackListRepo.checkUid(it.uid.orEmpty()) }
            ?.map { it.copy(message = generateMess(it, feedUid, reply.uid)) }
        return reply.copy(
            username = "${reply.username}$unameTag$TOP_REPLY_BADGE",
            replyRows = filteredNested,
        )
    }

    private fun stripTopBadge(username: String?): String? =
        username?.removeSuffix(TOP_REPLY_BADGE)

    private fun withTopBadge(username: String?): String? =
        username?.let { if (it.endsWith(TOP_REPLY_BADGE)) it else "$it$TOP_REPLY_BADGE" }

    fun consumeFeedDeletion() {
        deletedFeedId = null
    }

    fun syncAiSummaryPlan(
        enableAiSummary: Boolean,
        useOfficialAiAssistant: Boolean,
        isLogin: Boolean,
    ) {
        val state = feedState as? LoadingState.Success ?: return
        val feed = state.response
        val feedId = feed.id?.takeIf(String::isNotBlank) ?: id
        val key =
            "$feedId|${state.isPublic}|${feed.isShowAiAssistant}|${feed.aiAccessKey}|" +
                "$isLogin|$enableAiSummary|$useOfficialAiAssistant"
        if (key == aiSummaryPlanKey) return
        aiSummaryPlanKey = key

        aiSummaryJob?.cancel()
        val plan =
            FeedAiSummaryProtocol.resolvePlan(
                feed = feed,
                articleList = articleList,
                isLogin = isLogin,
                isPublic = state.isPublic,
                enableAiSummary = enableAiSummary,
                useOfficialAiAssistant = useOfficialAiAssistant,
            )
        if (plan == null) {
            aiSummaryState = FeedAiSummaryState.Hidden
            return
        }
        startAiSummary(plan)
    }

    private fun startAiSummary(plan: FeedAiSummaryPlan) {
        val state = feedState as? LoadingState.Success ?: return
        val feed = state.response
        val feedId = feed.id?.takeIf(String::isNotBlank) ?: id
        val hasTitle =
            if (!articleList.isNullOrEmpty()) !feed.title.isNullOrBlank()
            else !feed.messageTitle.isNullOrBlank()
        val requestedId = id
        val revision = CookieUtil.accountSession.revision
        aiSummaryJob?.cancel()
        aiSummaryState = FeedAiSummaryState.Loading(modelName = plan.defaultModelLabel)
        aiSummaryJob =
            viewModelScope.launch {
                try {
                    aiSummaryRepository
                        .streamSummary(
                            feedId = feedId,
                            aiAccessKey = feed.aiAccessKey,
                            hasTitle = hasTitle,
                            mode = plan.mode,
                            expectedRevision = revision,
                        )
                        .collect { update ->
                            if (requestedId != id || revision != CookieUtil.accountSession.revision) {
                                return@collect
                            }
                            aiSummaryState =
                                when (update) {
                                    is FeedAiSummaryUpdate.PreparingContext ->
                                        FeedAiSummaryState.Loading(
                                            modelName = update.modelName ?: plan.defaultModelLabel,
                                            isPreparingContext = true,
                                        )
                                    is FeedAiSummaryUpdate.Generating ->
                                        FeedAiSummaryState.Loading(
                                            modelName = update.modelName ?: plan.defaultModelLabel,
                                        )
                                    is FeedAiSummaryUpdate.Streaming ->
                                        FeedAiSummaryState.Loading(
                                            text = update.text,
                                            modelName = update.modelName ?: plan.defaultModelLabel,
                                        )
                                    is FeedAiSummaryUpdate.Completed ->
                                        FeedAiSummaryState.Success(
                                            text = update.text,
                                            modelName = update.modelName ?: plan.defaultModelLabel,
                                        )
                                    FeedAiSummaryUpdate.Unavailable -> FeedAiSummaryState.Hidden
                                }
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    if (requestedId == id && revision == CookieUtil.accountSession.revision) {
                        aiSummaryState = FeedAiSummaryState.Hidden
                    }
                }
            }
    }

    fun submitVote(optionIds: Set<String>, anonymous: Boolean) {
        val state = feedState as? LoadingState.Success ?: return
        val vote = state.response.vote ?: return
        val voteId = vote.id?.takeIf(String::isNotBlank) ?: return
        val account = CookieUtil.accountSession
        if (submittingVote || isRefreshing || state.isPublic || !account.isLogin) return
        val now = System.currentTimeMillis() / 1_000
        if (vote.isUpcoming(now) || vote.isClosed(now) || vote.selectedIds.isNotEmpty()) return
        val validChoices = vote.availableOptions.mapNotNull { it.id }.filter(optionIds::contains)
        if (validChoices.size != optionIds.size || validChoices.size !in vote.selectionRange) return

        val requestedId = id
        val submitAnonymously = anonymous && vote.anonymousStatus == 1
        voteError = null
        submittingVote = true
        voteJob = viewModelScope.launch {
            try {
                val result = networkRepo.postVote(voteId, validChoices, submitAnonymously).first()
                if (id != requestedId || account.revision != CookieUtil.accountSession.revision) return@launch
                val current = feedState as? LoadingState.Success ?: return@launch
                if (current.response.vote?.id != voteId) return@launch
                val response = result.getOrNull()
                val updatedVote = response?.data
                if (updatedVote == null || (response.error ?: 0) != 0) {
                    voteError = (result.exceptionOrNull() as? Exception)?.let(ApiFailures::safeMessage)
                        ?: response?.message?.takeIf(String::isNotBlank)
                        ?: AppLanguage.getString(R.string.error_vote)
                    return@launch
                }
                val confirmedVote = updatedVote.copy(
                    userSelectedOption = updatedVote.userSelectedOption
                        ?.takeIf(String::isNotBlank) ?: validChoices.joinToString(","),
                    userAnonymousStatus = updatedVote.userAnonymousStatus ?: if (submitAnonymously) 1 else 0,
                )
                feedState = current.copy(response = current.response.copy(vote = confirmedVote))
                replyCount = confirmedVote.totalCommentNum?.toString() ?: replyCount
            } finally {
                if (id == requestedId) submittingVote = false
            }
        }
    }

    internal fun onVoteCommentPublished(target: VoteCommentTarget) {
        if (id != target.feedId || !target.isCurrentAccount()) return
        val current = feedState as? LoadingState.Success ?: return
        val vote = current.response.vote?.takeIf { it.id == target.voteId } ?: return
        feedState = current.copy(response = current.response.copy(vote = vote.copy(userVoteCommentStatus = 1)))
        refreshFeedWithReplies()
    }

    internal fun changeAnswerSort(sort: AnswerSort) {
        if (!isQuestionFeed || sort == answerSort) return
        answerSort = sort
        cancelFetch()
        resetParams()
        loadingState = LoadingState.Loading
        footerState = FooterState.Success
        isRefreshing = true
        startDiscussion(id, CookieUtil.accountSession.revision)
    }

    internal fun toggleQuestionFollow() {
        val state = feedState as? LoadingState.Success ?: return
        val account = CookieUtil.accountSession
        if (!state.response.isQuestionFeed || state.isPublic || !account.isLogin || updatingQuestionFollow) return
        val questionId = id
        val follow = !state.response.isQuestionFollowed
        updatingQuestionFollow = true
        questionFollowJob = viewModelScope.launch {
            try {
                val result = networkRepo.setQuestionFollow(questionId, follow, account.revision).first()
                if (id != questionId || account.revision != CookieUtil.accountSession.revision) return@launch
                result.exceptionOrNull()?.let {
                    toastText = ApiFailures.safeMessage(it)
                    return@launch
                }
                val current = feedState as? LoadingState.Success ?: return@launch
                val feed = current.response
                if (feed.isQuestionFollowed == follow) return@launch
                val action = feed.userAction ?: HomeFeedResponse.UserAction(like = null)
                feedState = current.copy(
                    response = feed.copy(
                        userAction = action.copy(follow = if (follow) 1 else 0),
                        questionFollowerCount = feed.questionFollowers?.let {
                            if (follow) it + 1 else (it - 1).coerceAtLeast(0)
                        },
                    ),
                )
            } finally {
                if (id == questionId) updatingQuestionFollow = false
            }
        }
    }

    internal fun onAnswerPublished(target: AnswerTarget) {
        val current = feedState as? LoadingState.Success ?: return
        val feed = current.response
        if (!target.isCurrentAccount() || feed.questionIdOrNull() != target.questionId) return
        if (feed.isQuestionFeed) {
            refreshFeedWithReplies()
        } else {
            val question = feed.extraData as? QuestionReference ?: return
            val count = question.questionAnswerNum ?: return
            feedState = current.copy(response = feed.copy(extraData = question.copy(questionAnswerNum = count + 1)))
        }
    }

    init {
        viewModelScope.launch {
            FeedUpdateEvents.events.collect { updated ->
                if (updated.id == id) {
                    onFeedEdited(updated)
                }
            }
        }
        fetchFeedData()
    }

    internal fun onFeedEdited(updated: HomeFeedResponse.Data) {
        val requestedId = id
        val revision = CookieUtil.accountSession.revision
        val current = feedState as? LoadingState.Success
        if (current != null && !current.isPublic) {
            val merged = current.response.mergeEditedFeed(updated)
            articleList = parseArticleList(merged.messageRawOutput)
            itemSize = computePostItemCount(merged, articleList)
            aiSummaryPlanKey = null
            feedState = current.copy(response = merged)
        }
        editSyncJob?.cancel()
        editSyncJob = viewModelScope.launch {
            try {
                val syncedState = withContext(Dispatchers.IO) {
                    networkRepo.getFeedContent(
                        url = feedDetailUrl(requestedId, null),
                        expectedAccountRevision = revision,
                    ).first { it !is LoadingState.Loading } as? LoadingState.Success
                } ?: return@launch
                if (syncedState.isPublic) return@launch
                if (requestedId != id || revision != CookieUtil.accountSession.revision) return@launch
                val latestState = feedState as? LoadingState.Success ?: return@launch
                val synced = syncedState.response.copy(
                    topReplyRows = latestState.response.topReplyRows,
                    replyMeRows = latestState.response.replyMeRows,
                )
                feedTypeName = synced.feedTypeName.orEmpty()
                feedType = synced.feedType.orEmpty()
                replyCount = synced.discussionCount
                articleList = parseArticleList(synced.messageRawOutput)
                itemSize = computePostItemCount(synced, articleList)
                aiSummaryPlanKey = null
                feedState = latestState.copy(response = synced)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 详情同步失败时保留刚刚提交成功的内容，待下次刷新修正。
            }
        }
    }

    private fun computePostItemCount(
        response: HomeFeedResponse.Data,
        parsedArticles: List<FeedArticleContentBean>?,
    ): Int {
        var count = 2
        if (!parsedArticles.isNullOrEmpty()) {
            if (!response.messageCover.isNullOrEmpty()) count++
            if (!response.title.isNullOrEmpty()) count++
            if (response.targetRow != null || !response.relationRows.isNullOrEmpty()) count++
            count += parsedArticles.size
        }
        return count
    }

    private fun HomeFeedResponse.Data.toFeedEntity(feedId: String) = FeedEntity(
        id = feedId,
        uid = uid.orEmpty(),
        uname = username.orEmpty(),
        avatar = userAvatar.orEmpty(),
        device = deviceTitle.orEmpty(),
        message = message.orEmpty().take(150),
        pubDate = dateline.toString(),
    )

    private fun fetchFeedData(verifyCaptcha: Boolean = false) {
        val requestedId = id
        val requestedReplyId = targetReplyId
        val revision = CookieUtil.accountSession.revision
        feedJob?.cancel()
        replyAnchorJob?.cancel()
        pinRequestSeq++
        pinReplyJob?.cancel()
        topSyncJob?.cancel()
        editSyncJob?.cancel()
        deletedReplyIds.clear()
        updatingReplyTop = false
        recheckCoinFoldAfterFetch = false
        showCoinReplies = false
        feedJob =
            viewModelScope.launch(Dispatchers.IO) {
                networkRepo
                    .getFeedContent(feedDetailUrl(requestedId, requestedReplyId), verifyCaptcha)
                    .collect { state ->
                        if (requestedId != id || revision != CookieUtil.accountSession.revision) return@collect
                        if (state is LoadingState.Success) {
                            val response = state.response

                            feedUid = response.uid.orEmpty()
                            feedUsername = response.username.orEmpty()
                            isVoteFeed = response.isVoteFeed
                            isQuestionFeed = response.isQuestionFeed
                            replyCount = response.discussionCount
                            feedTypeName = response.feedTypeName.orEmpty()
                            feedType = response.feedType.orEmpty()
                            topId = null
                            meId = null
                            if (response.isQuestionFeed) {
                                response.topReplyRows = null
                                response.replyMeRows = null
                            }

                            articleList = parseArticleList(response.messageRawOutput)
                            itemSize = computePostItemCount(response, articleList)
                            if (!response.topReplyRows.isNullOrEmpty()) {
                                response.topReplyRows?.getOrNull(0)?.let { reply ->
                                    topId = reply.id
                                    if (blackListRepo.checkUid(reply.uid.orEmpty())) {
                                        response.topReplyRows = null
                                    } else {
                                        response.topReplyRows = listOf(formatTopReplyRow(reply))
                                    }
                                }
                            }
                            if (!response.replyMeRows.isNullOrEmpty()) {
                                response.replyMeRows?.getOrNull(0)?.let { reply ->
                                    if (blackListRepo.checkUid(reply.uid.orEmpty())) {
                                        meId = null
                                        response.replyMeRows = null
                                    } else {
                                        meId = reply.id
                                        if (reply.uid == feedUid && reply.username?.endsWith(" [楼主]") != true) {
                                            reply.username = "${reply.username} [楼主]"
                                        }
                                        formatNestedReplyRows(reply)
                                    }
                                }
                            }
                            startDiscussion(requestedId, revision)

                            if (CookieUtil.recordHistory) {
                                historyFavoriteRepo.insertHistory(response.toFeedEntity(requestedId))
                            }
                            isAccountCollected = response.userAction?.collect == 1
                            isFav = historyFavoriteRepo.checkFavorite(id)
                            isBlocked = blackListRepo.checkUid(feedUid)
                            feedState = state
                            isRefreshing = false
                            val topReply = response.topReplyRows?.firstOrNull()
                            val matchedInTop = requestedReplyId != null && topReply != null &&
                                (topReply.id == requestedReplyId || topReply.replyRows.orEmpty().any { it.id == requestedReplyId })
                            if (!response.isQuestionFeed && !requestedReplyId.isNullOrBlank() && response.replyMeRows.isNullOrEmpty() && !matchedInTop && !state.isPublic) {
                                fetchReplyAnchorFallback(requestedId, requestedReplyId, revision)
                            }
                        } else {
                            feedState = state
                            isRefreshing = false
                        }
                    }
            }
    }

    private fun startDiscussion(requestedId: String, revision: Long) {
        guestReplyGate.start(
            isGuest = !CookieUtil.isLogin,
            isCurrent = { requestedId == id && revision == CookieUtil.accountSession.revision },
            onWaiting = {
                isRefreshing = false
                loadingState = LoadingState.Error(AppLanguage.getString(R.string.error_device_not_ready))
            },
            onReady = ::fetchData,
        )
    }

    private suspend fun formatNestedReplyRows(reply: HomeFeedResponse.Data) {
        if (!reply.replyRows.isNullOrEmpty()) {
            reply.replyRows =
                reply.replyRows
                    ?.filterNot { blackListRepo.checkUid(it.uid.orEmpty()) }
                    ?.map {
                        it.copy(
                            message = generateMess(it, feedUid, reply.uid),
                        )
                    }
        }
    }

    private fun fetchReplyAnchorFallback(
        requestedId: String,
        requestedReplyId: String,
        revision: Long,
    ) {
        replyAnchorJob?.cancel()
        replyAnchorJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val targetReply =
                    (networkRepo.getFeedContent("/v6/feed/replyDetail?id=$requestedReplyId")
                        .first { it !is LoadingState.Loading } as? LoadingState.Success)?.response
                        ?: return@launch
                if (requestedId != id || requestedReplyId != targetReplyId || revision != CookieUtil.accountSession.revision) return@launch
                val parentId = targetReply.rid?.takeIf { it > 0L }?.toString()
                val rootReply = if (parentId != null && parentId != targetReply.id) {
                    (networkRepo.getFeedContent("/v6/feed/replyDetail?id=$parentId")
                        .first { it !is LoadingState.Loading } as? LoadingState.Success)?.response
                        ?: targetReply
                } else targetReply
                if (requestedId != id || requestedReplyId != targetReplyId || revision != CookieUtil.accountSession.revision) return@launch
                if (blackListRepo.checkUid(rootReply.uid.orEmpty())) return@launch
                val currentFeedState = feedState as? LoadingState.Success ?: return@launch
                if (!currentFeedState.response.replyMeRows.isNullOrEmpty()) return@launch
                val anchorReply = rootReply.copy(
                    username = "${rootReply.username}${if (rootReply.uid == feedUid) " [楼主]" else EMPTY_STRING}",
                    replyRows = rootReply.replyRows
                        ?.filterNot { blackListRepo.checkUid(it.uid.orEmpty()) }
                        ?.map {
                            it.copy(message = generateMess(it, feedUid, rootReply.uid))
                        },
                )
                meId = anchorReply.id
                feedState = currentFeedState.copy(
                    response = currentFeedState.response.copy(replyMeRows = listOf(anchorReply)),
                )
                if (listType == "lastupdate_desc" && meId != null) {
                    (loadingState as? LoadingState.Success)?.let { listState ->
                        val deduped = listState.response.filterNot { it.id == meId }
                        if (deduped.size != listState.response.size) {
                            loadingState = LoadingState.Success(deduped)
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 评论详情不可用时退回评论区默认位置。
            }
        }
    }

    lateinit var feedUid: String
    lateinit var feedUsername: String
    var feedTypeName by mutableStateOf(EMPTY_STRING)

    override fun loadMore() {
        guestReplyGate.cancel()
        super.loadMore()
    }

    override suspend fun createVisibilityPredicate(
        filters: ContentFilterEngine,
    ): (HomeFeedResponse.Data) -> Boolean {
        if (isQuestionFeed) return { filters.match(it, FilterScope.FEED) == null }
        val foldSettingEnabled = !isVoteFeed && preferences.data.first().foldCoinReplies
        val normalizedTarget = targetReplyId?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
        // 每页到达时读取实时展开状态，避免翻页中途收起/展开导致漏补页或误暂停。
        return { item ->
            val foldCoins = foldSettingEnabled && !showCoinReplies
            filters.match(item, FilterScope.COMMENT) == null &&
                !(
                    foldCoins &&
                        item.id != topId &&
                        (normalizedTarget == null || !replyContainsTarget(item, normalizedTarget)) &&
                        CoinReplyFilter.isCoinOnlyReply(item)
                    )
        }
    }

    override suspend fun filterNestedItems(
        response: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data> {
        if (isVoteFeed) return response
        return response.map { item ->
            val nested = item.replyRows
            if (nested.isNullOrEmpty()) item
            else {
                val filtered = nested.filterNot { blackListRepo.checkUid(it.uid.orEmpty()) }
                if (filtered.size == nested.size) item else item.copy(replyRows = filtered)
            }
        }
    }

    override fun onFetchFinished() {
        if (!recheckCoinFoldAfterFetch) return
        recheckCoinFoldAfterFetch = false
        if (showCoinReplies || stopAutomaticLoading) return
        val loaded = (loadingState as? LoadingState.Success)?.response ?: return
        val normalizedTarget = targetReplyId?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
        val hasNonCoin = loaded.any { item ->
            item.id == topId ||
                (normalizedTarget != null && replyContainsTarget(item, normalizedTarget)) ||
                !CoinReplyFilter.isCoinOnlyReply(item)
        }
        if (!hasNonCoin) {
            loadMore()
        }
    }

    override suspend fun customFetchData() =
        if (isQuestionFeed) {
            networkRepo.getAnswerList(id, answerSort, page, firstItem, lastItem)
        } else if (isVoteFeed) {
            networkRepo.getVoteComments(id, page, firstItem, lastItem)
        } else networkRepo.getFeedContentReply(
            id,
            listType,
            page,
            firstItem,
            lastItem,
            discussMode,
            feedType,
            blockStatus,
            fromFeedAuthor,
        )

    override fun handleResponse(
        response: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data> {
        if (isQuestionFeed) {
            // 回答列表共用上方问题标题，每张回答卡仅展示作者和回答内容。
            return response.filter { it.entityType == "feed" && !it.id.isNullOrBlank() }
                .map { it.copy(entityId = it.entityId ?: it.id, messageTitle = null) }
        }
        if (isVoteFeed) return response.distinctBy { it.entityId ?: it.id }
        response.forEach { item ->
            val authorTag = if (item.uid == feedUid) " [楼主]" else EMPTY_STRING
            val topTag = if (listType != "lastupdate_desc" && item.id == topId) TOP_REPLY_BADGE else EMPTY_STRING
            item.username = "${item.username}$authorTag$topTag"
            if (!item.replyRows.isNullOrEmpty()) {
                item.replyRows =
                    item.replyRows?.map {
                        it.copy(
                            message =
                                generateMess(
                                    it,
                                    feedUid,
                                    item.uid,
                                ),
                        )
                    }
            }
        }

        return response
            .distinctBy { it.entityId }
            .filterNot {
                if (listType == "lastupdate_desc") it.id in listOf(topId, meId) else false
            }
    }

    var isPull = false

    override fun refresh() {
        if (!isRefreshing && !isLoadMore) {
            if (feedState is LoadingState.Success) {
                if (isVoteFeed && submittingVote) {
                    isPull = false
                    return
                }
                if ((isVoteFeed || isQuestionFeed) && isPull) {
                    refreshFeedWithReplies()
                    return
                }
                guestReplyGate.cancel()
                resetParams()
                isRefreshing = true
                fetchData()
            } else {
                if (isPull) {
                    isPull = false
                    viewModelScope.launch {
                        isRefreshing = true
                        delay(50)
                        isRefreshing = false
                    }
                }
                feedState = LoadingState.Loading
                fetchFeedData(verifyCaptcha = true)
            }
        }
    }

    private fun refreshFeedWithReplies() {
        guestReplyGate.cancel()
        cancelFetch()
        resetParams()
        isPull = false
        voteError = null
        isRefreshing = true
        fetchFeedData(verifyCaptcha = true)
    }

    private fun generateMess(
        reply: HomeFeedResponse.Data,
        feedUid: String?,
        uid: String?,
    ): String = run {
        val replyTag =
            when (reply.uid) {
                feedUid -> " [楼主] "
                uid -> " [层主] "
                else -> EMPTY_STRING
            }

        val rReplyTag =
            when (reply.ruid) {
                feedUid -> " [楼主] "
                uid -> " [层主] "
                else -> EMPTY_STRING
            }

        val rReplyUser =
            when (reply.ruid) {
                uid -> EMPTY_STRING
                else ->
                    """<a class="feed-link-uname" href="/u/${reply.ruid}">${reply.rusername}${rReplyTag}</a>"""
            }

        val replyPic =
            if (reply.pic.isNullOrEmpty()) EMPTY_STRING
            else
                """ <a class="feed-forward-pic" href="${reply.pic}">${AppLanguage.getString(R.string.reply_view_images, reply.picArr?.size ?: 1)}</a>"""

        """<a class="feed-link-uname" href="/u/${reply.uid}">${reply.username}${replyTag}</a>${AppLanguage.getString(R.string.reply_to_user, rReplyUser)}: ${reply.message}${replyPic}"""
    }

    private var isSheet: Boolean = false
    var frid: String? = null
    lateinit var replyId: String
    lateinit var replyUid: String
    lateinit var replyName: String
    private var replyPage = 1
    private var replyLastItem: String? = null
    var isEndReply = false
    private var replyAutomaticPaused by mutableStateOf(false)
    val stopReplyAutomaticLoading get() = isEndReply || replyAutomaticPaused
    private var replyFetchJob: kotlinx.coroutines.Job? = null
    private var replyFetchGeneration = 0
    var replyThreadId by mutableStateOf<String?>(null)
        private set
    var replyRootId by mutableStateOf<String?>(null)
        private set
    var replyFocusId by mutableStateOf<String?>(null)
        private set
    private var sheetThreadId: String? = null
    private var sheetThreadUid: String? = null
    private var sheetThreadFrid: String? = null
    val sheetHasParent: Boolean get() = !sheetThreadFrid.isNullOrEmpty()

    fun openReplyThread(id: String, uid: String, frid: String?, focusReplyId: String? = null) {
        resetReplyState()
        sheetThreadId = id
        sheetThreadUid = uid
        sheetThreadFrid = frid
        replyFocusId = focusReplyId
        replyThreadId = id
        fetchTotalReply()
    }

    fun prepareFeedReply() {
        isSheet = false
        frid = null
        replyId = id
        replyUid = feedUid
        replyName = feedUsername
        replyType = "feed"
    }

    fun prepareSheetReply(rid: String, uid: String, username: String) {
        isSheet = true
        replyId = rid
        replyUid = uid
        replyName = username
        replyType = "reply"
    }

    fun closeReplyThread() {
        replyThreadId = null
        resetReplyState()
    }

    private var isLoadMoreReply = false
    var replyLoadingState by
        mutableStateOf<LoadingState<List<HomeFeedResponse.Data>>>(LoadingState.Loading)
        private set

    var replyFooterState by mutableStateOf<FooterState>(FooterState.Success)
        private set

    private fun getReplyTop(): HomeFeedResponse.Data? {
        val threadId = sheetThreadId ?: return null
        val parentFrid = sheetThreadFrid?.takeIf(String::isNotEmpty)
        val rootId = parentFrid ?: threadId
        val feed = (feedState as? LoadingState.Success)?.response
        val replyTop =
            feed?.topReplyRows?.firstOrNull()?.takeIf { it.id == rootId }
                ?: feed?.replyMeRows?.firstOrNull()?.takeIf { it.id == rootId }
                ?: (loadingState as? LoadingState.Success)?.response?.find { it.id == rootId }
        return if (parentFrid != null) replyTop?.replyRows?.find { it.id == threadId }
        else replyTop
    }

    fun fetchTotalReply() {
        val targetId = sheetThreadId ?: return
        val threadUid = sheetThreadUid.orEmpty()
        val generation = ++replyFetchGeneration
        replyFetchJob?.cancel()
        val append = isLoadMoreReply
        replyAutomaticPaused = false
        replyFetchJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val filters = ContentFilterEngine.forPreferences(contentFilters.data.first())
                val paused = loadFilteredPages(
                    fetch = { networkRepo.getReply2Reply(targetId, replyPage, replyLastItem).first { it !is LoadingState.Loading } },
                    accept = { state, attempt ->
                        if (generation != replyFetchGeneration) throw kotlinx.coroutines.CancellationException()
                        when (state) {
                            LoadingState.Empty -> {
                                isEndReply = true
                                if (replyLoadingState !is LoadingState.Success) {
                                    replyLoadingState = getReplyTop()?.let {
                                        replyRootId = it.id
                                        LoadingState.Success(listOf(it))
                                    } ?: state
                                }
                                replyFooterState = FooterState.End
                                true
                            }
                            is LoadingState.Error -> {
                                replyAutomaticPaused = true
                                if (replyLoadingState is LoadingState.Success) replyFooterState = FooterState.Error(state.errMsg)
                                else replyLoadingState = state
                                true
                            }
                            is LoadingState.Success -> {
                                val raw = state.response
                                replyLastItem = raw.lastOrNull { !it.id.isNullOrBlank() }?.id ?: replyLastItem
                                isEndReply = raw.any { it.entityTemplate == "noMoreDataCard" }
                                var response = raw.filter {
                                    it.entityType == "feed_reply" && !blackListRepo.checkUid(it.uid.orEmpty())
                                }.map { it.copy(username = generateName(it, threadUid)) }
                                val hasVisible = response.any { filters.match(it, FilterScope.COMMENT) == null }
                                if (replyPage == 1) getReplyTop()?.let {
                                    replyRootId = it.id
                                    response = listOf(it) + response
                                }
                                replyPage++
                                if (append || attempt > 0) response = (replyLoadingState as? LoadingState.Success)?.response.orEmpty() + response
                                replyLoadingState = LoadingState.Success(response.distinctBy { it.entityId })
                                replyFooterState = if (isEndReply) FooterState.End else FooterState.Success
                                isEndReply || hasVisible
                            }
                            LoadingState.Loading -> true
                        }
                    },
                )
                if (paused) {
                    replyAutomaticPaused = true
                    replyFooterState = FooterState.Error(AppLanguage.getString(R.string.filter_batch_paused))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (generation == replyFetchGeneration) {
                    replyAutomaticPaused = true
                    val message = ApiFailures.safeMessage(failure)
                    if (replyLoadingState is LoadingState.Success) replyFooterState = FooterState.Error(message)
                    else replyLoadingState = LoadingState.Error(message)
                }
            } finally {
                if (generation == replyFetchGeneration) isLoadMoreReply = false
            }
        }
    }

    private fun generateName(data: HomeFeedResponse.Data, uid: String): String = run {
        val replyTag =
            when (data.uid) {
                feedUid -> " [楼主] "
                uid -> " [层主] "
                else -> EMPTY_STRING
            }

        val rReplyTag =
            when (data.ruid) {
                feedUid -> " [楼主] "
                uid -> " [层主] "
                else -> EMPTY_STRING
            }

        if (data.ruid == "0")
            """<a class="feed-link-uname" href="/u/${data.uid}">${data.username}$replyTag</a>"""
        else {
            val target = """<a class="feed-link-uname" href="/u/${data.rusername}">${data.rusername}$rReplyTag</a>"""
            """<a class="feed-link-uname" href="/u/${data.uid}">${data.username}$replyTag</a>${AppLanguage.getString(R.string.reply_to_user, target)}"""
        }
    }

    private fun resetReplyState() {
        replyFetchGeneration++
        replyFetchJob?.cancel()
        replyAutomaticPaused = false
        sheetThreadId = null
        sheetThreadUid = null
        sheetThreadFrid = null
        replyRootId = null
        replyFocusId = null
        replyPage = 1
        isLoadMoreReply = false
        isEndReply = false
        replyLastItem = null
        replyLoadingState = LoadingState.Loading
        replyFooterState = FooterState.Success
    }

    fun loadMoreReply() {
        if (!isLoadMoreReply && replyFetchJob?.isActive != true) {
            isEndReply = false
            isLoadMoreReply = true
            fetchTotalReply()
            if (replyLoadingState is LoadingState.Success) {
                replyFooterState = FooterState.Loading
            } else {
                replyLoadingState = LoadingState.Loading
            }
        }
    }

    override fun updateLikedItems(
        likeType: LikeType,
        update: (HomeFeedResponse.Data) -> HomeFeedResponse.Data,
    ) {
        super.updateLikedItems(likeType, update)
        if (likeType == LikeType.REPLY) {
            (replyLoadingState as? LoadingState.Success)?.let { state ->
                replyLoadingState = state.copy(response = state.response.map { it.updateReplyLikes(update) })
            }
        }
        val state = feedState as? LoadingState.Success ?: return
        val feed = state.response
        val updated = when (likeType) {
            LikeType.FEED -> update(feed)
            LikeType.REPLY -> feed.copy(
                topReplyRows = feed.topReplyRows?.map { it.updateReplyLikes(update) },
                replyMeRows = feed.replyMeRows?.map { it.updateReplyLikes(update) },
            )
        }
        feedState = state.copy(response = updated)
    }

    fun blockUser() {
        viewModelScope.launch(Dispatchers.IO) {
            if (isBlocked) blackListRepo.deleteUid(feedUid) else blackListRepo.saveUid(feedUid)
            isBlocked = !isBlocked
        }
    }

    fun toggleLocalFavorite() {
        val response = (feedState as? LoadingState.Success)?.response ?: return
        if (localFavoriteBusy) return
        val requestedId = id
        val wasFavorite = isFav
        localFavoriteBusy = true
        viewModelScope.launch {
            try {
                if (wasFavorite) historyFavoriteRepo.deleteFavorite(requestedId)
                else historyFavoriteRepo.insertFavorite(response.toFeedEntity(requestedId))
                if (requestedId == id) {
                    isFav = !wasFavorite
                    toastText = AppLanguage.getString(if (isFav) R.string.favorite_saved else R.string.favorite_removed)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                toastText = AppLanguage.getString(R.string.error_local_favorite)
            } finally {
                localFavoriteBusy = false
            }
        }
    }

    fun toggleReplyFavorite(reply: HomeFeedResponse.Data) {
        val replyId = reply.id?.takeIf { it.isNotBlank() && it != "0" } ?: return
        if (!togglingFavoriteReplyIds.add(replyId)) return
        val currentFeed = (feedState as? LoadingState.Success)?.response
        val requestedFeedId = id
        viewModelScope.launch {
            try {
                val existed = historyFavoriteRepo.checkFavoriteReply(replyId)
                if (existed) {
                    historyFavoriteRepo.deleteFavoriteReply(replyId)
                    toastText = AppLanguage.getString(R.string.reply_favorite_removed)
                } else {
                    val entity = reply.toFavoriteReplyEntity(
                        fallbackFeedId = requestedFeedId,
                        feed = currentFeed,
                    ) ?: return@launch
                    historyFavoriteRepo.insertFavoriteReply(entity)
                    toastText = AppLanguage.getString(R.string.reply_favorite_saved)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                toastText = AppLanguage.getString(R.string.error_local_favorite)
            } finally {
                togglingFavoriteReplyIds.remove(replyId)
            }
        }
    }

    override fun handleLoadMore(
        response: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data> {
        return response.distinctBy { it.entityId }
    }

    private fun applyBlockedUidToFeedHeaders(uid: String) {
        val currentFeedState = feedState as? LoadingState.Success ?: return
        var feedResponse = currentFeedState.response
        // 本地屏蔽仅隐藏展示，不清空服务器侧 topId，以免后续置顶跳过替换确认。
        feedResponse.topReplyRows?.getOrNull(0)?.let { reply ->
            feedResponse =
                if (reply.uid == uid) feedResponse.copy(topReplyRows = null)
                else feedResponse.copy(
                    topReplyRows = listOf(
                        reply.copy(replyRows = reply.replyRows?.filterNot { it.uid == uid }),
                    ),
                )
        }
        feedResponse.replyMeRows?.getOrNull(0)?.let { reply ->
            if (reply.uid == uid) {
                meId = null
                feedResponse = feedResponse.copy(replyMeRows = null)
            } else {
                feedResponse = feedResponse.copy(
                    replyMeRows = listOf(
                        reply.copy(replyRows = reply.replyRows?.filterNot { it.uid == uid }),
                    ),
                )
            }
        }
        feedState = currentFeedState.copy(response = feedResponse)
    }

    private fun filterBlockedNestedReplies(
        uid: String,
        items: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data> = items.map { item ->
        val nested = item.replyRows
        if (nested.isNullOrEmpty()) item
        else {
            val filtered = nested.filterNot { it.uid == uid }
            if (filtered.size == nested.size) item else item.copy(replyRows = filtered)
        }
    }

    override fun handleBlockUser(
        uid: String,
        response: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data> {
        applyBlockedUidToFeedHeaders(uid)
        return filterBlockedNestedReplies(uid, response)
    }

    fun onBlockReplyUser(uid: String) {
        val openedRootId = replyRootId
        viewModelScope.launch(Dispatchers.IO) {
            blackListRepo.saveUid(uid)

            val currentSheet = replyLoadingState
            val blockedSheetRoot = openedRootId != null &&
                replyRootId == openedRootId &&
                currentSheet is LoadingState.Success &&
                currentSheet.response.firstOrNull { it.id == openedRootId }?.uid == uid
            if (currentSheet is LoadingState.Success) {
                val filteredSheet = currentSheet.response.filterNot { it.uid == uid }
                replyLoadingState = LoadingState.Success(filteredSheet)
            }
            applyBlockedUidToFeedHeaders(uid)
            val currentMain = loadingState
            if (currentMain is LoadingState.Success) {
                val filteredMain = filterBlockedNestedReplies(
                    uid,
                    currentMain.response.filterNot { it.uid == uid },
                )
                loadingState = LoadingState.Success(filteredMain)
            }
            if (blockedSheetRoot && replyRootId == openedRootId) {
                closeReplyThread()
            }
        }
    }

    private fun applyDeletedReplyToFeedHeaders(deletedId: String, parentReplyId: String?) {
        val currentFeedState = feedState as? LoadingState.Success ?: return
        var feedResponse = currentFeedState.response
        if (parentReplyId != null) {
            feedResponse.topReplyRows?.getOrNull(0)?.takeIf { it.id == parentReplyId }?.let { reply ->
                feedResponse = feedResponse.copy(
                    topReplyRows = listOf(
                        reply.copy(replyRows = reply.replyRows?.filterNot { it.id == deletedId }),
                    ),
                )
            }
            feedResponse.replyMeRows?.getOrNull(0)?.takeIf { it.id == parentReplyId }?.let { reply ->
                feedResponse = feedResponse.copy(
                    replyMeRows = listOf(
                        reply.copy(replyRows = reply.replyRows?.filterNot { it.id == deletedId }),
                    ),
                )
            }
        } else {
            if (deletedId == topId) {
                topId = null
                feedResponse = feedResponse.copy(topReplyRows = null)
            }
            if (deletedId == meId) {
                meId = null
                feedResponse = feedResponse.copy(replyMeRows = null)
            }
        }
        feedState = currentFeedState.copy(response = feedResponse)
    }

    fun onDeleteRely(id: String, deleteType: LikeType) {
        val url = if (deleteType == LikeType.FEED) "/v6/feed/deleteFeed" else "/v6/feed/deleteReply"
        val openedRootId = replyRootId
        val openedFrid = sheetThreadFrid?.takeIf(String::isNotEmpty)
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.postDelete(url, id).collect { result ->
                val response = result.getOrNull()
                if (response != null) {
                    if (!response.message.isNullOrEmpty()) {
                        toastText = response.message
                    } else if (response.data?.count == "删除成功") {
                        deletedReplyIds.add(id)
                        toastText = response.data.count
                        if (openedRootId != null && replyRootId == openedRootId) {
                            val currentSheet = replyLoadingState as? LoadingState.Success
                            if (currentSheet != null) {
                                val dataList = currentSheet.response.filterNot { it.id == id }
                                replyLoadingState = LoadingState.Success(dataList)
                            }
                        }
                        val deletingOpenedRoot = openedRootId != null && id == openedRootId
                        val mainParentId = openedFrid ?: if (deletingOpenedRoot) null else openedRootId
                        applyDeletedReplyToFeedHeaders(deletedId = id, parentReplyId = mainParentId)
                        val currentMain = loadingState as? LoadingState.Success
                        if (currentMain != null) {
                            val updatedMain = if (mainParentId != null) {
                                currentMain.response.map { item ->
                                    if (item.id == mainParentId) {
                                        item.copy(replyRows = item.replyRows?.filterNot { it.id == id })
                                    } else item
                                }
                            } else {
                                currentMain.response.filterNot { it.id == id }
                            }
                            loadingState = LoadingState.Success(updatedMain)
                        }
                        if (deletingOpenedRoot && replyRootId == openedRootId) {
                            closeReplyThread()
                        }
                    }
                } else {
                    toastText = ApiFailures.safeMessage(result.exceptionOrNull())
                    result.exceptionOrNull()?.printStackTrace()
                }
            }
        }
    }

    private fun appendNestedReplyToMainState(
        parentId: String,
        nestedReply: HomeFeedResponse.Data,
    ) {
        val currentFeedState = feedState as? LoadingState.Success
        if (currentFeedState != null) {
            var feedResponse = currentFeedState.response
            var changed = false
            feedResponse.topReplyRows?.getOrNull(0)?.takeIf { it.id == parentId }?.let {
                changed = true
                feedResponse = feedResponse.copy(
                    topReplyRows = listOf(
                        it.copy(replyRows = (it.replyRows ?: emptyList()) + listOf(nestedReply)),
                    ),
                )
            }
            feedResponse.replyMeRows?.getOrNull(0)?.takeIf { it.id == parentId }?.let {
                changed = true
                feedResponse = feedResponse.copy(
                    replyMeRows = listOf(
                        it.copy(replyRows = (it.replyRows ?: emptyList()) + listOf(nestedReply)),
                    ),
                )
            }
            if (changed) {
                feedState = currentFeedState.copy(response = feedResponse)
            }
        }
        val currentMain = loadingState as? LoadingState.Success
        if (currentMain != null && currentMain.response.any { it.id == parentId }) {
            val updatedMain = currentMain.response.map { item ->
                if (item.id == parentId) {
                    item.copy(replyRows = (item.replyRows ?: emptyList()) + listOf(nestedReply))
                } else item
            }
            loadingState = LoadingState.Success(updatedMain)
        }
    }

    fun updateReply(data: HomeFeedResponse.Data) {
        val fromSheet = isSheet
        val targetReplyId = replyId
        val targetReplyUid = replyUid
        val targetReplyType = replyType
        val targetFrid = frid?.takeIf(String::isNotEmpty)
        val openedSheetRoot = sheetThreadFrid?.takeIf(String::isNotEmpty) ?: sheetThreadId
        val openedSheetUid = sheetThreadUid ?: targetReplyUid
        if (fromSheet) isSheet = false
        viewModelScope.launch(Dispatchers.IO) {
            if (fromSheet) {
                val sheetReply = data.copy(username = generateName(data, openedSheetUid))
                var response = (replyLoadingState as? LoadingState.Success)?.response ?: emptyList()
                val position = response.map { it.id }.indexOf(targetReplyId)
                response =
                    response.toMutableList().also {
                        it.add(position + 1, sheetReply)
                    }
                replyLoadingState = LoadingState.Success(response)
                openedSheetRoot?.let { parentId ->
                    val nestedReply = data.copy(message = generateMess(data, feedUid, openedSheetUid))
                    appendNestedReplyToMainState(parentId, nestedReply)
                }
            } else if (targetReplyType == "feed") {
                val response = (loadingState as? LoadingState.Success)?.response ?: emptyList()
                loadingState = LoadingState.Success(listOf(data) + response)
            } else {
                val parentId = targetFrid ?: targetReplyId
                val nestedReply = data.copy(message = generateMess(data, feedUid, targetReplyUid))
                appendNestedReplyToMainState(parentId, nestedReply)
            }
        }
    }

    override fun handleDeleteResponse(
        id: String,
        response: List<HomeFeedResponse.Data>,
        parentId: String?,
    ): List<HomeFeedResponse.Data>? {
        deletedReplyIds.add(id)
        val parentReplyId = parentId?.takeIf(String::isNotEmpty)
        applyDeletedReplyToFeedHeaders(deletedId = id, parentReplyId = parentReplyId)
        return if (parentReplyId != null) {
            if (response.any { it.id == parentReplyId }) {
                response.map { item ->
                    if (item.id == parentReplyId) {
                        item.copy(replyRows = item.replyRows?.filterNot { it.id == id })
                    } else item
                }
            } else {
                null
            }
        } else {
            if (response.any { it.id == id }) super.handleDeleteResponse(id, response) else null
        }
    }

    fun refresh(id: String, targetReplyId: String? = null) {
        closeReplyThread()
        this.id = id
        this.targetReplyId = targetReplyId
        resetParams()
        isRefreshing = false
        articleList = null
        itemSize = 2
        resetState()
        refresh()
    }

    private fun resetParams() {
        page = 1
        isEnd = false
        isLoadMore = false
        firstItem = null
        lastItem = null
    }

    fun resetState() {
        guestReplyGate.cancel()
        collections.reset()
        deleteJob?.cancel()
        questionFollowJob?.cancel()
        updatingQuestionFollow = false
        answerSort = AnswerSort.HOT
        isQuestionFeed = false
        voteJob?.cancel()
        aiSummaryJob?.cancel()
        replyAnchorJob?.cancel()
        pinRequestSeq++
        pinReplyJob?.cancel()
        topSyncJob?.cancel()
        editSyncJob?.cancel()
        deletedReplyIds.clear()
        updatingReplyTop = false
        recheckCoinFoldAfterFetch = false
        showCoinReplies = false
        aiSummaryPlanKey = null
        aiSummaryState = FeedAiSummaryState.Hidden
        submittingVote = false
        voteError = null
        isVoteFeed = false
        deletingFeed = false
        deletedFeedId = null
        isAccountCollected = false
        isFav = false
        topId = null
        meId = null
        feedJob?.cancel()
        cancelFetch()
        feedTypeName = EMPTY_STRING
        feedState = LoadingState.Loading
        loadingState = LoadingState.Loading
    }

    private companion object {
        const val TOP_REPLY_BADGE = " [置顶]"
    }
}
