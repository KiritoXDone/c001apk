package com.example.c001apk.compose.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.logic.update.AppUpdates
import com.example.c001apk.compose.logic.update.UpdateInstaller
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.core.graphics.Insets
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import com.example.c001apk.compose.logic.mcp.McpServiceManager
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.providable.LocalUserRemarks
import com.example.c001apk.compose.logic.repository.UserPreferencesRepository
import com.example.c001apk.compose.logic.repository.forAccount
import com.example.c001apk.compose.ui.component.MiuixRootPopupHost
import com.example.c001apk.compose.ui.component.currentWindowWidthSizeClass
import com.example.c001apk.compose.ui.search.SearchViewModel
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import com.example.c001apk.compose.util.CoolapkLink
import com.example.c001apk.compose.util.CookieUtil.apiVersion
import com.example.c001apk.compose.util.CookieUtil.contentScale
import com.example.c001apk.compose.util.CookieUtil.customHaptics
import com.example.c001apk.compose.util.CookieUtil.fontScale
import com.example.c001apk.compose.util.CookieUtil.hapticFeedback
import com.example.c001apk.compose.util.CookieUtil.hapticStrength
import com.example.c001apk.compose.util.CookieUtil.imageFilter
import com.example.c001apk.compose.util.CookieUtil.disableHdr
import com.example.c001apk.compose.util.CookieUtil.imageQuality
import com.example.c001apk.compose.util.CookieUtil.isDarkMode
import com.example.c001apk.compose.util.CookieUtil.materialYou
import com.example.c001apk.compose.util.CookieUtil.openInBrowser
import com.example.c001apk.compose.util.CookieUtil.paletteStyle
import com.example.c001apk.compose.util.CookieUtil.pureBlack
import com.example.c001apk.compose.util.CookieUtil.recordHistory
import com.example.c001apk.compose.util.CookieUtil.reverseHapticEffects
import com.example.c001apk.compose.util.CookieUtil.sdkInt
import com.example.c001apk.compose.util.CookieUtil.seedColor
import com.example.c001apk.compose.util.CookieUtil.showEmoji
import com.example.c001apk.compose.util.CookieUtil.showSquare
import com.example.c001apk.compose.util.CookieUtil.szlmId
import com.example.c001apk.compose.util.CookieUtil.themeType
import com.example.c001apk.compose.util.CookieUtil.useSolarIcons
import com.example.c001apk.compose.util.CookieUtil.userAgent
import com.example.c001apk.compose.util.CookieUtil.versionCode
import com.example.c001apk.compose.util.CookieUtil.versionName
import com.example.c001apk.compose.util.CookieUtil.xAppDevice
import com.example.c001apk.compose.util.makeToast
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.parcelize.Parcelize
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Parcelize
private sealed class LaunchRequest : Parcelable {
    data class Link(val url: String) : LaunchRequest()
    data object ApkDownloads : LaunchRequest()
}

