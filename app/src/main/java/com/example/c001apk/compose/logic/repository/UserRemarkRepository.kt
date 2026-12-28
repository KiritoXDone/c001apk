package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.state.LoadingState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class UserRemarks(
    val accountRevision: Long,
    val ownerUid: String,
    val state: LoadingState<Map<String, String>>,
) {
    val names get() = (state as? LoadingState.Success)?.response.orEmpty()
}

internal fun UserRemarks?.forAccount(preferences: UserPreferencesCompat) = this?.takeIf {
    preferences.isLogin && it.ownerUid == preferences.uid && it.accountRevision == preferences.accountRevision
}

@Singleton
class UserRemarkRepository @Inject constructor(private val network: NetworkRepo) {
    private val mutableRemarks = MutableStateFlow<UserRemarks?>(null)
    val remarks = mutableRemarks.asStateFlow()
    private val mutex = Mutex()

    // 备注属于当前账号，只保存在内存中，切换时先撤掉旧名单再发起请求。
    suspend fun switchAccount(ownerUid: String?, revision: Long) {
        mutableRemarks.value = ownerUid?.takeIf(String::isNotBlank)?.let {
            UserRemarks(revision, it, LoadingState.Loading)
        }
        if (!ownerUid.isNullOrBlank()) load(revision, interactive = false)
    }

    suspend fun load(revision: Long, interactive: Boolean = true) = mutex.withLock {
        val account = requireAccount(revision)
        val loading = account.copy(state = LoadingState.Loading)
        mutableRemarks.value = loading
        val result = try {
            LoadingState.Success(withContext(Dispatchers.IO) {
                network.getUserRemarks(account.ownerUid, revision, interactive)
            })
        } catch (cancelled: CancellationException) {
            mutableRemarks.compareAndSet(loading, account)
            throw cancelled
        } catch (failure: Exception) {
            LoadingState.Error(ApiFailures.safeMessage(failure))
        }
        mutableRemarks.value = requireAccount(revision).copy(state = result)
    }

    suspend fun save(revision: Long, targetUid: String, name: String) = mutex.withLock {
        val account = requireAccount(revision)
        require(targetUid.isNotBlank() && targetUid != account.ownerUid)
        val updated = withContext(Dispatchers.IO) {
            network.updateUserRemark(account.ownerUid, targetUid, name, revision)
        }
        mutableRemarks.value = requireAccount(revision).copy(state = LoadingState.Success(updated))
    }

    private fun requireAccount(revision: Long) =
        mutableRemarks.value?.takeIf { it.accountRevision == revision }
            ?: throw CancellationException("账号已切换")
}
