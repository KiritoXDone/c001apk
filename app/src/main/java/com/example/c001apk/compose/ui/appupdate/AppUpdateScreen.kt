package com.example.c001apk.compose.ui.appupdate

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.IgnoredAppUpdate
import com.example.c001apk.compose.logic.model.UpdateCheckItem
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.app.AppViewModel
import com.example.c001apk.compose.ui.component.AdaptiveCardColumn
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.cards.AppUpdateCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.theme.cardBg
import com.example.c001apk.compose.util.Utils.getBase64
import com.example.c001apk.compose.util.downloadApk
import com.example.c001apk.compose.util.makeToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button as FilledTonalButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/12 */
@Composable
fun AppUpdateScreen(
    onBackClick: () -> Unit,
    data: List<UpdateCheckItem>?,
    onViewApp: (String) -> Unit,
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val prefs = LocalUserPreferences.current
    val viewModel =
        hiltViewModel<AppViewModel, AppViewModel.ViewModelFactory> { factory ->
            factory.create(EMPTY_STRING)
        }
    val updateState = viewModel.updateState
    var isHeaderMenuExpanded by remember { mutableStateOf(false) }
    var isIgnoredExpanded by rememberSaveable { mutableStateOf(false) }

    val ignoredByPackage = remember(prefs.ignoredAppUpdates) {
        prefs.ignoredAppUpdates.associateBy { it.packageName }
    }
    val allRemoteUpdates = (updateState as? LoadingState.Success)?.response.orEmpty()
    val (availableUpdates, ignoredRemoteUpdates) = remember(allRemoteUpdates, ignoredByPackage) {
        val available = mutableListOf<HomeFeedResponse.Data>()
        val ignored = mutableListOf<Pair<HomeFeedResponse.Data, IgnoredAppUpdate>>()
        allRemoteUpdates.forEach { item ->
            val pkg = item.packageName.orEmpty()
            val rule = ignoredByPackage[pkg]
            val versionKey = IgnoredAppUpdate.remoteVersionKey(item.apkversioncode, item.apkversionname)
            if (rule != null && rule.matches(versionKey)) {
                ignored.add(item to rule)
            } else {
                available.add(item)
            }
        }
        available to ignored
    }
    val permanentIgnoredWithoutUpdate = remember(prefs.ignoredAppUpdates, allRemoteUpdates) {
        val remotePackages = allRemoteUpdates.mapNotNull { it.packageName }.toHashSet()
        prefs.ignoredAppUpdates.filter { it.isPermanent && it.packageName !in remotePackages }
    }
    val permanentAppLabels by produceState<Map<String, String>>(
        initialValue = emptyMap(),
        key1 = permanentIgnoredWithoutUpdate,
    ) {
        value = if (permanentIgnoredWithoutUpdate.isEmpty()) {
            emptyMap()
        } else {
            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                permanentIgnoredWithoutUpdate.associate { entry ->
                    val label = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(entry.packageName, 0)).toString()
                    }.getOrDefault(entry.packageName)
                    entry.packageName to label
                }
            }
        }
    }

    val count = availableUpdates.size
    val ignoredTotalCount = ignoredRemoteUpdates.size + permanentIgnoredWithoutUpdate.size

    fun triggerDownload(
        packageName: String,
        id: String,
        title: String,
        versionName: String,
        versionCode: String,
    ) {
        viewModel.requestDownload(packageName, id, title, versionName, versionCode)
    }

    suspend fun requestUpdateCheck() {
        val items = data ?: return
        val encoded = withContext(Dispatchers.Default) {
            val updateCheckJsonObject = JSONObject()
            items.forEach { updateCheckJsonObject.put(it.key, it.value) }
            updateCheckJsonObject.toString().getBase64(false)
        }
        viewModel.fetchAppsUpdate(encoded)
    }

    LaunchedEffect(Unit) {
        if (viewModel.updateState is LoadingState.Loading) {
            requestUpdateCheck()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    BackButton { onBackClick() }
                },
                title = {
                    val title =
                        if (count == 0) {
                            stringResource(id = R.string.update_title)
                        } else {
                            stringResource(id = R.string.update_title_with_count, count)
                        }
                    Text(text = title)
                },
                actions = {
                    MiuixMoreMenu(
                        expanded = isHeaderMenuExpanded,
                        onExpandedChange = { isHeaderMenuExpanded = it },
                    ) {
                        MiuixMenuItem(
                            text = { Text(stringResource(R.string.settings_auto_open_apk)) },
                            isSelected = prefs.autoOpenDownloadedApk,
                            onClick = {
                                isHeaderMenuExpanded = false
                                viewModel.setAutoOpenDownloadedApk(!prefs.autoOpenDownloadedApk)
                            },
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        AdaptiveCardColumn(
            modifier =
                Modifier.fillMaxSize()
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        start = paddingValues.calculateLeftPadding(layoutDirection),
                    ),
            contentPadding =
                PaddingValues(
                    start = 10.dp,
                    end = 10.dp,
                    top = 10.dp,
                    bottom = 10.dp + paddingValues.calculateBottomPadding(),
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (updateState) {
                LoadingState.Loading,
                is LoadingState.Error -> {
                    item(key = "updateState", contentType = "state", span = StaggeredGridItemSpan.FullLine) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LoadingCard(
                                modifier = Modifier.align(Alignment.Center),
                                state = updateState,
                                onClick =
                                    if (updateState is LoadingState.Loading) null
                                    else { { scope.launch { requestUpdateCheck() } } },
                            )
                        }
                    }
                }

                LoadingState.Empty,
                is LoadingState.Success -> {
                    if (availableUpdates.isEmpty() && ignoredTotalCount == 0) {
                        item(key = "updateEmpty", contentType = "state", span = StaggeredGridItemSpan.FullLine) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                LoadingCard(
                                    modifier = Modifier.align(Alignment.Center),
                                    state = LoadingState.Empty,
                                    onClick = { scope.launch { requestUpdateCheck() } },
                                )
                            }
                        }
                    } else {
                        if (availableUpdates.isEmpty()) {
                            item(
                                key = "allIgnoredEmpty",
                                contentType = "emptyHint",
                                span = StaggeredGridItemSpan.FullLine,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_all_ignored_empty),
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                availableUpdates,
                                key = { _, item -> "available:${item.packageName}:${item.id}" },
                                contentType = { _, _ -> "updateCard" },
                            ) { _, item ->
                                val pkg = item.packageName.orEmpty()
                                val versionKey = IgnoredAppUpdate.remoteVersionKey(
                                    item.apkversioncode,
                                    item.apkversionname,
                                )
                                AppUpdateCard(
                                    data = item,
                                    onViewApp = onViewApp,
                                    onDownloadApk = ::triggerDownload,
                                    onIgnoreOnce =
                                        if (pkg.isNotEmpty() && versionKey.isNotEmpty()) {
                                            { viewModel.ignoreAppUpdateOnce(pkg, versionKey) }
                                        } else null,
                                    onIgnoreForever =
                                        if (pkg.isNotEmpty()) {
                                            { viewModel.ignoreAppUpdatePermanently(pkg) }
                                        } else null,
                                )
                            }
                        }

                        if (ignoredTotalCount > 0) {
                            item(
                                key = "ignoredHeader",
                                contentType = "ignoredHeader",
                                span = StaggeredGridItemSpan.FullLine,
                            ) {
                                val arrowRotation by animateFloatAsState(
                                    targetValue = if (isIgnoredExpanded) 90f else 0f,
                                    label = "ignoredSectionArrow",
                                )
                                Row(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .squircleSurface(cardBg(), 16.dp)
                                            .clickable(role = Role.Button) {
                                                isIgnoredExpanded = !isIgnoredExpanded
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_ignored_section, ignoredTotalCount),
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    Icon(
                                        imageVector = MiuixIconVectors.chevronForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp).rotate(arrowRotation),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }

                            if (isIgnoredExpanded) {
                                itemsIndexed(
                                    ignoredRemoteUpdates,
                                    key = { _, (item, _) -> "ignored:${item.packageName}:${item.id}" },
                                    contentType = { _, _ -> "ignoredUpdateCard" },
                                ) { _, (item, rule) ->
                                    val pkg = item.packageName.orEmpty()
                                    AppUpdateCard(
                                        data = item,
                                        onViewApp = onViewApp,
                                        onDownloadApk = ::triggerDownload,
                                        ignoredRule = rule,
                                        onIgnoreForever =
                                            if (!rule.isPermanent && pkg.isNotEmpty()) {
                                                { viewModel.ignoreAppUpdatePermanently(pkg) }
                                            } else null,
                                        onRestore = { viewModel.restoreIgnoredAppUpdate(pkg) },
                                    )
                                }

                                items(
                                    items = permanentIgnoredWithoutUpdate,
                                    key = { "ignoredPermanent:${it.packageName}" },
                                    contentType = { "ignoredPermanentCard" },
                                ) { entry ->
                                    val label = permanentAppLabels[entry.packageName] ?: entry.packageName
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .squircleSurface(cardBg(), 16.dp)
                                                .clickable { onViewApp(entry.packageName) }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text =
                                                    "${entry.packageName} · ${stringResource(R.string.update_ignored_forever_tag)}",
                                                style = MiuixTheme.textStyles.body1,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { viewModel.restoreIgnoredAppUpdate(entry.packageName) },
                                        ) {
                                            Text(text = stringResource(R.string.update_restore))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val autoOpenDownloadedApk by rememberUpdatedState(prefs.autoOpenDownloadedApk)
    LaunchedEffect(viewModel) {
        viewModel.downloadRequests.collect { download ->
            context.downloadApk(download.url, download.fileName, autoOpenDownloadedApk)
        }
    }

    LaunchedEffect(viewModel.toastText) {
        viewModel.toastText?.let {
            context.makeToast(it)
            viewModel.resetToastText()
        }
    }
}
