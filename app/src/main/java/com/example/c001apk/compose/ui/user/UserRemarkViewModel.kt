package com.example.c001apk.compose.ui.user

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.repository.UserRemarkRepository
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.util.CookieUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@HiltViewModel
internal class UserRemarkViewModel @Inject constructor(
    private val repository: UserRemarkRepository,
) : ViewModel() {
    private val revision = CookieUtil.accountSession.revision
    val remarks = repository.remarks
    var saveState by mutableStateOf<LoadingState<Unit>>(LoadingState.Empty)
        private set

    fun retry() {
        viewModelScope.launch { repository.load(revision) }
    }

    fun reset() {
        saveState = LoadingState.Empty
    }

    fun save(uid: String, name: String) {
        if (saveState == LoadingState.Loading || saveState is LoadingState.Success) return
        saveState = LoadingState.Loading
        viewModelScope.launch {
            saveState = try {
                repository.save(revision, uid, name)
                LoadingState.Success(Unit)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                LoadingState.Error(ApiFailures.safeMessage(failure))
            }
        }
    }
}
