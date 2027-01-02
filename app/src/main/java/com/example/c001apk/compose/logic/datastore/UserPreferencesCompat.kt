package com.example.c001apk.compose.logic.datastore

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.example.c001apk.compose.FollowType
import com.example.c001apk.compose.ThemeMode
import com.example.c001apk.compose.ThemeType
import com.example.c001apk.compose.UserPreferences
import com.example.c001apk.compose.constant.Constants.API_VERSION
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.constant.Constants.VERSION_CODE
import com.example.c001apk.compose.constant.Constants.VERSION_NAME
import com.example.c001apk.compose.logic.accounts.SavedAccount
import com.example.c001apk.compose.logic.follow.LocalFollowTarget
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.model.HapticStrength
import com.example.c001apk.compose.logic.model.IgnoredAppUpdate
import com.example.c001apk.compose.logic.model.MainNavigationOrder
import com.example.c001apk.compose.logic.model.TopBarStyle

data class UserPreferencesCompat(
    val themeMode: ThemeMode,
    val materialYou: Boolean,
    val pureBlack: Boolean,
    val fontScale: Float,
    val contentScale: Float,
    val szlmId: String,
    val imageQuality: Int,
    val imageFilter: Boolean,
    val openInBrowser: Boolean,
    val showSquare: Boolean,
    val recordHistory: Boolean,
    val showEmoji: Boolean,
    val checkUpdate: Boolean,
    val checkCount: Boolean,
    val versionName: String,
    val apiVersion: String,
    val versionCode: String,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val buildNumber: String,
    val sdkInt: String,
    val androidVersion: String,
    val userAgent: String,
    val xAppDevice: String,
    val xAppToken: String,
    val isLogin: Boolean,
    val userAvatar: String,
    val username: String,
    val level: String,
    val experience: String,
    val nextLevelExperience: String,
    val uid: String,
    val token: String,
    val followType: FollowType,
    val recentIds: String,
    val checkCountPeriod: Int,
    val installTime: String,
    val themeType: ThemeType,
    val seedColor: String,
    val paletteStyle: Int,
    val hapticFeedback: Boolean,
    val hapticStrength: HapticStrength,
    val customHaptics: Boolean,
    val reverseHapticEffects: Boolean,
    val accountsVersion: Int = 0,
    val savedAccounts: List<SavedAccount> = emptyList(),
    val accountRevision: Long = 0,
    val localFollows: List<com.example.c001apk.compose.logic.follow.LocalFollowUser> = emptyList(),
    val quietFollow: Boolean = false,
    val followSelection: Int = FollowType.ALL_VALUE,
    val defaultSearchOrder: String = "COMPREHENSIVE",
    val readingMode: Int = 0,
    val floatingNavigationBar: Boolean = false,
    val topBarStyle: TopBarStyle = TopBarStyle.OS4,
    val bottomBarStyle: BottomBarStyle? = null,
    val blurBars: Boolean = false,
    val pinCategoryTabsOnly: Boolean = true,
    val hideTradeLinkHint: Boolean = false,
    val showHomeCarousel: Boolean = true,
    val showHomeChannels: Boolean = true,
    val contentFilterJson: String = "",
    val hideHomePublishButton: Boolean = false,
    val deviceIdentityRevision: Long = 0,
    val digitalUnionRefreshPending: Boolean = false,
    val protocolVersionCustomized: Boolean = false,
    val predictiveBack: Boolean = true,
    val mainNavigationOrder: List<Int> = MainNavigationOrder.default,
    val autoClearImageCache: Boolean = false,
    val enableAiSummary: Boolean = true,
    val useOfficialAiAssistant: Boolean = true,
    val localFollowTargets: List<LocalFollowTarget> = emptyList(),
    val useLargeFeedDetailImages: Boolean = false,
    val ignoredAppUpdates: List<IgnoredAppUpdate> = emptyList(),
    val autoOpenDownloadedApk: Boolean = false,
    val disableHdr: Boolean = false,
    val foldCoinReplies: Boolean = false,
    val foldLongFeeds: Boolean = false,
    val autoLoadHomeFeed: Boolean = true,
    val topicSortType: String = "",
    val useFloatingFeedReplyButton: Boolean = false,
    val useSolarIcons: Boolean = false,
) {
    val hasLocalFollows: Boolean get() = localFollows.isNotEmpty() || localFollowTargets.isNotEmpty()

    constructor(
        original: UserPreferences,
    ) : this(
        themeMode = original.themeMode,
        materialYou = original.materialYou,
        pureBlack = original.pureBlack,
        fontScale = original.fontScale,
        contentScale = original.contentScale,
        szlmId = original.szlmId,
        imageQuality = original.imageQuality,
        imageFilter = original.imageFilter,
        openInBrowser = original.openInBrowser,
        showSquare = original.showSquare,
        recordHistory = original.recordHistory,
        showEmoji = original.showEmoji,
        checkUpdate = original.checkUpdate,
        checkCount = original.checkCount,
        versionName = original.versionName,
        apiVersion = original.apiVersion,
        versionCode = original.versionCode,
        manufacturer = original.manufacturer,
        brand = original.brand,
        model = original.model,
        buildNumber = original.buildNumber,
        sdkInt = original.sdkInt,
        androidVersion = original.androidVersion,
        userAgent = original.userAgent,
        xAppDevice = original.xAppDevice,
        xAppToken = original.xAppToken,
        isLogin = original.isLogin,
        userAvatar = original.userAvatar,
        username = original.username,
        level = original.level,
        experience = original.experience,
        nextLevelExperience = original.nextLevelExperience,
        uid = original.uid,
        token = original.token,
        followType = original.followType,
        recentIds = original.recentIds,
        checkCountPeriod = original.checkCountPeriod,
        installTime = original.installTime,
        themeType = original.themeType,
        seedColor = original.seedColor,
        paletteStyle = original.paletteStyle,
        hapticFeedback = !original.disableHapticFeedback,
        hapticStrength = HapticStrength.fromProtoValue(original.hapticStrength),
        customHaptics = original.customHaptics,
        reverseHapticEffects = original.reverseHapticEffects,
        accountsVersion = original.accountsVersion,
        savedAccounts = original.savedAccountsList.map(SavedAccount::fromProto),
        accountRevision = original.accountRevision,
        localFollows =
            original.localFollowsList.map {
                com.example.c001apk.compose.logic.follow.LocalFollowUser(it.uid, it.name, it.avatar)
            },
        localFollowTargets = original.localFollowTargetsList.map(LocalFollowTarget::fromProto),
        quietFollow = original.quietFollow,
        defaultSearchOrder = original.defaultSearchOrder.ifEmpty { "COMPREHENSIVE" },
        readingMode = original.readingMode.coerceIn(0, 2),
        floatingNavigationBar = original.floatingNavigationBar,
        topBarStyle = TopBarStyle.fromStoredId(original.topBarStyle),
        bottomBarStyle = BottomBarStyle.fromStoredId(original.bottomBarStyle),
        blurBars = original.blurBars,
        pinCategoryTabsOnly = !original.keepTabHeadersVisible,
        hideTradeLinkHint = original.hideTradeLinkHint,
        showHomeCarousel = !original.hideHomeCarousel,
        showHomeChannels = !original.hideHomeChannels,
        contentFilterJson = original.contentFilterJson,
        hideHomePublishButton = original.hideHomePublishButton,
        deviceIdentityRevision = original.deviceIdentityRevision,
        digitalUnionRefreshPending = original.digitalUnionRefreshPending,
        protocolVersionCustomized = original.protocolVersionCustomized,
        predictiveBack = !original.disablePredictiveBack,
        mainNavigationOrder = MainNavigationOrder.normalize(original.mainNavigationOrderList),
        autoClearImageCache = original.autoClearImageCache,
        enableAiSummary = !original.disableAiSummary,
        useOfficialAiAssistant = !original.disableOfficialAiAssistant,
        useLargeFeedDetailImages = original.useLargeFeedDetailImages,
        ignoredAppUpdates =
            IgnoredAppUpdate.normalize(original.ignoredAppUpdatesList.map(IgnoredAppUpdate::fromProto)),
        autoOpenDownloadedApk = original.autoOpenDownloadedApk,
        disableHdr = original.disableHdr,
        foldCoinReplies = original.foldCoinReplies,
        foldLongFeeds = original.foldLongFeeds,
        autoLoadHomeFeed = !original.disableAutoLoadHomeFeed,
        topicSortType = original.topicSortType,
        useFloatingFeedReplyButton = original.useFloatingFeedReplyButton,
        useSolarIcons = original.useSolarIcons,
        followSelection =
            if (original.followSelectionConfigured) original.followSelection.coerceIn(0, 5)
            else original.followTypeValue.takeIf { it in FollowType.ALL_VALUE..FollowType.APP_VALUE } ?: FollowType.ALL_VALUE,
    )

    val effectiveBottomBarStyle: BottomBarStyle
        get() = bottomBarStyle ?: if (floatingNavigationBar) BottomBarStyle.Floating else BottomBarStyle.OS4

    override fun toString() = "UserPreferencesCompat(credentials=redacted)"

    @Composable
    fun isDarkMode() =
        when (themeMode) {
            ThemeMode.ALWAYS_OFF -> false
            ThemeMode.ALWAYS_ON -> true
            else -> isSystemInDarkTheme()
        }

    fun toProto(): UserPreferences =
        UserPreferences.newBuilder()
            .setThemeMode(themeMode)
            .setMaterialYou(materialYou)
            .setPureBlack(pureBlack)
            .setFontScale(fontScale)
            .setContentScale(contentScale)
            .setSzlmId(szlmId)
            .setImageQuality(imageQuality)
            .setImageFilter(imageFilter)
            .setOpenInBrowser(openInBrowser)
            .setShowSquare(showSquare)
            .setRecordHistory(recordHistory)
            .setShowEmoji(showEmoji)
            .setCheckUpdate(checkUpdate)
            .setCheckCount(checkCount)
            .setVersionName(versionName)
            .setApiVersion(apiVersion)
            .setVersionCode(versionCode)
            .setManufacturer(manufacturer)
            .setBrand(brand)
            .setModel(model)
            .setBuildNumber(buildNumber)
            .setSdkInt(sdkInt)
            .setAndroidVersion(androidVersion)
            .setUserAgent(userAgent)
            .setXAppDevice(xAppDevice)
            .setXAppToken(xAppToken)
            .setIsLogin(isLogin)
            .setUserAvatar(userAvatar)
            .setUsername(username)
            .setLevel(level)
            .setExperience(experience)
            .setNextLevelExperience(nextLevelExperience)
            .setUid(uid)
            .setToken(token)
            .setFollowType(followType)
            .setRecentIds(recentIds)
            .setCheckCountPeriod(checkCountPeriod)
            .setInstallTime(installTime)
            .setThemeType(themeType)
            .setSeedColor(seedColor)
            .setPaletteStyle(paletteStyle)
            .setDisableHapticFeedback(!hapticFeedback)
            .setHapticStrength(hapticStrength.protoValue)
            .setCustomHaptics(customHaptics)
            .setReverseHapticEffects(reverseHapticEffects)
            .setAccountsVersion(accountsVersion)
            .addAllSavedAccounts(savedAccounts.map(SavedAccount::toProto))
            .setAccountRevision(accountRevision)
            .addAllLocalFollows(
                localFollows.map {
                    com.example.c001apk.compose.LocalFollowRecord.newBuilder()
                        .setUid(it.uid)
                        .setName(it.name)
                        .setAvatar(it.avatar)
                        .build()
                },
            )
            .setQuietFollow(quietFollow)
            .addAllLocalFollowTargets(localFollowTargets.map(LocalFollowTarget::toProto))
            .setFollowSelection(followSelection)
            .setFollowSelectionConfigured(true)
            .setDefaultSearchOrder(defaultSearchOrder)
            .setReadingMode(readingMode)
            .setFloatingNavigationBar(floatingNavigationBar)
            .setTopBarStyle(topBarStyle.storedId)
            .setBottomBarStyle(bottomBarStyle?.storedId.orEmpty())
            .setBlurBars(blurBars)
            .setKeepTabHeadersVisible(!pinCategoryTabsOnly)
            .setHideTradeLinkHint(hideTradeLinkHint)
            .setHideHomeCarousel(!showHomeCarousel)
            .setHideHomeChannels(!showHomeChannels)
            .setContentFilterJson(contentFilterJson)
            .setHideHomePublishButton(hideHomePublishButton)
            .setDeviceIdentityRevision(deviceIdentityRevision)
            .setDigitalUnionRefreshPending(digitalUnionRefreshPending)
            .setProtocolVersionCustomized(protocolVersionCustomized)
            .setDisablePredictiveBack(!predictiveBack)
            .addAllMainNavigationOrder(MainNavigationOrder.normalize(mainNavigationOrder))
            .setAutoClearImageCache(autoClearImageCache)
            .setDisableAiSummary(!enableAiSummary)
            .setDisableOfficialAiAssistant(!useOfficialAiAssistant)
            .setUseLargeFeedDetailImages(useLargeFeedDetailImages)
            .addAllIgnoredAppUpdates(
                IgnoredAppUpdate.normalize(ignoredAppUpdates).map(IgnoredAppUpdate::toProto),
            )
            .setAutoOpenDownloadedApk(autoOpenDownloadedApk)
            .setDisableHdr(disableHdr)
            .setFoldCoinReplies(foldCoinReplies)
            .setFoldLongFeeds(foldLongFeeds)
            .setDisableAutoLoadHomeFeed(!autoLoadHomeFeed)
            .setTopicSortType(topicSortType)
            .setUseFloatingFeedReplyButton(useFloatingFeedReplyButton)
            .setUseSolarIcons(useSolarIcons)
            .build()

    companion object {
        fun default() =
            UserPreferencesCompat(
                themeMode = ThemeMode.FOLLOW_SYSTEM,
                materialYou = false,
                pureBlack = false,
                fontScale = 1.00f,
                contentScale = 1.00f,
                szlmId = EMPTY_STRING,
                imageQuality = 0,
                imageFilter = true,
                openInBrowser = false,
                showSquare = true,
                recordHistory = true,
                showEmoji = true,
                checkUpdate = true,
                checkCount = true,
                versionName = VERSION_NAME,
                apiVersion = API_VERSION,
                versionCode = VERSION_CODE,
                manufacturer = EMPTY_STRING,
                brand = EMPTY_STRING,
                model = EMPTY_STRING,
                buildNumber = EMPTY_STRING,
                sdkInt = EMPTY_STRING,
                androidVersion = EMPTY_STRING,
                userAgent = EMPTY_STRING,
                xAppDevice = EMPTY_STRING,
                xAppToken = EMPTY_STRING,
                isLogin = false,
                userAvatar = EMPTY_STRING,
                username = EMPTY_STRING,
                level = EMPTY_STRING,
                experience = EMPTY_STRING,
                nextLevelExperience = EMPTY_STRING,
                uid = EMPTY_STRING,
                token = EMPTY_STRING,
                followType = FollowType.ALL,
                recentIds = EMPTY_STRING,
                checkCountPeriod = 5,
                installTime = EMPTY_STRING,
                themeType = ThemeType.Default,
                seedColor = EMPTY_STRING,
                paletteStyle = 0,
                hapticFeedback = true,
                hapticStrength = HapticStrength.Medium,
                customHaptics = false,
                reverseHapticEffects = false,
            )
    }
}
