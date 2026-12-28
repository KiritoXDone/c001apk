package com.example.c001apk.compose.ui.appupdate

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.network.ApiFailure
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.logic.update.ApkDownloadStatus
import com.example.c001apk.compose.logic.update.ApkDownloadTask
import com.example.c001apk.compose.logic.update.ApkDownloads
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class ApkDownloadAction(
    @get:StringRes val label: Int,
    @get:StringRes val confirmation: Int? = null,
) {
    PAUSE(R.string.apk_download_pause, R.string.apk_download_pause_confirm),
    CANCEL(R.string.apk_download_cancel, R.string.apk_download_cancel_confirm),
    RESUME(R.string.apk_download_resume),
    RETRY(R.string.action_retry),
    INSTALL(R.string.apk_download_installer),
    DELETE(R.string.menu_delete, R.string.apk_download_delete_confirm),
}

@HiltViewModel
class ApkDownloadsViewModel @Inject constructor(
    private val downloads: ApkDownloads,
) : ViewModel() {
    private val _messages = MutableSharedFlow<String>()
    internal val messages = _messages.asSharedFlow()

    internal var busy by mutableStateOf(emptySet<String>())
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    internal val state = downloads.changes.flatMapLatest {
        flow<LoadingState<List<ApkDownloadTask>>> {
            // 每次进入或刷新时检查已下载文件，进度轮询仅检查新完成的任务。
            val verifiedFiles = mutableSetOf<Long>()
            do {
                val tasks = downloads.tasks(verifiedFiles)
                emit(if (tasks.isEmpty()) LoadingState.Empty else LoadingState.Success(tasks))
                if (tasks.none { it.status.isActive }) break
                tasks.filter { it.status == ApkDownloadStatus.COMPLETED }.mapNotNullTo(verifiedFiles) { it.id }
                delay(1_000L)
            } while (true)
        }.catch { emit(LoadingState.Error(AppLanguage.getString(R.string.loading_error_retry))) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), LoadingState.Loading)

    internal fun refresh() = downloads.refresh()

    internal fun perform(task: ApkDownloadTask, action: ApkDownloadAction) {
        val key = task.record.target.key
        if (key in busy) return
        busy += key
        viewModelScope.launch {
            try {
                when (action) {
                    ApkDownloadAction.PAUSE -> downloads.remove(task, pause = true)
                    ApkDownloadAction.CANCEL, ApkDownloadAction.DELETE -> downloads.remove(task, pause = false)
                    ApkDownloadAction.INSTALL -> downloads.install(task)
                    ApkDownloadAction.RESUME, ApkDownloadAction.RETRY -> {
                        val result = downloads.request(task.record.target, restart = task)
                        _messages.emit(AppLanguage.getString(result.message))
                    }
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                val message = when {
                    failure is ApiFailure -> ApiFailures.safeMessage(failure)
                    action == ApkDownloadAction.INSTALL -> AppLanguage.getString(R.string.apk_open_failed)
                    else -> AppLanguage.getString(R.string.apk_download_action_failed)
                }
                _messages.emit(message)
                refresh()
            } finally {
                busy -= key
            }
        }
    }
}
