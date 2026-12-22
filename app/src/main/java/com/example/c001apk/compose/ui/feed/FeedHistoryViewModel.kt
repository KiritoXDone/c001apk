package com.example.c001apk.compose.ui.feed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.logic.model.FeedRevision
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.parseArticleList
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.repository.FeedEditHistoryRepository
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.main.AppDestination
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface FeedHistoryContent {
    data class Revisions(val items: List<FeedRevision>) : FeedHistoryContent

    data class Version(
        val post: HomeFeedResponse.Data,
        val article: List<FeedArticleContentBean>?,
    ) : FeedHistoryContent
}

@HiltViewModel(assistedFactory = FeedHistoryViewModel.Factory::class)
internal class FeedHistoryViewModel @AssistedInject constructor(
    @Assisted private val route: AppDestination.FeedHistory,
    private val repository: FeedEditHistoryRepository,
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(route: AppDestination.FeedHistory): FeedHistoryViewModel
    }

    var state by mutableStateOf<LoadingState<FeedHistoryContent>>(LoadingState.Loading)
        private set
    var footer by mutableStateOf<FooterState>(FooterState.Success)
        private set
    private var page = 1

    init {
        load()
    }

    fun load() {
        if (footer == FooterState.Loading || footer == FooterState.End) return
        val revisions = (state as? LoadingState.Success)?.response as? FeedHistoryContent.Revisions
        if (revisions == null) state = LoadingState.Loading
        footer = FooterState.Loading
        viewModelScope.launch {
            try {
                val revisionId = route.revisionId
                if (revisionId != null) {
                    val post = repository.version(revisionId)
                    val article = withContext(Dispatchers.Default) { parseArticleList(post.messageRawOutput) }
                    state = LoadingState.Success(FeedHistoryContent.Version(post, article))
                    footer = FooterState.End
                    return@launch
                }

                val previous = revisions?.items.orEmpty()
                val batch = repository.revisions(route.feedId, page)
                val items = (previous + batch).distinctBy { it.isCurrent to it.id }
                if (items.isEmpty()) {
                    state = LoadingState.Empty
                    footer = FooterState.Success
                    return@launch
                }
                state = LoadingState.Success(FeedHistoryContent.Revisions(items))
                footer = if (items.size == previous.size) FooterState.End else FooterState.Success
                page++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = ApiFailures.safeMessage(e)
                if (revisions == null) state = LoadingState.Error(error)
                footer = FooterState.Error(error)
            }
        }
    }
}
