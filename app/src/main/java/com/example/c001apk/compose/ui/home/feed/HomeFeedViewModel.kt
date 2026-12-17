package com.example.c001apk.compose.ui.home.feed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.filter.ContentFilterStore
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.repository.UserPreferencesRepository
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.BaseViewModel
import com.example.c001apk.compose.ui.home.TabType
import com.example.c001apk.compose.util.CookieUtil
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

internal const val ALL_FOLLOW_FEED_URL = "/page?url=V9_HOME_TAB_FOLLOW"

/** Created by bggRGjQaUbCoE on 2024/6/3 */
@HiltViewModel(assistedFactory = HomeFeedViewModel.ViewModelFactory::class)
class HomeFeedViewModel
@AssistedInject
constructor(
    @Assisted val type: TabType = TabType.FEED,
    @Assisted("dataListUrl") var dataListUrl: String,
    @Assisted("dataListTitle") var dataListTitle: String,
    @Assisted("installTime") var installTime: String,
    @Assisted("autoLoadHomeFeed") autoLoadHomeFeed: Boolean,
    networkRepo: NetworkRepo,
    blackListRepo: BlackListRepo,
    contentFilters: ContentFilterStore,
    private val userPreferencesRepository: UserPreferencesRepository,
) : BaseViewModel(networkRepo, blackListRepo, contentFilters) {

    private val coolPicPages = CoolPicPageLoader(dataListUrl, dataListTitle) { url, title, page, last ->
        networkRepo.getDataList(url, title, null, last, page).first { it !is LoadingState.Loading }
    }

    var recentFollowUpdates by mutableStateOf<HomeFeedResponse.Data?>(null)
        private set

    var deferredInitialLoad by mutableStateOf(false)
        private set

    private var recentUpdatesJob: Job? = null

    @AssistedFactory
    interface ViewModelFactory {
        fun create(
            type: TabType,
            @Assisted("dataListUrl") dataListUrl: String,
            @Assisted("dataListTitle") dataListTitle: String,
            @Assisted("installTime") installTime: String,
            @Assisted("autoLoadHomeFeed") autoLoadHomeFeed: Boolean = true,
        ): HomeFeedViewModel
    }

    init {
        if (installTime.isEmpty()) {
            installTime = System.currentTimeMillis().toString()
            setInstallTime()
        }
        if (type == TabType.FEED && !autoLoadHomeFeed) {
            deferredInitialLoad = true
            loadingState = LoadingState.Error(AppLanguage.getString(R.string.home_feed_tap_to_load))
        } else {
            fetchData()
        }
        loadRecentFollowUpdates()
    }

    private fun loadRecentFollowUpdates() {
        val account = CookieUtil.accountSession
        if (type != TabType.FOLLOW || dataListUrl != ALL_FOLLOW_FEED_URL || !account.isLogin) return
        recentUpdatesJob?.cancel()
        recentUpdatesJob = viewModelScope.launch {
            val result = networkRepo.getDataList("V15_HOME_TAB_FOLLOW", dataListTitle, null, null, 1)
                .first { it !is LoadingState.Loading }
            if (account.revision != CookieUtil.accountSession.revision) return@launch
            when (result) {
                is LoadingState.Success -> recentFollowUpdates = result.response.firstOrNull {
                    it.entityTemplate == "iconScrollCard" && !it.entities.isNullOrEmpty()
                }
                LoadingState.Empty -> recentFollowUpdates = null
                is LoadingState.Error, LoadingState.Loading -> Unit
            }
        }
    }

    override suspend fun customFetchData() =
        when (type) {
            TabType.FOLLOW,
            TabType.HOT ->
                networkRepo.getDataList(dataListUrl, dataListTitle, null, lastItem, page)

            TabType.COOLPIC -> flow { emit(coolPicPages.load(page, lastItem)) }

            TabType.FEED ->
                networkRepo.getHomeFeed(page, firstLaunch, installTime, firstItem, lastItem)

            else -> throw IllegalArgumentException("invalid type: ${type.name}")
        }

    override fun loadMore() {
        if (deferredInitialLoad) {
            deferredInitialLoad = false
            loadingState = LoadingState.Loading
            fetchData()
            return
        }
        super.loadMore()
    }

    override fun refresh() {
        if (deferredInitialLoad) {
            deferredInitialLoad = false
            loadingState = LoadingState.Loading
        }
        if (!isRefreshing) loadRecentFollowUpdates()
        firstLaunch = 0
        super.refresh()
    }

    // Home visibility is applied to the displayed list, not to the fetched data.
    override fun isAdditionalItemSupported(item: HomeFeedResponse.Data): Boolean =
        type == TabType.FEED && item.homeFeedHeader() != null

    override fun handleResponse(
        response: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data>? {
        firstLaunch = 0
        if (type == TabType.COOLPIC && coolPicPages.emptyFeed) isEnd = true
        return null
    }

    private fun setInstallTime() {
        viewModelScope.launch {
            userPreferencesRepository.setInstallTime(installTime)
        }
    }

    override fun handleLoadMore(
        response: List<HomeFeedResponse.Data>,
    ): List<HomeFeedResponse.Data> {
        return response.distinctBy { it.entityId }
    }
}
