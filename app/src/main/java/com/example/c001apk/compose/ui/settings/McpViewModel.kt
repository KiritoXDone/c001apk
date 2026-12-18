package com.example.c001apk.compose.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.mcp.McpCopyResult
import com.example.c001apk.compose.logic.mcp.McpServiceManager
import com.example.c001apk.compose.logic.mcp.McpUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@HiltViewModel
class McpViewModel @Inject constructor(
    private val mcpServiceManager: McpServiceManager,
) : ViewModel() {

    val uiState: StateFlow<McpUiState> = mcpServiceManager.uiState

    private val toastChannel = Channel<Int>(Channel.BUFFERED)
    val toastMessages: Flow<Int> = toastChannel.receiveAsFlow()

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            mcpServiceManager.setEnabled(enabled)
        }
    }

    fun setPort(port: Int) {
        viewModelScope.launch {
            mcpServiceManager.configure(newPort = port)
        }
    }

    fun setAllowLan(allowLan: Boolean) {
        viewModelScope.launch {
            mcpServiceManager.configure(allowLan = allowLan)
        }
    }

    fun setAllowCgnat(allowCgnat: Boolean) {
        viewModelScope.launch {
            mcpServiceManager.configure(allowCgnat = allowCgnat)
        }
    }

    fun refreshRemoteAddresses() {
        viewModelScope.launch {
            mcpServiceManager.refreshRemoteAddresses()
        }
    }

    fun rotateToken() {
        viewModelScope.launch {
            val rotated = mcpServiceManager.rotateToken()
            toastChannel.trySend(
                if (rotated) R.string.mcp_token_rotated else R.string.mcp_error_setup_failed,
            )
        }
    }

    fun copyConfig(host: String? = null) {
        viewModelScope.launch {
            val messageRes = when (mcpServiceManager.copyConfig(host)) {
                McpCopyResult.COPIED -> R.string.mcp_copied_secret_warning
                McpCopyResult.STALE_REMOTE_ADDRESS -> R.string.mcp_lan_address_stale
                McpCopyResult.FAILED -> R.string.mcp_copy_failed
            }
            toastChannel.trySend(messageRes)
        }
    }

    fun copyToken() {
        viewModelScope.launch {
            val copied = mcpServiceManager.copyToken()
            toastChannel.trySend(
                if (copied) R.string.mcp_copied_secret_warning else R.string.mcp_copy_failed,
            )
        }
    }

    fun clearHistory() {
        mcpServiceManager.clearHistory()
    }
}