/** Created by bggRGjQaUbCoE on 2024/5/29 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository
    @Inject lateinit var mcpServiceManager: McpServiceManager
    @Inject lateinit var updates: AppUpdates
    @Inject lateinit var updateInstaller: UpdateInstaller
    private lateinit var navigator: AppNavigator
    private val viewModel by viewModels<MainViewModel>()
    private val searchViewModel by viewModels<SearchViewModel>()
    private var stableStatusBarInset: Int? = null
    private val pendingRequests = mutableStateListOf<LaunchRequest>()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        enqueueIntent(intent)
    }

    private fun enqueueIntent(intent: Intent) {
        val request =
            when (intent.action) {
                UpdateInstaller.SHOW_UPDATE, UpdateInstaller.INSTALL_UPDATE -> {
                    val install = intent.action == UpdateInstaller.INSTALL_UPDATE
                    intent.action = null
                    lifecycleScope.launch {
                        updateInstaller.refresh()
                        lifecycle.withResumed {
                            if (install) updateInstaller.display() else updates.showDownload()
                        }
                    }
                    return
                }
                ACTION_OPEN_APK_DOWNLOADS -> LaunchRequest.ApkDownloads
                Intent.ACTION_VIEW -> intent.dataString?.let(LaunchRequest::Link)
                Intent.ACTION_SEND -> CoolapkLink.fromSharedText(
                    intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty(),
                )?.let(LaunchRequest::Link)
                else -> null
            } ?: return
        if (pendingRequests.lastOrNull() != request && pendingRequests.size < 16) pendingRequests.add(request)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putParcelableArrayList("pending_requests", ArrayList(pendingRequests))
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        mcpServiceManager.onAppForegrounded()
    }

    override fun onStop() {
        mcpServiceManager.onAppBackgrounded()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            enqueueIntent(intent)
        } else {
            pendingRequests.addAll(
                BundleCompat.getParcelableArrayList(
                    savedInstanceState,
                    "pending_requests",
                    LaunchRequest::class.java,
                ).orEmpty(),
            )
        }
        enableEdgeToEdge()
        setupStableStatusBarInsets()

        // 缓存清理和账号恢复完成后再显示页面，网络注册不阻塞启动。
        val contentView = findViewById<View>(android.R.id.content)
        contentView.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (viewModel.startup.preparingAccount) return false
                    contentView.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )

        val initialPreferences = runBlocking {
            userPreferencesRepository.data.first()
        }

        setContent {
            navigator = rememberAppNavigator()

            val preferences by
                userPreferencesRepository.data.collectAsStateWithLifecycle(
                    initialValue = initialPreferences,
                    lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current,
                )

            val currentId by rememberUpdatedState(preferences.szlmId)
            LaunchedEffect(viewModel) {
                lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                    viewModel.startup.identityFailures.collect {
                        if (currentId.isBlank()) {
                            makeToast(getString(R.string.error_device_id))
                        }
                    }
                }
            }

            LaunchedEffect(
                preferences.accountRevision,
                preferences.checkCount,
                preferences.checkCountPeriod,
            ) {
                if (preferences.checkCount && preferences.isLogin) {
                    lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                        while (isActive) {
                            viewModel.refreshNotificationCounts()
                            delay(preferences.checkCountPeriod.coerceIn(1, 60) * 60_000L)
                        }
                    }
                }
            }
            val lastSyncedPreferences =
                androidx.compose.runtime.remember {
                    arrayOfNulls<com.example.c001apk.compose.logic.datastore.UserPreferencesCompat>(1)
                }
            if (lastSyncedPreferences[0] !== preferences) {
                lastSyncedPreferences[0] = preferences
                com.example.c001apk.compose.util.CookieUtil.publishAccount(preferences)
                szlmId = preferences.szlmId
                xAppDevice = preferences.xAppDevice
                userAgent = preferences.userAgent
                sdkInt = preferences.sdkInt
                versionName = preferences.versionName
                versionCode = preferences.versionCode
                apiVersion = preferences.apiVersion
                imageQuality = preferences.imageQuality
                disableHdr = preferences.disableHdr
                showEmoji = preferences.showEmoji
                showSquare = preferences.showSquare
                openInBrowser = preferences.openInBrowser
                imageFilter = preferences.imageFilter
                recordHistory = preferences.recordHistory
                materialYou = preferences.materialYou
                isDarkMode = preferences.isDarkMode()
                themeType = preferences.themeType
                paletteStyle = preferences.paletteStyle
                useSolarIcons = preferences.useSolarIcons
                seedColor = preferences.seedColor
                pureBlack = preferences.pureBlack
                fontScale = preferences.fontScale
                contentScale = preferences.contentScale
                hapticFeedback = preferences.hapticFeedback
                hapticStrength = preferences.hapticStrength
                customHaptics = preferences.customHaptics
                reverseHapticEffects = preferences.reverseHapticEffects
            }
            val remarks by viewModel.userRemarks.collectAsStateWithLifecycle()
            val names = remarks.forAccount(preferences)?.names.orEmpty()
            CompositionLocalProvider(
                LocalUserPreferences provides preferences,
                LocalUserRemarks provides names,
            ) {
                C001apkComposeTheme(
                    darkTheme = preferences.isDarkMode(),
                    themeType = preferences.themeType,
                    seedColor = preferences.seedColor,
                    materialYou = preferences.materialYou,
                    pureBlack = preferences.pureBlack,
                    paletteStyle = preferences.paletteStyle,
                    fontScale = preferences.fontScale,
                    contentScale = preferences.contentScale,
                ) {
                    MiuixRootPopupHost {
                        Surface(
                            modifier =
                                Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background),
                        ) {
                            if (!viewModel.startup.preparingAccount) {
                                com.example.c001apk.compose.ui.update.AppUpdateHost()
                                MainNavigation(
                                    navigator = navigator,
                                    badge = viewModel.badge,
                                    onBadgeChanged = viewModel::updateBadge,
                                    widthSizeClass = currentWindowWidthSizeClass(),
                                )
                            }
                        }
                    }
                }
            }

            LaunchedEffect(navigator, viewModel.startup.preparingAccount, pendingRequests.size) {
                if (!viewModel.startup.preparingAccount) {
                    androidx.compose.runtime.withFrameNanos {}
                    while (pendingRequests.isNotEmpty()) {
                        when (val request = pendingRequests.first()) {
                            LaunchRequest.ApkDownloads -> navigator.navigate(AppDestination.ApkDownloads)
                            is LaunchRequest.Link -> navigator.onOpenLink(
                                context = this@MainActivity,
                                url = request.url,
                                onSearch = searchViewModel::saveHistory,
                            )
                        }
                        pendingRequests.removeAt(0)
                        androidx.compose.runtime.withFrameNanos {}
                    }
                }
            }
        }
    }

    private fun setupStableStatusBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets ->
            val currentTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            val stableTop =
                stableStatusBarInset ?: currentTop.takeIf { it > 0 } ?: fallbackStatusBarHeight()
            if (stableStatusBarInset == null && stableTop > 0) {
                stableStatusBarInset = stableTop
            }
            if (stableTop == 0) {
                return@setOnApplyWindowInsetsListener insets
            }
            WindowInsetsCompat.Builder(insets)
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, stableTop, 0, 0))
                .build()
        }
    }

    private fun fallbackStatusBarHeight(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else 0
    }
}
