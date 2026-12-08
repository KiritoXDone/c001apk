package com.example.c001apk.compose.ui.follow

import com.example.c001apk.compose.logic.filter.loadFilteredPages
import com.example.c001apk.compose.logic.filter.ContentFilterStore
import com.example.c001apk.compose.logic.filter.ContentFilterEngine
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.logic.follow.LocalFollowPager
import com.example.c001apk.compose.logic.follow.LocalFollowStore
import com.example.c001apk.compose.logic.follow.LocalFollowTarget
import com.example.c001apk.compose.logic.follow.LocalFollowTargetType
import com.example.c001apk.compose.logic.follow.LocalFollowUser
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.repository.getLocalFollowTargetFeed
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal enum class LocalFollowSourceFilter { ALL, USER, TOPIC, DEVICE }

@HiltViewModel
class LocalFollowViewModel
@Inject
constructor(
    private val store: LocalFollowStore,
    networkRepo: NetworkRepo,
    blackListRepo: BlackListRepo,
    contentFilters: ContentFilterStore,
) : BaseViewModel(networkRepo, blackListRepo, contentFilters) {
    private var pager: LocalFollowPager? = null
    private var work: Job? = null
    private var loadGeneration = 0
    var warning by mutableStateOf<String?>(null)
        private set

    internal var sourceFilter by mutableStateOf(LocalFollowSourceFilter.ALL)
        private set
    var hasSelectedSubscriptions by mutableStateOf(false)
        private set

    private var subscriptions: Pair<List<LocalFollowUser>, List<LocalFollowTarget>>? = null

    init {
        viewModelScope.launch {
            combine(
                    store.data.map { it.localFollows to it.localFollowTargets }.distinctUntilChanged(),
                    blackListRepo.loadAllUserListFlow(),
                    blackListRepo.loadAllTopicListFlow(),
                ) { list, _, _ ->
                    list
                }
                .collect { follows ->
                    subscriptions = follows
                    refresh()
                }
        }
    }

    override suspend fun customFetchData(): Flow<LoadingState<List<HomeFeedResponse.Data>>> =
        flowOf(LoadingState.Empty)

    internal fun selectSourceFilter(filter: LocalFollowSourceFilter) {
        if (sourceFilter == filter) return
        sourceFilter = filter
        refresh()
    }

    override fun refresh() {
        val (users, targets) = subscriptions ?: return
        val selectedUsers = when (sourceFilter) {
            LocalFollowSourceFilter.ALL, LocalFollowSourceFilter.USER -> users
            LocalFollowSourceFilter.TOPIC, LocalFollowSourceFilter.DEVICE -> emptyList()
        }
        val selectedTargets = when (sourceFilter) {
            LocalFollowSourceFilter.ALL -> targets
            LocalFollowSourceFilter.USER -> emptyList()
            LocalFollowSourceFilter.TOPIC -> targets.filter { it.type == LocalFollowTargetType.TOPIC }
            LocalFollowSourceFilter.DEVICE -> targets.filter { it.type == LocalFollowTargetType.PRODUCT }
        }
        hasSelectedSubscriptions = selectedUsers.isNotEmpty() || selectedTargets.isNotEmpty()

        val generation = ++loadGeneration
        work?.cancel()
        pager = null
        warning = null
        automaticLoadPaused = false
        isEnd = !hasSelectedSubscriptions
        isLoadMore = false
        isRefreshing = hasSelectedSubscriptions
        footerState = FooterState.Success
        loadingState = if (hasSelectedSubscriptions) LoadingState.Loading else LoadingState.Empty
        if (!hasSelectedSubscriptions) return

        work = viewModelScope.launch {
            try {
                val userSources = selectedUsers.filterNot { blackListRepo.checkUid(it.uid) }.map { user ->
                    LocalFollowPager.Source(user.uid) { page, last ->
                        networkRepo.getUserFeed(user.uid, page, last, includeTop = false).first()
                    }
                }
                val targetSources = selectedTargets.filterNot { blackListRepo.checkTopic(it.title) }.map { target ->
                    LocalFollowPager.Source { page, last ->
                        networkRepo.getLocalFollowTargetFeed(target, page, last).first()
                    }
                }
                currentCoroutineContext().ensureActive()
                val current = LocalFollowPager(userSources + targetSources)
                pager = current
                append(current, reset = true)
            } finally {
                if (generation == loadGeneration) isRefreshing = false
            }
        }
    }

    override fun loadMore() {
        if (work?.isActive == true) return
        val current = pager ?: return
        if (current.isEnd) return
        val generation = loadGeneration
        work = viewModelScope.launch {
            isLoadMore = true
            footerState = FooterState.Loading
            try {
                append(current, reset = false)
            } finally {
                if (generation == loadGeneration) isLoadMore = false
            }
        }
    }

    private suspend fun append(current: LocalFollowPager, reset: Boolean) {
        val filters = ContentFilterEngine.forPreferences(contentFilters.data.first())
        val existing = if (reset) emptyList() else (loadingState as? LoadingState.Success)?.response.orEmpty()
        val combined = ArrayList<HomeFeedResponse.Data>(existing.size + 20).apply { addAll(existing) }
        val seenIds = HashSet<String?>(existing.size * 2 + 32).apply { existing.forEach { add(it.id) } }
        val paused = loadFilteredPages(
            fetch = { current.next() },
            accept = { items, _ ->
                val added = items.filterNot {
                    blackListRepo.checkUid(it.uid.orEmpty()) ||
                        blackListRepo.checkTopic(it.tags.orEmpty() + it.ttitle.orEmpty())
                }
                for (item in added) {
                    if (seenIds.add(item.id)) combined.add(item)
                }
                current.isEnd || current.warning != null || added.any { filters.match(it) == null }
            },
        )
        currentCoroutineContext().ensureActive()
        val message = when {
            current.failedSources > 0 -> AppLanguage.getString(R.string.follow_sources_failed, current.failedSources)
            paused || current.warning != null -> AppLanguage.getString(R.string.filter_batch_paused)
            else -> null
        }
        warning = message
        automaticLoadPaused = message != null
        isEnd = current.isEnd
        loadingState = when {
            combined.isNotEmpty() || paused -> LoadingState.Success(combined.sortedByDescending { it.dateline ?: 0L })
            message != null -> LoadingState.Error(message)
            else -> LoadingState.Empty
        }
        footerState = when {
            message != null -> FooterState.Error(message)
            isEnd -> FooterState.End
            else -> FooterState.Success
        }
    }
}

@HiltViewModel
class FollowSettingsViewModel @Inject constructor(private val store: LocalFollowStore) :
    androidx.lifecycle.ViewModel() {
    var removeError by mutableStateOf(false)
        private set

    fun select(value: Int) {
        viewModelScope.launch { store.select(value) }
    }

    fun quiet(enabled: Boolean) {
        viewModelScope.launch { store.setQuiet(enabled) }
    }

    fun remove(uid: String) = removeFollow { store.remove(uid) }

    fun remove(target: LocalFollowTarget) = removeFollow { store.setFollowed(target, false) }

    fun clearRemoveError() {
        removeError = false
    }

    private fun removeFollow(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (_: IOException) {
                removeError = true
            }
        }
    }
}
