package com.example.c001apk.compose.ui.feed.reply

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserRemarks
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.MiuixSearchCircleButton
import com.example.c001apk.compose.ui.component.MiuixSearchTextField
import com.example.c001apk.compose.ui.component.MiuixSearchTopBar
import com.example.c001apk.compose.ui.search.SearchContentScreen
import com.example.c001apk.compose.ui.search.SearchFeedType
import com.example.c001apk.compose.ui.search.SearchOrderType
import com.example.c001apk.compose.ui.search.SearchType
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import com.example.c001apk.compose.util.CookieUtil
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MENTION_SEARCH_DEBOUNCE_MS = 260L

@AndroidEntryPoint
class AtTopicActivity : ComponentActivity() {
    private val viewModel: AtTopicViewModel by viewModels()
    private var selectingUser = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val type = intent.getStringExtra("type") ?: "user"
        setContent {
            C001apkComposeTheme(
                darkTheme = CookieUtil.isDarkMode,
                themeType = CookieUtil.themeType,
                seedColor = CookieUtil.seedColor,
                materialYou = CookieUtil.materialYou,
                pureBlack = CookieUtil.pureBlack,
                paletteStyle = CookieUtil.paletteStyle,
                fontScale = CookieUtil.fontScale,
                contentScale = CookieUtil.contentScale,
            ) {
                val names = if (type == "topic") emptyMap()
                else viewModel.remarkNames.collectAsStateWithLifecycle(initialValue = emptyMap()).value
                CompositionLocalProvider(LocalUserRemarks provides names) {
                    AtTopicScreen(
                        type = type,
                        viewModel = viewModel,
                        onBack = { finish() },
                        onSelect = ::finishWithSelection,
                        onSelectUser = ::selectUser,
                    )
                }
            }
        }
    }

    private fun selectUser(user: AtUser) {
        if (selectingUser) return
        selectingUser = true
        lifecycleScope.launch {
            try {
                viewModel.rememberUser(user.username, user.avatar)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("AtTopic", "Failed to save recent user", error)
                Toast.makeText(this@AtTopicActivity, R.string.mention_save_failed, Toast.LENGTH_SHORT).show()
            }
            finishWithSelection("@${user.username} ")
        }
    }

    private fun finishWithSelection(selected: String) {
        setResult(RESULT_OK, Intent().putExtra("data", selected))
        finish()
    }
}

@Composable
private fun AtTopicScreen(
    type: String,
    viewModel: AtTopicViewModel,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onSelectUser: (AtUser) -> Unit,
) {
    val isTopic = type == "topic"
    var keyword by rememberSaveable { mutableStateOf("") }
    var activeQuery by rememberSaveable { mutableStateOf("") }
    val title = stringResource(if (isTopic) R.string.mention_search_topic else R.string.mention_search_user)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val topBarScrollBehavior = MiuixScrollBehavior()
    val scrollModifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection)

    LaunchedEffect(keyword) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            activeQuery = ""
        } else {
            delay(MENTION_SEARCH_DEBOUNCE_MS)
            activeQuery = trimmed
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixSearchTopBar(
                title = title,
                scrollBehavior = topBarScrollBehavior,
                trailingAction = {
                    MiuixSearchCircleButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIconVectors.close1,
                            contentDescription = stringResource(R.string.action_close),
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            ) {
                AtTopicSearchField(
                    keyword = keyword,
                    title = title,
                    modifier = Modifier.fillMaxWidth(),
                    onSearch = {
                        val trimmed = keyword.trim()
                        activeQuery = trimmed
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    onKeywordChange = { keyword = it },
                )
            }
        },
    ) { padding ->
        if (activeQuery.isBlank()) {
            if (isTopic) {
                HotTopicList(
                    paddingValues = padding,
                    listModifier = scrollModifier,
                    onSelect = onSelect,
                )
            } else {
                val recentUsers by viewModel.recentUsers.collectAsStateWithLifecycle(initialValue = emptyList())
                FollowUserList(
                    uid = CookieUtil.uid,
                    recentUsers = recentUsers,
                    contentPadding = padding,
                    listModifier = scrollModifier,
                    onSelectUser = onSelectUser,
                )
            }
        } else {
            SearchContentScreen(
                searchType = if (isTopic) SearchType.TOPIC else SearchType.USER,
                keyword = activeQuery,
                pageType = null,
                pageParam = null,
                refreshState = false,
                resetRefreshState = {},
                feedType = SearchFeedType.ALL,
                orderType = SearchOrderType.DATELINE,
                paddingValues = padding,
                onViewUser = {},
                onViewFeed = { _, _ -> },
                onOpenLink = { _, itemTitle ->
                    val targetTitle = itemTitle.orEmpty().trim()
                    if (targetTitle.isNotEmpty()) {
                        if (isTopic) onSelect("#$targetTitle# ")
                        else onSelectUser(AtUser(targetTitle, ""))
                    }
                },
                onCopyText = {},
                updateInitPage = {},
                onReport = { _, _ -> },
                onSelectUser = if (isTopic) null else { item ->
                    item.asAtUser()?.let(onSelectUser)
                },
                listModifier = scrollModifier,
            )
        }
    }
}

@Composable
internal fun AtTopicSearchField(
    keyword: String,
    title: String,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    onSearch: () -> Unit = {},
    onKeywordChange: (String) -> Unit,
) {
    MiuixSearchTextField(
        value = keyword,
        onValueChange = onKeywordChange,
        modifier = modifier.testTag("at_search_field"),
        label = title,
        textStyle = MiuixTheme.textStyles.main,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    )
}

@Composable
private fun HotTopicList(
    paddingValues: PaddingValues,
    listModifier: Modifier,
    onSelect: (String) -> Unit,
) {
    SearchContentScreen(
        searchType = SearchType.TOPIC,
        keyword = "热门",
        pageType = null,
        pageParam = null,
        refreshState = false,
        resetRefreshState = {},
        feedType = SearchFeedType.ALL,
        orderType = SearchOrderType.DATELINE,
        paddingValues = paddingValues,
        onViewUser = {},
        onViewFeed = { _, _ -> },
        onOpenLink = { _, itemTitle ->
            val targetTitle = itemTitle.orEmpty().trim()
            if (targetTitle.isNotEmpty()) {
                onSelect("#$targetTitle# ")
            }
        },
        onCopyText = {},
        updateInitPage = {},
        onReport = { _, _ -> },
        listHeader = {
            Text(
                text = stringResource(R.string.mention_hot_topics),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
                style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.SemiBold),
                color = MiuixTheme.colorScheme.onSurface,
            )
        },
        listModifier = listModifier,
    )
}
