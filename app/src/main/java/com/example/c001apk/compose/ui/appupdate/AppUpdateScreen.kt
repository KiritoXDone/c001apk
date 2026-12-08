package com.example.c001apk.compose.ui.appupdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.UpdateCheckItem
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.app.AppViewModel
import com.example.c001apk.compose.ui.component.AdaptiveCardColumn
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.cards.AppUpdateCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.util.Utils.getBase64
import com.example.c001apk.compose.util.downloadApk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Text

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
    val viewModel =
        hiltViewModel<AppViewModel, AppViewModel.ViewModelFactory> { factory ->
            factory.create(EMPTY_STRING)
        }
    val updateState = viewModel.updateState
    val count = (updateState as? LoadingState.Success)?.response?.size ?: 0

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
                LoadingState.Empty,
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

                is LoadingState.Success -> {
                    itemsIndexed(
                        updateState.response,
                        key = { _, item -> item.packageName + item.id },
                        contentType = { _, _ -> "updateCard" },
                    ) { _, item ->
                        AppUpdateCard(
                            data = item,
                            onViewApp = onViewApp,
                            onDownloadApk = { packageName, id, title, versionName, versionCode ->
                                viewModel.packageName = packageName
                                viewModel.id = id
                                viewModel.title = title
                                viewModel.versionName = versionName
                                viewModel.versionCode = versionCode
                                viewModel.onGetDownloadLink()
                            },
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(viewModel.downloadApk) {
        if (viewModel.downloadApk) {
            val url = viewModel.downloadUrl
            val fileName = "${viewModel.title}-${viewModel.versionName}-${viewModel.versionCode}.apk"
            viewModel.reset()
            context.downloadApk(url, fileName)
        }
    }
}
