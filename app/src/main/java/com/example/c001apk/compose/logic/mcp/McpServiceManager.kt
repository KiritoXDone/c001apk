package com.example.c001apk.compose.logic.mcp

import android.app.ForegroundServiceStartNotAllowedException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.PersistableBundle
import android.util.Base64
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.example.c001apk.compose.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class McpCallRecord(
    val id: Long,
    val timeText: String,
    val toolName: String,
    val succeeded: Boolean,
)

data class McpUiState(
    val running: Boolean = false,
    val busy: Boolean = false,
    val port: Int = McpServer.DEFAULT_PORT,
    val allowLan: Boolean = false,
    val lanAddresses: List<String> = emptyList(),
    @param:StringRes val errorRes: Int? = null,
    val history: List<McpCallRecord> = emptyList(),
) {
    val localUrl: String
        get() = "http://127.0.0.1:$port${McpServer.MCP_PATH}"

    fun lanUrl(host: String): String = "http://$host:$port${McpServer.MCP_PATH}"
}

@Singleton
class McpServiceManager @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val reader: CoolapkMcpReader,
) {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleMutex = Mutex()
    private val secureRandom = SecureRandom()
    private val sessionGenerator = AtomicLong(0L)
    private val recordIdGenerator = AtomicLong(0L)

    private val _uiState = MutableStateFlow(McpUiState())
    val uiState: StateFlow<McpUiState> = _uiState.asStateFlow()

    private var prefsLoaded = false
    private var cachedPrefs: SharedPreferences? = null
    private var cachedToken: String? = null
    private var cachedPort: Int = McpServer.DEFAULT_PORT
    private var cachedAllowLan: Boolean = false
    private var server: McpServer? = null
    private var pendingRestore: Boolean = true

    @Volatile
    private var activeSessionId: Long = 0L

    init {
        serviceScope.launch {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
            }
        }
    }

    internal fun isActiveSession(sessionId: Long): Boolean =
        sessionId != 0L && activeSessionId == sessionId

    fun restoreIfNeeded() {
        serviceScope.launch {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                if (!pendingRestore) return@withLock
                pendingRestore = false
                val shouldEnable = requirePrefsLocked().getBoolean(KEY_ENABLED, false)
                if (shouldEnable && server == null) {
                    startLocked(persistEnabled = false)
                }
            }
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        serviceScope.async {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                pendingRestore = false
                if (enabled) {
                    if (server != null) return@withLock
                    startLocked(persistEnabled = true)
                } else {
                    if (server == null) {
                        runCatching { persistBooleanLocked(KEY_ENABLED, false) }
                        _uiState.update { it.copy(running = false, busy = false, errorRes = null) }
                        return@withLock
                    }
                    stopLocked(persistEnabled = true)
                }
            }
        }.await()
    }

    suspend fun configure(newPort: Int? = null, allowLan: Boolean? = null): Boolean =
        serviceScope.async {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                if (server != null) return@withLock false
                val targetPort = newPort ?: cachedPort
                if (targetPort !in McpServer.MIN_PORT..McpServer.MAX_PORT) return@withLock false
                val targetLan = allowLan ?: cachedAllowLan

                val saved = requirePrefsLocked().edit()
                    .putInt(KEY_PORT, targetPort)
                    .putBoolean(KEY_ALLOW_LAN, targetLan)
                    .commit()
                if (!saved) {
                    _uiState.update { it.copy(errorRes = R.string.mcp_error_setup_failed) }
                    return@withLock false
                }

                cachedPort = targetPort
                cachedAllowLan = targetLan
                val addresses = if (targetLan) listPrivateIpv4Addresses() else emptyList()
                _uiState.update {
                    it.copy(
                        port = targetPort,
                        allowLan = targetLan,
                        lanAddresses = addresses,
                        errorRes = null,
                    )
                }
                true
            }
        }.await()

    suspend fun rotateToken(): Boolean =
        serviceScope.async {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                val newToken = generateToken()
                if (!persistStringLocked(KEY_TOKEN, newToken)) {
                    _uiState.update { it.copy(errorRes = R.string.mcp_error_setup_failed) }
                    return@withLock false
                }
                cachedToken = newToken
                server?.updateToken(newToken)
                true
            }
        }.await()

    suspend fun refreshLanAddresses() {
        serviceScope.async {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                val addresses = if (cachedAllowLan) listPrivateIpv4Addresses() else emptyList()
                _uiState.update { it.copy(lanAddresses = addresses) }
            }
        }.await()
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    suspend fun copyConfig(host: String? = null): Boolean {
        val payload = serviceScope.async {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                val token = cachedToken
                if (server == null || token == null || token.length < McpServer.MIN_TOKEN_LENGTH) {
                    return@withLock null
                }
                if (host != null && !isPrivateIpv4(host)) {
                    return@withLock null
                }
                val url = if (host == null) {
                    "http://127.0.0.1:$cachedPort${McpServer.MCP_PATH}"
                } else {
                    "http://$host:$cachedPort${McpServer.MCP_PATH}"
                }
                val json = buildJsonObject {
                    put(
                        "mcpServers",
                        buildJsonObject {
                            put(
                                "c001apk",
                                buildJsonObject {
                                    put("type", "http")
                                    put("url", url)
                                    put(
                                        "headers",
                                        buildJsonObject {
                                            put("Authorization", "Bearer $token")
                                        },
                                    )
                                },
                            )
                        },
                    )
                }
                prettyJson.encodeToString(JsonObject.serializer(), json)
            }
        }.await() ?: return false

        return copySensitiveToClipboard(payload)
    }

    suspend fun copyToken(): Boolean {
        val token = serviceScope.async {
            lifecycleMutex.withLock {
                ensureLoadedLocked()
                val current = cachedToken
                if (server == null || current == null || current.length < McpServer.MIN_TOKEN_LENGTH) {
                    null
                } else {
                    current
                }
            }
        }.await() ?: return false

        return copySensitiveToClipboard(token)
    }

    internal fun stopForTaskRemoved(sessionId: Long) {
        serviceScope.launch {
            lifecycleMutex.withLock {
                if (activeSessionId != sessionId) return@withLock
                pendingRestore = true
                stopLocked(persistEnabled = false)
            }
        }
    }

    internal fun onForegroundServiceDestroyed(sessionId: Long) {
        serviceScope.launch {
            lifecycleMutex.withLock {
                if (activeSessionId != sessionId) return@withLock
                stopLocked(persistEnabled = false)
            }
        }
    }

    private suspend fun startLocked(persistEnabled: Boolean) {
        _uiState.update { it.copy(busy = true, errorRes = null) }
        var candidate: McpServer? = null
        var startedService = false
        try {
            val port = cachedPort
            if (port !in McpServer.MIN_PORT..McpServer.MAX_PORT) {
                throw IOException("Invalid port")
            }
            val token = ensureTokenLocked()
            val allowLan = cachedAllowLan
            val addresses = if (allowLan) listPrivateIpv4Addresses() else emptyList()

            candidate = McpServer(
                reader = reader::read,
                initialToken = token,
                onCall = ::recordCall,
            )
            candidate.start(port = port, allowLan = allowLan)

            val sessionId = sessionGenerator.incrementAndGet()
            activeSessionId = sessionId
            val serviceIntent = Intent(appContext, McpForegroundService::class.java).apply {
                putExtra(McpForegroundService.EXTRA_SESSION_ID, sessionId)
            }
            startForegroundServiceSafely(serviceIntent)
            startedService = true

            if (persistEnabled && !persistBooleanLocked(KEY_ENABLED, true)) {
                throw IllegalStateException("Failed to persist MCP enabled state")
            }

            server = candidate
            _uiState.update {
                it.copy(
                    running = true,
                    busy = false,
                    port = port,
                    allowLan = allowLan,
                    lanAddresses = addresses,
                    errorRes = null,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            activeSessionId = 0L
            runCatching { candidate?.stop() }
            server = null
            if (startedService) {
                runCatching { appContext.stopService(Intent(appContext, McpForegroundService::class.java)) }
            }
            runCatching { persistBooleanLocked(KEY_ENABLED, false) }
            val errorRes = if (e is IOException) {
                R.string.mcp_error_port_unavailable
            } else {
                R.string.mcp_error_setup_failed
            }
            _uiState.update {
                it.copy(
                    running = false,
                    busy = false,
                    errorRes = errorRes,
                )
            }
        }
    }

    private fun stopLocked(persistEnabled: Boolean) {
        _uiState.update { it.copy(busy = true, errorRes = null) }
        activeSessionId = 0L
        runCatching { server?.stop() }
        server = null
        runCatching { appContext.stopService(Intent(appContext, McpForegroundService::class.java)) }
        var errorRes: Int? = null
        if (persistEnabled && !persistBooleanLocked(KEY_ENABLED, false)) {
            errorRes = R.string.mcp_error_setup_failed
        }
        _uiState.update {
            it.copy(
                running = false,
                busy = false,
                errorRes = errorRes,
            )
        }
    }

    private fun startForegroundServiceSafely(intent: Intent) {
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (e: SecurityException) {
            throw IllegalStateException("Foreground service rejected", e)
        } catch (e: IllegalStateException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e is ForegroundServiceStartNotAllowedException
            ) {
                throw IllegalStateException("Foreground service not allowed in background", e)
            }
            throw e
        }
    }

    private fun ensureLoadedLocked() {
        if (prefsLoaded) return
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        cachedPrefs = prefs
        cachedPort = prefs.getInt(KEY_PORT, McpServer.DEFAULT_PORT)
            .takeIf { it in McpServer.MIN_PORT..McpServer.MAX_PORT }
            ?: McpServer.DEFAULT_PORT
        cachedAllowLan = prefs.getBoolean(KEY_ALLOW_LAN, false)
        cachedToken = prefs.getString(KEY_TOKEN, null)
            ?.takeIf { it.length >= McpServer.MIN_TOKEN_LENGTH }
        val addresses = if (cachedAllowLan) listPrivateIpv4Addresses() else emptyList()
        prefsLoaded = true
        _uiState.update {
            it.copy(
                port = cachedPort,
                allowLan = cachedAllowLan,
                lanAddresses = addresses,
            )
        }
    }

    private fun requirePrefsLocked(): SharedPreferences {
        ensureLoadedLocked()
        return checkNotNull(cachedPrefs)
    }

    private fun ensureTokenLocked(): String {
        val existing = cachedToken
        if (existing != null && existing.length >= McpServer.MIN_TOKEN_LENGTH) {
            return existing
        }
        val generated = generateToken()
        if (!persistStringLocked(KEY_TOKEN, generated)) {
            throw IllegalStateException("Failed to persist MCP token")
        }
        cachedToken = generated
        return generated
    }

    private fun generateToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun persistBooleanLocked(key: String, value: Boolean): Boolean =
        requirePrefsLocked().edit().putBoolean(key, value).commit()

    private fun persistStringLocked(key: String, value: String): Boolean =
        requirePrefsLocked().edit().putString(key, value).commit()

    private fun recordCall(toolName: String, succeeded: Boolean) {
        val record = McpCallRecord(
            id = recordIdGenerator.incrementAndGet(),
            timeText = LocalTime.now().format(TIME_FORMATTER),
            toolName = toolName,
            succeeded = succeeded,
        )
        _uiState.update { state ->
            state.copy(history = (listOf(record) + state.history).take(MAX_HISTORY_SIZE))
        }
    }

    private suspend fun copySensitiveToClipboard(text: String): Boolean =
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                val manager = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    ?: return@runCatching false
                val clip = ClipData.newPlainText(CLIPBOARD_LABEL, text)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    clip.description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
                manager.setPrimaryClip(clip)
                true
            }.getOrDefault(false)
        }

    private fun listPrivateIpv4Addresses(): List<String> = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
        val result = linkedSetOf<String>()
        while (interfaces.hasMoreElements()) {
            val networkInterface = interfaces.nextElement()
            if (!networkInterface.isUp || networkInterface.isLoopback) continue
            val addresses = networkInterface.inetAddresses
            while (addresses.hasMoreElements()) {
                val address = addresses.nextElement()
                if (address is Inet4Address && isPrivateIpv4(address)) {
                    address.hostAddress?.let(result::add)
                }
            }
        }
        result.sorted()
    }.getOrDefault(emptyList())

    override fun toString(): String = "McpServiceManager(running=${server != null}, port=$cachedPort)"

    companion object {
        private const val PREFS_NAME = "mcp_server"
        private const val KEY_ENABLED = "mcp_enabled"
        private const val KEY_PORT = "mcp_port"
        private const val KEY_ALLOW_LAN = "mcp_allow_lan"
        private const val KEY_TOKEN = "mcp_token"
        private const val CLIPBOARD_LABEL = "c001apk MCP"
        private const val MAX_HISTORY_SIZE = 30

        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        private val prettyJson = Json { prettyPrint = true }
    }
}
