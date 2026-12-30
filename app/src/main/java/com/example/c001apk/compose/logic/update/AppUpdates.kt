package com.example.c001apk.compose.logic.update

import android.content.Context
import android.os.Build
import com.example.c001apk.compose.BuildConfig
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.util.readAtMost
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*

@Singleton
class AppUpdates @Inject constructor(
    @ApplicationContext context: Context,
    private val downloads: UpdateDownload,
) {
    internal val download = downloads.state

    data class Preferences(val automatic: Boolean, val includeBeta: Boolean = false)

    data class State(
        val checking: Boolean = false,
        val starting: Boolean = false,
        val release: ReleaseInfo? = null,
        val message: String? = null,
        val available: ReleaseInfo? = null,
        val manual: Boolean = false,
    )

    private val storage = context.getSharedPreferences("miuix_app_updates", Context.MODE_PRIVATE)
    private val repository = BuildConfig.UPDATE_REPOSITORY
    private val _preferences =
        MutableStateFlow(
            Preferences(
                automatic = storage.getBoolean("automatic", true),
                includeBeta = storage.getBoolean("includeBeta", false),
            ),
        )
    val preferences = _preferences.asStateFlow()
    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }
    private var coldChecked = false
    private var job: Job? = null
    private var manualRequested = false

    fun setAutomatic(value: Boolean) {
        storage.edit().putBoolean("automatic", value).apply()
        _preferences.value = _preferences.value.copy(automatic = value)
        if (!value && !manualRequested) {
            job?.cancel()
            _state.value = State()
        }
    }

    fun setIncludeBeta(value: Boolean) {
        if (preferences.value.includeBeta == value) return
        storage.edit().putBoolean("includeBeta", value).apply()
        _preferences.value = _preferences.value.copy(includeBeta = value)
        if (job?.isActive == true) {
            job?.cancel()
            check(manual = manualRequested)
        } else {
            _state.value = State(starting = state.value.starting)
        }
    }

    fun coldStart() {
        if (coldChecked) return
        coldChecked = true
        if (preferences.value.automatic && !state.value.manual) check(manual = false)
    }

    fun check(manual: Boolean = true) {
        if (state.value.starting) return
        if (download.value.busy) {
            if (manual) showDownload()
            return
        }
        if (job?.isActive == true) {
            manualRequested = manualRequested || manual
            return
        }
        manualRequested = manual
        _state.value = State(checking = true, manual = manual)
        job = scope.launch {
            try {
                downloads.refresh(clearFailure = manualRequested)
                if (download.value.busy) {
                    _state.value = State(release = download.value.release.takeIf { manualRequested }, manual = manualRequested)
                    return@launch
                }
                val release = latestRelease(preferences.value.includeBeta)
                val current =
                    AppVersion.parse(BuildConfig.APP_VERSION) ?: error("Invalid local version")
                val skipped = storage.getString("skipped", "") == "$repository:${release.version}"
                _state.value =
                    if (release.version > current) {
                        val ready = download.value.let { it.ready && it.matches(release) }
                        val show = manualRequested || (!skipped && !ready)
                        State(release = release.takeIf { show }, manual = manualRequested, available = release)
                    } else {
                        State(
                            message = if (manualRequested) AppLanguage.getString(R.string.update_latest) else null,
                            manual = manualRequested,
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value =
                    State(
                        message =
                            if (manualRequested)
                                when (e) {
                                    is ReleaseFailure -> e.message
                                    is IOException -> AppLanguage.getString(R.string.update_network_error)
                                    else -> AppLanguage.getString(R.string.update_format_error)
                                }
                            else null,
                        manual = manualRequested,
                    )
            }
        }
    }

    fun showDownload() {
        job?.cancel()
        _state.value = state.value.copy(manual = true, checking = false)
        scope.launch {
            downloads.refresh()
            val current = download.value
            _state.value = State(release = current.release, manual = true, available = state.value.available)
        }
    }

    fun dismiss(skip: Boolean = false) {
        val release = state.value.release
        if (skip && release != null) {
            storage.edit().putString("skipped", "$repository:${release.version}").apply()
            scope.launch { downloads.setInstallRequest(release, false) }
        }
        _state.value = State(available = state.value.available, starting = state.value.starting)
    }

    fun startDownload(release: ReleaseInfo): Boolean {
        val current = download.value
        if (state.value.starting || current.busy || release.asset == null || current.ready && current.matches(release)) return false
        _state.value = state.value.copy(starting = true)
        if (storage.getString("skipped", null) == "$repository:${release.version}") storage.edit().remove("skipped").apply()
        scope.launch {
            try {
                downloads.start(release, current.release.takeIf { current.ready })
            } finally {
                _state.value = state.value.copy(starting = false)
            }
        }
        return true
    }

    fun cancelDownload(id: Long) {
        scope.launch { downloads.cancel(id) }
    }

    fun install(release: ReleaseInfo) {
        dismiss()
        scope.launch { downloads.setInstallRequest(release, true) }
    }

    fun shouldAskForNotifications(): Boolean {
        if (storage.getBoolean("askedForNotifications", false)) return false
        storage.edit().putBoolean("askedForNotifications", true).apply()
        return true
    }

    private class ReleaseFailure(message: String) : IOException(message)

    private data class ReleasePage(val json: String, val hasNextPage: Boolean)

    private suspend fun latestRelease(includeBeta: Boolean): ReleaseInfo = withContext(Dispatchers.Default) {
        val abis = Build.SUPPORTED_ABIS.toList()
        if (!includeBeta) {
            return@withContext ReleaseInfo.parse(fetch("/latest").json, repository, abis)
        }
        var latest: ReleaseInfo? = null
        var pageNumber = 1
        do {
            val page = fetch("?per_page=30&page=$pageNumber")
            val candidate = ReleaseInfo.latestOnPage(page.json, repository, abis)
            if (candidate != null && (latest == null || candidate.version > latest.version)) {
                latest = candidate
            }
            pageNumber++
        } while (page.hasNextPage)
        latest ?: throw ReleaseFailure(AppLanguage.getString(R.string.update_no_release))
    }

    private suspend fun fetch(path: String): ReleasePage =
        suspendCancellableCoroutine { continuation ->
            val call =
                client.newCall(
                    Request.Builder()
                        .url("https://api.github.com/repos/$repository/releases$path")
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2026-03-10")
                        .header("User-Agent", "c001apk/${BuildConfig.APP_VERSION}")
                        .build(),
                )
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) continuation.resumeWithException(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val result = runCatching {
                            response.use {
                                if (!it.isSuccessful)
                                    throw ReleaseFailure(
                                        when (it.code) {
                                            404 -> AppLanguage.getString(R.string.update_no_release)
                                            403,
                                            429 -> AppLanguage.getString(R.string.update_rate_limited)
                                            else -> AppLanguage.getString(R.string.update_service_unavailable, it.code)
                                        },
                                    )
                                val bytes =
                                    it.body?.byteStream()?.readAtMost(1024 * 1024 + 1)
                                        ?: error("Empty release")
                                require(bytes.size <= 1024 * 1024)
                                ReleasePage(
                                    json = bytes.toString(Charsets.UTF_8),
                                    hasNextPage = it.headers("Link").any { header -> header.contains("rel=\"next\"") },
                                )
                            }
                        }
                        if (continuation.isActive)
                            result.fold(continuation::resume, continuation::resumeWithException)
                    }
                },
            )
        }
}
