package com.example.c001apk.compose.ui.ffflist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.logic.filter.loadFilteredPages
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.logic.follow.RelationshipPager
import com.example.c001apk.compose.logic.follow.RelationshipResults
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
internal class RelationshipSearchViewModel @Inject constructor(
    private val network: NetworkRepo,
    blackList: BlackListRepo,
) : ViewModel() {
    val blockedUsers = blackList.loadAllUserListFlow().map { rows -> rows.mapTo(mutableSetOf()) { it.data } }
    var results by mutableStateOf(RelationshipResults())
        private set
    var isLoading by mutableStateOf(false)
        private set
    private var pager: RelationshipPager? = null
    private var work: Job? = null
    private var paused = false

    fun start(list: RelationshipList, ownerUid: String?) {
        val path = list.path ?: return
        if (pager == null) {
            pager = RelationshipPager(list, ownerUid) { page, lastId ->
                network.getFollowList(path, ownerUid, null, null, page, lastId).first()
            }
        }
        if (!paused) loadMore()
    }

    fun stop() {
        work?.cancel()
        isLoading = false
    }

    fun loadMore() {
        val source = pager ?: return
        if (isLoading || results.complete) return
        isLoading = true
        paused = false
        results = results.copy(error = null)
        work = viewModelScope.launch {
            // 关键词仅在本机匹配。大名单分批读取，避免一次搜索扫描所有粉丝。
            loadFilteredPages(
                maxRequests = 10,
                fetch = {
                    delay(300)
                    source.next()
                },
                accept = { page, _ ->
                    results = page
                    page.complete || page.error != null
                },
            )
            paused = true
            isLoading = false
        }
    }
}
