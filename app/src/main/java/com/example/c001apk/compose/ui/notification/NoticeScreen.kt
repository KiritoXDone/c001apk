package com.example.c001apk.compose.ui.notification

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.CommonScreen
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.ffflist.FFFContentViewModel
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun NoticeScreen(
    onBackClick: () -> Unit,
    type: String,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onViewChat: (String, String, String) -> Unit,
) {
    val destination = remember(type) { NoticeType.valueOf(type) }
    val pagerState = if (destination == NoticeType.NOTICES) {
        rememberPagerState { notificationCategories.size }
    } else null
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    var messageDialogTarget by remember(destination) { mutableStateOf<NoticeViewModel?>(null) }
    var deleteNoticeTarget by remember(destination) { mutableStateOf<Pair<NoticeViewModel, String>?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                TopAppBar(
                    windowInsets =
                        WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Top),
                    navigationIcon = {
                        BackButton { onBackClick() }
                    },
                    title = {
                        Text(
                            text = stringResource(destination.titleRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
                if (pagerState != null) {
                    NotificationCategories(pagerState)
                }
            }
        },
    ) { paddingValues ->
        val content: @Composable (NoticeType) -> Unit = { category ->
            val pageViewModel = noticeViewModel(category)
            if (pagerState != null) {
                // 预加载和滑动途中经过的分类仍保留未读，停稳并成功加载后才清除当前分类。
                LaunchedEffect(pageViewModel, pagerState) {
                    snapshotFlow {
                        val state = pageViewModel.loadingState
                        notificationCategories[pagerState.settledPage] == category && !pageViewModel.isRefreshing &&
                            (state is LoadingState.Success || state is LoadingState.Empty)
                    }.collect { isRead ->
                        if (isRead) pageViewModel.clearBadge(category)
                    }
                }
            }
            // 仅在返回前台时刷新当前所在分类，避免根层读取 currentPage 导致切页整页重组。
            androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val activeCategory = pagerState?.let { notificationCategories[it.currentPage] } ?: destination
                if (
                    activeCategory == category &&
                        pageViewModel.loadingState !is LoadingState.Loading
                ) {
                    pageViewModel.refresh()
                }
            }
            val toastText = pageViewModel.toastText
            LaunchedEffect(toastText) {
                toastText?.let {
                    pageViewModel.resetToastText()
                    context.makeToast(it)
                }
            }
            CommonScreen(
                viewModel = pageViewModel,
                isReceivedLikeList = category == NoticeType.LIKE,
                refreshState = null,
                resetRefreshState = {},
                paddingValues =
                    PaddingValues(
                        top = paddingValues.calculateTopPadding(),
                        start = paddingValues.calculateLeftPadding(layoutDirection),
                        bottom = paddingValues.calculateBottomPadding(),
                    ),
                needTopPadding = true,
                onViewUser = onViewUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
                onHandleMessage = { ukey, isTop ->
                    pageViewModel.ukey = ukey
                    pageViewModel.isTop = isTop
                    messageDialogTarget = pageViewModel
                },
                onDeleteNotice = { deleteNoticeTarget = pageViewModel to it },
                onViewChat = { ukey, uid, username ->
                    pageViewModel.resetUnRead(ukey)
                    onViewChat(ukey, uid, username)
                },
            )
        }
        if (pagerState != null) {
            NotificationPager(pagerState, content = content)
        } else {
            content(destination)
        }
    }

    deleteNoticeTarget?.let { (targetViewModel, id) ->
        com.example.c001apk.compose.ui.component.MiuixAlertDialog(
            title = { Text(stringResource(R.string.notice_delete_title)) },
            onDismissRequest = { deleteNoticeTarget = null },
            confirmButton = {
                com.example.c001apk.compose.ui.component.MiuixDialogButton(
                    destructive = true,
                    onClick = {
                        deleteNoticeTarget = null
                        targetViewModel.deleteNotice(id)
                    },
                ) {
                    Text(stringResource(R.string.menu_delete))
                }
            },
            dismissButton = {
                com.example.c001apk.compose.ui.component.MiuixDialogButton(
                    onClick = {
                        deleteNoticeTarget = null
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    messageDialogTarget?.let { targetViewModel ->
        com.example.c001apk.compose.ui.component.MiuixAlertDialog(
            onDismissRequest = { messageDialogTarget = null },
            title = { Text(stringResource(R.string.chat_actions)) },
            text = {
                val close = checkNotNull(com.example.c001apk.compose.ui.component.LocalDialogClose.current)
                Column {
                    top.yukonga.miuix.kmp.basic.BasicComponent(
                        title = stringResource(if (targetViewModel.isTop == 1) R.string.action_unpin else R.string.action_pin),
                        onClick = { close {
                            messageDialogTarget = null
                            targetViewModel.onHandleMessage(FFFContentViewModel.ActionType.TOP)
                        } },
                    )
                    top.yukonga.miuix.kmp.basic.BasicComponent(
                        title = stringResource(R.string.chat_delete),
                        onClick = { close {
                            messageDialogTarget = null
                            targetViewModel.onHandleMessage(FFFContentViewModel.ActionType.DELETE)
                        } },
                    )
                }
            },
            confirmButton = {
                com.example.c001apk.compose.ui.component.MiuixDialogButton(
                    onClick = { messageDialogTarget = null },
                    primary = false,
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun noticeViewModel(type: NoticeType): NoticeViewModel =
    hiltViewModel<NoticeViewModel, NoticeViewModel.ViewModelFactory>(key = type.name) { factory ->
        factory.create(url = type.url)
    }
