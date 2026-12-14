package com.example.c001apk.compose.ui.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.repository.UserPreferencesRepository
import com.example.c001apk.compose.logic.state.LoadingState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Created by bggRGjQaUbCoE on 2024/6/10
 */
@HiltViewModel(assistedFactory = AppViewModel.ViewModelFactory::class)
class AppViewModel @AssistedInject constructor(
    @Assisted var packageName: String,
    private val networkRepo: NetworkRepo,
    private val blackListRepo: BlackListRepo,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    @AssistedFactory
    interface ViewModelFactory {
        fun create(packageName: String): AppViewModel
    }

    lateinit var id: String
    var title: String = EMPTY_STRING
    lateinit var versionName: String
    lateinit var versionCode: String
    lateinit var commentStatusText: String
    var commentStatus: Int = -1

    var isFollowed by mutableStateOf(false)
    var isBlocked by mutableStateOf(false)
        private set

    var appState by mutableStateOf<LoadingState<HomeFeedResponse.Data>>(LoadingState.Loading)
        private set

    init {
        if (packageName.isNotEmpty()) {
            fetchAppInfo()
        }
    }

    private fun fetchAppInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.getAppInfo(packageName)
                .collect { state ->
                    if (state is LoadingState.Success) {
                        val response = state.response
                        id = response.id.orEmpty()
                        title = response.title.orEmpty()
                        versionName = response.apkversionname.orEmpty()
                        versionCode = response.apkversioncode.orEmpty()
                        commentStatus = response.commentStatus ?: -1
                        commentStatusText = response.commentStatusText.orEmpty()
                        isFollowed = response.userAction?.follow == 1
                        checkIsBlocked(response.title.orEmpty())
                    }
                    appState = state
                }
        }
    }

    fun refresh() {
        appState = LoadingState.Loading
        fetchAppInfo()
    }

    data class PendingApkDownload(
        val url: String,
        val fileName: String,
    )

    private val _downloadRequests = MutableSharedFlow<PendingApkDownload>(extraBufferCapacity = 8)
    val downloadRequests = _downloadRequests.asSharedFlow()
    private val downloadUrlCache = ConcurrentHashMap<String, String>()

    fun onGetDownloadLink() {
        if (!::id.isInitialized || !::versionName.isInitialized || !::versionCode.isInitialized) return
        requestDownload(packageName, id, title, versionName, versionCode)
    }

    fun requestDownload(
        targetPackageName: String,
        targetId: String,
        targetTitle: String,
        targetVersionName: String,
        targetVersionCode: String,
    ) {
        val fileName = "$targetTitle-$targetVersionName-$targetVersionCode.apk"
        val cacheKey = "$targetPackageName:$targetId:$targetVersionCode"
        val cachedLink = downloadUrlCache[cacheKey]
        if (cachedLink != null) {
            _downloadRequests.tryEmit(PendingApkDownload(cachedLink, fileName))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.getAppDownloadLink(targetPackageName, targetId, targetVersionCode)
                .collect { result ->
                    val link = result.getOrNull()
                    if (link != null) {
                        downloadUrlCache[cacheKey] = link
                        _downloadRequests.emit(PendingApkDownload(link, fileName))
                    } else {
                        toastText = ApiFailures.safeMessage(result.exceptionOrNull())
                        result.exceptionOrNull()?.printStackTrace()
                    }
                }
        }
    }

    var updateState by mutableStateOf<LoadingState<List<HomeFeedResponse.Data>>>(LoadingState.Loading)
        private set

    fun fetchAppsUpdate(pkg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            updateState = LoadingState.Loading
            networkRepo.getAppsUpdate(pkg)
                .collect { state ->
                    updateState = state
                }
        }
    }

    fun ignoreAppUpdateOnce(packageName: String, remoteVersionKey: String) {
        if (packageName.isBlank() || remoteVersionKey.isBlank()) return
        viewModelScope.launch {
            userPreferencesRepository.ignoreAppUpdate(packageName, remoteVersionKey)
        }
    }

    fun ignoreAppUpdatePermanently(packageName: String) {
        if (packageName.isBlank()) return
        viewModelScope.launch {
            userPreferencesRepository.ignoreAppUpdate(packageName, EMPTY_STRING)
        }
    }

    fun restoreIgnoredAppUpdate(packageName: String) {
        if (packageName.isBlank()) return
        viewModelScope.launch {
            userPreferencesRepository.restoreAppUpdate(packageName)
        }
    }

    fun setAutoOpenDownloadedApk(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setAutoOpenDownloadedApk(enabled)
        }
    }

    var toastText by mutableStateOf<String?>(null)
        private set

    fun resetToastText() {
        toastText = null
    }

    fun onGetFollowApk() {
        val followUrl = if (isFollowed) "/v6/apk/unFollow"
        else "/v6/apk/follow"
        viewModelScope.launch(Dispatchers.IO) {
            networkRepo.getFollow(followUrl, null, id)
                .collect { result ->
                    val response = result.getOrNull()
                    if (response != null) {
                        if (!response.message.isNullOrEmpty()) {
                            toastText = response.message
                        } else if (response.data?.follow != null) {
                            toastText = AppLanguage.getString(if (isFollowed) R.string.user_unfollowed else R.string.user_followed)
                            isFollowed = !isFollowed
                        }
                    } else {
                        toastText = ApiFailures.safeMessage(result.exceptionOrNull())
                        result.exceptionOrNull()?.printStackTrace()
                    }
                }
        }
    }

    fun blockApp() {
        viewModelScope.launch(Dispatchers.IO) {
            if (isBlocked)
                blackListRepo.deleteTopic(title)
            else
                blackListRepo.saveTopic(title)
            isBlocked = !isBlocked
        }
    }

    private fun checkIsBlocked(title: String) {
        viewModelScope.launch(Dispatchers.IO) {
            isBlocked = blackListRepo.checkTopic(title)
        }
    }

}