package com.example.c001apk.compose.ui.message

import com.example.c001apk.compose.logic.filter.ContentFilterStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.BaseViewModel
import com.example.c001apk.compose.ui.notification.NoticeType
import com.example.c001apk.compose.util.CookieUtil.atcommentme
import com.example.c001apk.compose.util.CookieUtil.atme
import com.example.c001apk.compose.util.CookieUtil.contacts_follow
import com.example.c001apk.compose.util.CookieUtil.feedlike
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.CookieUtil.message
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.encodeCookieValue
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Created by bggRGjQaUbCoE on 2024/6/11 */
@HiltViewModel(assistedFactory = MessageViewModel.ViewModelFactory::class)
class MessageViewModel
@AssistedInject
constructor(
    @Assisted val url: String,
    networkRepo: NetworkRepo,
    blackListRepo: BlackListRepo,
    contentFilters: ContentFilterStore,
    private val accounts: com.example.c001apk.compose.logic.accounts.AccountStore,
) : BaseViewModel(networkRepo, blackListRepo, contentFilters) {

    var fffList by mutableStateOf<List<String>>(emptyList())
        private set

    var badgeCounts by
        mutableStateOf(
            mapOf(
                NoticeType.AT to atme,
                NoticeType.COMMENT to atcommentme,
                NoticeType.LIKE to feedlike,
                NoticeType.FOLLOW to contacts_follow,
                NoticeType.MESSAGE to message,
                NoticeType.NOTIFICATION to CookieUtil.notification,
            ),
        )
        private set

    var unreadCount by mutableStateOf<Int?>(null)
        private set

    init {
        loadingState = LoadingState.Success(emptyList())
    }

    @AssistedFactory
    interface ViewModelFactory {
        fun create(url: String): MessageViewModel
    }

    override suspend fun customFetchData() = networkRepo.getMessage(url, page, lastItem)

    private suspend fun fetchProfile(session: CookieUtil.AccountSession) {
        networkRepo.getProfile(session.uid).collect { result ->
            if (session.revision != CookieUtil.accountSession.revision) return@collect
            val data = result.getOrNull()
            if (data?.data != null) {
                fffList =
                    listOf(
                        data.data.feed?.id ?: "0",
                        data.data.follow ?: "0",
                        data.data.fans ?: "0",
                    )
                accounts.refreshProfile(
                    session.revision,
                    avatar = data.data.userAvatar,
                    username = encodeCookieValue(data.data.username),
                    level = data.data.level,
                    experience = data.data.experience,
                    nextLevelExperience = data.data.nextLevelExperience,
                )
            } else {
                result.exceptionOrNull()?.printStackTrace()
            }
        }
    }

    private suspend fun onCheckCount(session: CookieUtil.AccountSession) {
        networkRepo.checkCount().collect { result ->
            if (session.revision != CookieUtil.accountSession.revision) return@collect
            result.getOrNull()?.data?.let {
                CookieUtil.atme = it.atme
                CookieUtil.atcommentme = it.atcommentme
                CookieUtil.feedlike = it.feedlike
                CookieUtil.contacts_follow = it.contactsFollow
                CookieUtil.message = it.message
                CookieUtil.notification = it.notification
                badgeCounts =
                    mapOf(
                        NoticeType.AT to it.atme,
                        NoticeType.COMMENT to it.atcommentme,
                        NoticeType.LIKE to it.feedlike,
                        NoticeType.FOLLOW to it.contactsFollow,
                        NoticeType.MESSAGE to it.message,
                        NoticeType.NOTIFICATION to it.notification,
                    )
                unreadCount = unreadBadgeCount()
            }
        }
    }

    private var refreshJob: Job? = null

    override fun refresh() = refresh(showIndicator = true)

    fun refreshSilently() = refresh(showIndicator = false)

    private fun refresh(showIndicator: Boolean) {
        if (!isLogin) return
        // A manual pull can show progress for an already running background refresh.
        if (showIndicator) isRefreshing = true
        if (refreshJob?.isActive == true) return
        val session = CookieUtil.accountSession
        refreshJob = viewModelScope.launch {
            try {
                coroutineScope {
                    launch { fetchProfile(session) }
                    launch { onCheckCount(session) }
                }
            } finally {
                isRefreshing = false
            }
        }
    }

    fun clearBadge(type: NoticeType): Int {
        // 打开分组不代表组内三类通知都已读，返回后以刷新结果为准。
        when (type) {
            NoticeType.AT -> CookieUtil.atme = 0
            NoticeType.COMMENT -> CookieUtil.atcommentme = 0
            NoticeType.LIKE -> CookieUtil.feedlike = 0
            NoticeType.FOLLOW -> CookieUtil.contacts_follow = 0
            NoticeType.MESSAGE -> CookieUtil.message = 0
            NoticeType.NOTIFICATION -> CookieUtil.notification = 0
            NoticeType.NOTICES -> return unreadBadgeCount()
        }
        badgeCounts = badgeCounts + (type to null)
        val count = unreadBadgeCount()
        unreadCount = count
        return count
    }

    private fun unreadBadgeCount(): Int =
        badgeCounts.values.sumOf { (it ?: 0).coerceAtLeast(0).toLong() }
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
}
