package com.example.c001apk.compose.ui.feed.reply

import androidx.lifecycle.ViewModel
import com.example.c001apk.compose.logic.accounts.AccountStore
import com.example.c001apk.compose.logic.repository.RecentAtUserRepo
import com.example.c001apk.compose.logic.repository.UserRemarkRepository
import com.example.c001apk.compose.logic.repository.forAccount
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@HiltViewModel
class AtTopicViewModel @Inject constructor(
    private val recentAtUserRepo: RecentAtUserRepo,
    remarks: UserRemarkRepository,
    accounts: AccountStore,
) : ViewModel() {
    val recentUsers = recentAtUserRepo.loadAllListFlow()
    val remarkNames = combine(remarks.remarks, accounts.data) { current, preferences ->
        current.forAccount(preferences)?.names.orEmpty()
    }.distinctUntilChanged()

    suspend fun rememberUser(username: String, avatar: String) {
        recentAtUserRepo.rememberUser(username, avatar)
    }
}
